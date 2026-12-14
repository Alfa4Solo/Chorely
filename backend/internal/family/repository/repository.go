package repository

import (
	"context"
	"database/sql"
	"errors"
	"fmt"
	"time"

	"chorly/m/internal/family"
	"chorly/m/internal/models"
)

type FamilyRepository struct {
	db *sql.DB
}

func NewFamilyRepository(db *sql.DB) *FamilyRepository {
	return &FamilyRepository{db: db}
}

func (r *FamilyRepository) CreateFamily(ctx context.Context, userID int64, name, inviteCode string, now time.Time) (*models.Family, *models.FamilyMember, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, nil, fmt.Errorf("begin create family transaction: %w", err)
	}
	defer tx.Rollback()

	if err := ensureUserHasNoFamily(ctx, tx, userID); err != nil {
		return nil, nil, err
	}

	familyGroup, err := scanFamily(tx.QueryRowContext(ctx, CreateFamily, name, userID, inviteCode))
	if err != nil {
		return nil, nil, fmt.Errorf("create family: %w", err)
	}

	if _, err := tx.ExecContext(ctx, SetUserFamilyMembership, userID, familyGroup.ID, now, "parent"); err != nil {
		return nil, nil, fmt.Errorf("set family owner membership: %w", err)
	}

	member, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, userID, familyGroup.ID))
	if err != nil {
		return nil, nil, fmt.Errorf("load family owner: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, nil, fmt.Errorf("commit create family transaction: %w", err)
	}
	return familyGroup, member, nil
}

func (r *FamilyRepository) GetFamilyByID(ctx context.Context, familyGroupID int64) (*models.Family, error) {
	familyGroup, err := scanFamily(r.db.QueryRowContext(ctx, GetFamilyByID, familyGroupID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, family.ErrFamilyNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("load family: %w", err)
	}
	return familyGroup, nil
}

func (r *FamilyRepository) GetFamilyMember(ctx context.Context, userID, familyGroupID int64) (*models.FamilyMember, error) {
	member, err := scanFamilyMember(r.db.QueryRowContext(ctx, GetFamilyMember, userID, familyGroupID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, family.ErrNotFamilyMember
	}
	if err != nil {
		return nil, fmt.Errorf("load family member: %w", err)
	}
	return member, nil
}

func (r *FamilyRepository) GetJoinPreview(ctx context.Context, inviteCode string) (*models.FamilyJoinPreview, error) {
	preview := &models.FamilyJoinPreview{}
	err := r.db.QueryRowContext(ctx, GetJoinPreviewByCode, inviteCode).Scan(
		&preview.FamilyGroupID,
		&preview.Name,
		&preview.MemberCount,
	)
	if errors.Is(err, sql.ErrNoRows) {
		return nil, family.ErrInviteNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("load family join preview: %w", err)
	}
	return preview, nil
}

func (r *FamilyRepository) JoinFamily(ctx context.Context, userID int64, inviteCode string, now time.Time) (*models.FamilyMember, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin join family transaction: %w", err)
	}
	defer tx.Rollback()

	if err := ensureUserHasNoFamily(ctx, tx, userID); err != nil {
		return nil, err
	}

	var familyGroupID int64
	if err := tx.QueryRowContext(ctx, LockFamilyByInviteCode, inviteCode).Scan(&familyGroupID); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrInviteNotFound
		}
		return nil, fmt.Errorf("load family by invite code: %w", err)
	}

	if _, err := tx.ExecContext(ctx, SetUserFamilyMembership, userID, familyGroupID, now, "child"); err != nil {
		return nil, fmt.Errorf("join family: %w", err)
	}

	member, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, userID, familyGroupID))
	if err != nil {
		return nil, fmt.Errorf("load joined family member: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit join family transaction: %w", err)
	}
	return member, nil
}

func (r *FamilyRepository) ListMembers(ctx context.Context, familyGroupID int64) ([]models.FamilyMember, error) {
	rows, err := r.db.QueryContext(ctx, ListFamilyMembers, familyGroupID)
	if err != nil {
		return nil, fmt.Errorf("list family members: %w", err)
	}
	defer rows.Close()

	members := []models.FamilyMember{}
	for rows.Next() {
		member, err := scanFamilyMember(rows)
		if err != nil {
			return nil, fmt.Errorf("scan family member: %w", err)
		}
		members = append(members, *member)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate family members: %w", err)
	}
	return members, nil
}

