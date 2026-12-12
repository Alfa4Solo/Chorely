package repository

import (
	"context"
	"database/sql"
	"errors"
	"fmt"
	"time"

	"chorly/m/internal/models"
	"chorly/m/internal/wish"
)

type WishRepository struct {
	db *sql.DB
}

func NewWishRepository(db *sql.DB) *WishRepository {
	return &WishRepository{db: db}
}

func (r *WishRepository) CreateWish(ctx context.Context, userID, familyGroupID int64, title string, description *string, price int) (*models.Wish, error) {
	role, err := getMemberRole(ctx, r.db, userID, familyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "child" {
		return nil, wish.ErrForbidden
	}

	created, err := scanWish(r.db.QueryRowContext(ctx, CreateWish, familyGroupID, userID, title, description, price))
	if err != nil {
		return nil, fmt.Errorf("create wish: %w", err)
	}
	return created, nil
}

func (r *WishRepository) ListWishes(ctx context.Context, requesterID, familyGroupID int64) ([]models.Wish, error) {
	role, err := getMemberRole(ctx, r.db, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}

	var rows *sql.Rows
	if role == "parent" {
		rows, err = r.db.QueryContext(ctx, ListFamilyWishes, familyGroupID)
	} else {
		rows, err = r.db.QueryContext(ctx, ListChildWishes, familyGroupID, requesterID)
	}
	if err != nil {
		return nil, fmt.Errorf("list wishes: %w", err)
	}
	defer rows.Close()

	wishes := []models.Wish{}
	for rows.Next() {
		item, err := scanWish(rows)
		if err != nil {
			return nil, fmt.Errorf("scan wish: %w", err)
		}
		wishes = append(wishes, *item)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate wishes: %w", err)
	}
	return wishes, nil
}

func (r *WishRepository) ApproveWish(ctx context.Context, requesterID, wishID int64) (*models.Wish, error) {
	return r.transitionPendingWish(ctx, requesterID, wishID, ApproveWish, "approve wish", true)
}

func (r *WishRepository) RejectWish(ctx context.Context, requesterID, wishID int64) (*models.Wish, error) {
	return r.transitionPendingWish(ctx, requesterID, wishID, RejectWish, "reject wish", false)
}

func (r *WishRepository) UpdateWish(ctx context.Context, userID, wishID int64, input wish.UpdateInput) (*models.Wish, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin update wish transaction: %w", err)
	}
	defer tx.Rollback()

	item, err := lockWish(ctx, tx, wishID)
	if err != nil {
		return nil, err
	}
	role, err := getMemberRole(ctx, tx, userID, item.FamilyGroupID)
	if err != nil {
		return nil, err
	}
	// Родитель может править pending-желания детей, ребёнок — только свои.
	if role != "parent" && (item.CreatedBy == nil || *item.CreatedBy != userID) {
		return nil, wish.ErrForbidden
	}
	if item.Status != wish.StatusPending {
		return nil, wish.ErrInvalidTransition
	}

	updated, err := scanWish(tx.QueryRowContext(ctx, UpdateWish,
		item.ID,
		input.Title,
		input.UpdateDescription,
		input.Description,
		input.Price,
	))
	if err != nil {
		return nil, fmt.Errorf("update wish: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit update wish transaction: %w", err)
	}
	return updated, nil
}

func (r *WishRepository) DeleteWish(ctx context.Context, userID, wishID int64) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin delete wish transaction: %w", err)
	}
	defer tx.Rollback()

	item, err := lockWish(ctx, tx, wishID)
	if err != nil {
		return err
	}
	role, err := getMemberRole(ctx, tx, userID, item.FamilyGroupID)
	if err != nil {
		return err
	}
	if role != "parent" && (item.CreatedBy == nil || *item.CreatedBy != userID) {
		return wish.ErrForbidden
	}
	if item.Status != wish.StatusRejected {
		return wish.ErrInvalidTransition
	}

	if _, err := tx.ExecContext(ctx, DeleteWish, item.ID); err != nil {
		return fmt.Errorf("delete wish: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit delete wish transaction: %w", err)
	}
	return nil
}

func (r *WishRepository) BuyWish(ctx context.Context, userID, wishID int64, now time.Time) (*models.Wish, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin buy wish transaction: %w", err)
	}
	defer tx.Rollback()

	item, err := lockWish(ctx, tx, wishID)
	if err != nil {
		return nil, err
	}
	if _, err := getMemberRole(ctx, tx, userID, item.FamilyGroupID); err != nil {
		return nil, err
	}
	if item.CreatedBy == nil || *item.CreatedBy != userID {
		return nil, wish.ErrForbidden
	}
	if item.Status != wish.StatusApproved {
		return nil, wish.ErrInvalidTransition
	}

	var lockedUserID int64
	if err := tx.QueryRowContext(ctx, LockUserForUpdate, userID).Scan(&lockedUserID); err != nil {
		return nil, fmt.Errorf("lock wish buyer: %w", err)
	}

	var balance int
	if err := tx.QueryRowContext(ctx, GetUserBalance, userID).Scan(&balance); err != nil {
		return nil, fmt.Errorf("load user points balance: %w", err)
	}
	if balance < item.Price {
		return nil, wish.ErrInsufficientPoints
	}

	if _, err := tx.ExecContext(ctx, InsertPurchase, item.FamilyGroupID, item.ID, userID, item.Price); err != nil {
		return nil, fmt.Errorf("insert wish purchase: %w", err)
	}

	updated, err := scanWish(tx.QueryRowContext(ctx, MarkWishPurchased, item.ID, now))
	if err != nil {
		return nil, fmt.Errorf("mark wish purchased: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit buy wish transaction: %w", err)
	}
	return updated, nil
}

func (r *WishRepository) FulfillWish(ctx context.Context, requesterID, wishID int64, now time.Time) (*models.Wish, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin fulfill wish transaction: %w", err)
	}
	defer tx.Rollback()

	item, err := lockWish(ctx, tx, wishID)
	if err != nil {
		return nil, err
	}
	role, err := getMemberRole(ctx, tx, requesterID, item.FamilyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "parent" {
		return nil, wish.ErrForbidden
	}
	if item.Status != wish.StatusPurchased {
		return nil, wish.ErrInvalidTransition
	}

	updated, err := scanWish(tx.QueryRowContext(ctx, FulfillWish, item.ID, now))
	if err != nil {
		return nil, fmt.Errorf("fulfill wish: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit fulfill wish transaction: %w", err)
	}
	return updated, nil
}

func (r *WishRepository) transitionPendingWish(ctx context.Context, requesterID, wishID int64, query string, action string, setApprover bool) (*models.Wish, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin %s transaction: %w", action, err)
	}
	defer tx.Rollback()

	item, err := lockWish(ctx, tx, wishID)
	if err != nil {
		return nil, err
	}
	role, err := getMemberRole(ctx, tx, requesterID, item.FamilyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "parent" {
		return nil, wish.ErrForbidden
	}
	if item.Status != wish.StatusPending {
		return nil, wish.ErrInvalidTransition
	}

	var updated *models.Wish
	if setApprover {
		updated, err = scanWish(tx.QueryRowContext(ctx, query, item.ID, requesterID))
	} else {
		updated, err = scanWish(tx.QueryRowContext(ctx, query, item.ID))
	}
	if err != nil {
		return nil, fmt.Errorf("%s: %w", action, err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit %s transaction: %w", action, err)
	}
	return updated, nil
}

type rowQueryer interface {
	QueryRowContext(context.Context, string, ...any) *sql.Row
}

func getMemberRole(ctx context.Context, queryer rowQueryer, userID, familyGroupID int64) (string, error) {
	var role string
	if err := queryer.QueryRowContext(ctx, GetMemberRole, userID, familyGroupID).Scan(&role); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return "", wish.ErrNotFamilyMember
		}
		return "", fmt.Errorf("load family member role: %w", err)
	}
	return role, nil
}

func lockWish(ctx context.Context, tx *sql.Tx, wishID int64) (*models.Wish, error) {
	item, err := scanWish(tx.QueryRowContext(ctx, LockWishForUpdate, wishID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, wish.ErrWishNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("lock wish: %w", err)
	}
	return item, nil
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanWish(row rowScanner) (*models.Wish, error) {
	item := &models.Wish{}
	err := row.Scan(
		&item.ID,
		&item.FamilyGroupID,
		&item.CreatedBy,
		&item.Title,
		&item.Description,
		&item.Price,
		&item.Status,
		&item.ApprovedBy,
		&item.CreatedAt,
		&item.PurchasedAt,
		&item.FulfilledAt,
	)
	if err != nil {
		return nil, err
	}
	return item, nil
}