func (r *FamilyRepository) UpdateMemberRole(ctx context.Context, requesterID, familyGroupID, memberID int64, role string) (*models.FamilyMember, error) {
	tx, err := r.beginMemberUpdate(ctx, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}
	defer tx.Rollback()

	target, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, memberID, familyGroupID))
	if err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrMemberNotFound
		}
		return nil, fmt.Errorf("load target family member: %w", err)
	}

	if role == "child" && target.IsOwner {
		return nil, family.ErrOwnerMustBeParent
	}

	if target.Role == "parent" && role == "child" {
		otherParents, err := countOtherParents(ctx, tx, familyGroupID, memberID)
		if err != nil {
			return nil, err
		}
		if otherParents == 0 {
			return nil, family.ErrFamilyMustHaveParent
		}
	}

	if _, err := tx.ExecContext(ctx, UpdateMemberRole, memberID, familyGroupID, role); err != nil {
		return nil, fmt.Errorf("update family member role: %w", err)
	}

	updated, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, memberID, familyGroupID))
	if err != nil {
		return nil, fmt.Errorf("load updated family member: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit member role transaction: %w", err)
	}
	return updated, nil
}

func (r *FamilyRepository) UpdateMemberRoleName(ctx context.Context, requesterID, familyGroupID, memberID int64, roleDisplayName *string) (*models.FamilyMember, error) {
	tx, err := r.beginMemberUpdate(ctx, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}
	defer tx.Rollback()

	if _, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, memberID, familyGroupID)); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrMemberNotFound
		}
		return nil, fmt.Errorf("load target family member: %w", err)
	}

	if _, err := tx.ExecContext(ctx, UpdateMemberRoleName, memberID, familyGroupID, roleDisplayName); err != nil {
		return nil, fmt.Errorf("update family member role name: %w", err)
	}

	updated, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, memberID, familyGroupID))
	if err != nil {
		return nil, fmt.Errorf("load updated family member: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit member role name transaction: %w", err)
	}
	return updated, nil
}

func (r *FamilyRepository) UpdateFamilyName(ctx context.Context, requesterID, familyGroupID int64, name string) (*models.Family, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin rename family transaction: %w", err)
	}
	defer tx.Rollback()

	var ownerID int64
	if err := tx.QueryRowContext(ctx, LockFamilyOwnerForUpdate, familyGroupID).Scan(&familyGroupID, &ownerID); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrFamilyNotFound
		}
		return nil, fmt.Errorf("lock family: %w", err)
	}
	if ownerID != requesterID {
		return nil, family.ErrForbidden
	}

	familyGroup, err := scanFamily(tx.QueryRowContext(ctx, UpdateFamilyName, familyGroupID, name))
	if err != nil {
		return nil, fmt.Errorf("update family name: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit family name transaction: %w", err)
	}
	return familyGroup, nil
}

func (r *FamilyRepository) LeaveFamily(ctx context.Context, userID, familyGroupID, successorID int64, confirmDeletion bool) (bool, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return false, fmt.Errorf("begin leave family transaction: %w", err)
	}
	defer tx.Rollback()

	var ownerID int64
	if err := tx.QueryRowContext(ctx, LockFamilyOwnerForUpdate, familyGroupID).Scan(&familyGroupID, &ownerID); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return false, family.ErrFamilyNotFound
		}
		return false, fmt.Errorf("lock family: %w", err)
	}

	member, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, userID, familyGroupID))
	if err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return false, family.ErrNotFamilyMember
		}
		return false, fmt.Errorf("load leaving family member: %w", err)
	}

	if ownerID == userID {
		switch {
		case successorID != 0:
			if successorID == userID {
				return false, family.ErrInvalidSuccessor
			}
			var lockedSuccessorID int64
			err := tx.QueryRowContext(ctx, LockEligibleSuccessor, successorID, familyGroupID).Scan(&lockedSuccessorID)
			if errors.Is(err, sql.ErrNoRows) {
				return false, family.ErrInvalidSuccessor
			}
			if err != nil {
				return false, fmt.Errorf("load selected successor: %w", err)
			}
			if _, err := tx.ExecContext(ctx, TransferFamilyOwnership, familyGroupID, lockedSuccessorID); err != nil {
				return false, fmt.Errorf("transfer family ownership: %w", err)
			}
		default:
			otherParents, err := countOtherParents(ctx, tx, familyGroupID, userID)
			if err != nil {
				return false, err
			}
			if otherParents > 0 {
				return false, family.ErrSuccessorRequired
			}
			if !confirmDeletion {
				return false, family.ErrConfirmFamilyDeletion
			}
			if err := dissolveFamily(ctx, tx, familyGroupID); err != nil {
				return false, err
			}
			if err := tx.Commit(); err != nil {
				return false, fmt.Errorf("commit family dissolution: %w", err)
			}
			return true, nil
		}
	} else if successorID != 0 || confirmDeletion {
		return false, family.ErrForbidden
	} else if member.Role == "parent" {
		otherParents, err := countOtherParents(ctx, tx, familyGroupID, userID)
		if err != nil {
			return false, err
		}
		if otherParents == 0 {
			return false, family.ErrFamilyMustHaveParent
		}
	}

	if _, err := tx.ExecContext(ctx, ClearUserFamilyMembership, userID); err != nil {
		return false, fmt.Errorf("clear user family membership: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return false, fmt.Errorf("commit leave family transaction: %w", err)
	}
	return false, nil
}

func (r *FamilyRepository) DeleteFamily(ctx context.Context, userID, familyGroupID int64) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin family deletion: %w", err)
	}
	defer tx.Rollback()

	var ownerID int64
	if err := tx.QueryRowContext(ctx, LockFamilyOwnerForUpdate, familyGroupID).Scan(&familyGroupID, &ownerID); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return family.ErrFamilyNotFound
		}
		return fmt.Errorf("lock family: %w", err)
	}
	if ownerID != userID {
		return family.ErrForbidden
	}
	if err := dissolveFamily(ctx, tx, familyGroupID); err != nil {
		return err
	}
	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit family deletion: %w", err)
	}
	return nil
}

func (r *FamilyRepository) beginMemberUpdate(ctx context.Context, requesterID, familyGroupID int64) (*sql.Tx, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin family member transaction: %w", err)
	}

	var lockedFamilyID, lockedOwnerID int64
	if err := tx.QueryRowContext(ctx, LockFamilyOwnerForUpdate, familyGroupID).Scan(&lockedFamilyID, &lockedOwnerID); err != nil {
		tx.Rollback()
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrFamilyNotFound
		}
		return nil, fmt.Errorf("lock family: %w", err)
	}

	requester, err := scanFamilyMember(tx.QueryRowContext(ctx, GetFamilyMember, requesterID, familyGroupID))
	if err != nil {
		tx.Rollback()
		if errors.Is(err, sql.ErrNoRows) {
			return nil, family.ErrNotFamilyMember
		}
		return nil, fmt.Errorf("load requester family member: %w", err)
	}
	if requester.Role != "parent" {
		tx.Rollback()
		return nil, family.ErrForbidden
	}

	return tx, nil
}

func ensureUserHasNoFamily(ctx context.Context, tx *sql.Tx, userID int64) error {
	var familyGroupID sql.NullInt64
	var role string
	err := tx.QueryRowContext(ctx, LockUserMembership, userID).Scan(&familyGroupID, &role)
	if errors.Is(err, sql.ErrNoRows) {
		return family.ErrMemberNotFound
	}
	if err != nil {
		return fmt.Errorf("lock user family membership: %w", err)
	}
	if familyGroupID.Valid {
		return family.ErrAlreadyInFamily
	}
	return nil
}

func countOtherParents(ctx context.Context, tx *sql.Tx, familyGroupID, userID int64) (int, error) {
	var count int
	if err := tx.QueryRowContext(ctx, CountOtherParents, familyGroupID, userID).Scan(&count); err != nil {
		return 0, fmt.Errorf("count other family parents: %w", err)
	}
	return count, nil
}

func dissolveFamily(ctx context.Context, tx *sql.Tx, familyGroupID int64) error {
	statements := []struct {
		name  string
		query string
	}{
		{name: "clear family members", query: ClearFamilyMembers},
		{name: "delete family points transactions", query: DeletePointsTransactionsByFamily},
		{name: "delete family tasks", query: DeleteTasksByFamily},
		{name: "delete family wish purchases", query: DeleteWishPurchasesByFamily},
		{name: "delete family wishes", query: DeleteWishesByFamily},
		{name: "delete family settings", query: DeleteSettingsByFamily},
		{name: "delete family", query: DeleteFamily},
	}

	for _, statement := range statements {
		if _, err := tx.ExecContext(ctx, statement.query, familyGroupID); err != nil {
			return fmt.Errorf("%s: %w", statement.name, err)
		}
	}
	return nil
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanFamily(row rowScanner) (*models.Family, error) {
	familyGroup := &models.Family{}
	err := row.Scan(
		&familyGroup.ID,
		&familyGroup.Name,
		&familyGroup.OwnerUserID,
		&familyGroup.InviteCode,
		&familyGroup.InviteCodeUpdatedAt,
		&familyGroup.CreatedAt,
	)
	if err != nil {
		return nil, err
	}
	return familyGroup, nil
}

func scanFamilyMember(row rowScanner) (*models.FamilyMember, error) {
	member := &models.FamilyMember{}
	err := row.Scan(
		&member.UserID,
		&member.Email,
		&member.Name,
		&member.Role,
		&member.RoleDisplayName,
		&member.IsOwner,
		&member.FamilyJoinedAt,
		&member.CreatedAt,
	)
	if err != nil {
		return nil, err
	}
	return member, nil
}
