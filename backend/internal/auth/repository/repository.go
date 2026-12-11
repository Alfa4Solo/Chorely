package repository

import (
	"chorly/m/internal/auth"
	"chorly/m/internal/family"
	familyRepository "chorly/m/internal/family/repository"
	"chorly/m/internal/models"
	"context"
	"database/sql"
	"errors"
	"fmt"
	"time"
)

type AuthRepository struct {
	db *sql.DB
}

func NewAuthRepository(db *sql.DB) *AuthRepository {
	return &AuthRepository{db: db}
}

func (r *AuthRepository) CreateMagicLink(ctx context.Context, email, tokenHash string, expiresAt time.Time) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin magic link transaction: %w", err)
	}
	defer tx.Rollback()

	_, err = tx.ExecContext(ctx, CreateMagicLink, email, tokenHash, expiresAt)
	if err != nil {
		return fmt.Errorf("insert magic link: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit magic link transaction: %w", err)
	}

	return nil
}

func (r *AuthRepository) ConsumeMagicLink(ctx context.Context, tokenHash string) (*models.User, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin verification transaction: %w", err)
	}
	defer tx.Rollback()

	var email string
	err = tx.QueryRowContext(ctx, ConsumeMagicLink, tokenHash).Scan(&email)
	if errors.Is(err, sql.ErrNoRows) {
		return nil, auth.ErrInvalidMagicLink
	}
	if err != nil {
		return nil, fmt.Errorf("consume magic link: %w", err)
	}

	var userID int64
	err = tx.QueryRowContext(ctx, ApproveUserVerification, email).Scan(&userID)
	if err != nil {
		return nil, fmt.Errorf("create or verify user: %w", err)
	}

	user, err := scanUser(tx.QueryRowContext(ctx, GetUser, userID))
	if err != nil {
		return nil, fmt.Errorf("load verified user: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit verification transaction: %w", err)
	}

	return user, nil
}

func (r *AuthRepository) CreateSession(ctx context.Context, userID int64, refreshTokenHash string, now, expiresAt time.Time) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin session transaction: %w", err)
	}
	defer tx.Rollback()

	var sessionID int64
	if err := tx.QueryRowContext(ctx, CreateAuthSession, userID, now, expiresAt).Scan(&sessionID); err != nil {
		return fmt.Errorf("create auth session: %w", err)
	}
	if _, err := tx.ExecContext(ctx, CreateRefreshToken, sessionID, refreshTokenHash, now, expiresAt); err != nil {
		return fmt.Errorf("create refresh token: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit session transaction: %w", err)
	}
	return nil
}

func (r *AuthRepository) RotateSession(ctx context.Context, currentTokenHash, newTokenHash string, now time.Time) (*models.User, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return nil, fmt.Errorf("begin refresh transaction: %w", err)
	}
	defer tx.Rollback()

	var state refreshSessionState
	err = tx.QueryRowContext(ctx, GetRefreshSessionForUpdate, currentTokenHash).Scan(
		&state.tokenID,
		&state.sessionID,
		&state.userID,
		&state.tokenExpiresAt,
		&state.tokenUsedAt,
		&state.tokenRevokedAt,
		&state.sessionExpiresAt,
		&state.sessionRevokedAt,
	)
	if errors.Is(err, sql.ErrNoRows) {
		return nil, auth.ErrInvalidRefreshToken
	}
	if err != nil {
		return nil, fmt.Errorf("load refresh session: %w", err)
	}

	if state.tokenUsedAt != nil || state.tokenRevokedAt != nil {
		if _, err := tx.ExecContext(ctx, RevokeAuthSession, state.sessionID, now); err != nil {
			return nil, fmt.Errorf("revoke reused refresh session: %w", err)
		}
		if err := tx.Commit(); err != nil {
			return nil, fmt.Errorf("commit refresh reuse revocation: %w", err)
		}
		return nil, auth.ErrRefreshTokenReuse
	}
	if state.sessionRevokedAt != nil || !now.Before(state.sessionExpiresAt) || !now.Before(state.tokenExpiresAt) {
		return nil, auth.ErrInvalidRefreshToken
	}

	if _, err := tx.ExecContext(ctx, MarkRefreshTokenUsed, state.tokenID, now); err != nil {
		return nil, fmt.Errorf("mark refresh token used: %w", err)
	}
	if _, err := tx.ExecContext(ctx, CreateRefreshToken, state.sessionID, newTokenHash, now, state.sessionExpiresAt); err != nil {
		return nil, fmt.Errorf("rotate refresh token: %w", err)
	}

	user, err := scanUser(tx.QueryRowContext(ctx, GetUser, state.userID))
	if err != nil {
		return nil, fmt.Errorf("load refresh session user: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return nil, fmt.Errorf("commit refresh transaction: %w", err)
	}
	return user, nil
}

func (r *AuthRepository) RevokeSession(ctx context.Context, refreshTokenHash string, now time.Time) error {
	if _, err := r.db.ExecContext(ctx, RevokeSessionByRefreshToken, refreshTokenHash, now); err != nil {
		return fmt.Errorf("revoke auth session: %w", err)
	}
	return nil
}

func (r *AuthRepository) UserExists(ctx context.Context, userID int64) (bool, error) {
	var exists bool
	err := r.db.QueryRowContext(ctx, AccountExists, userID).Scan(&exists)
	return exists, err
}

func (r *AuthRepository) DeleteUser(ctx context.Context, userID, successorUserID int64) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin account deletion transaction: %w", err)
	}
	defer tx.Rollback()

	// Lock the family before its member, in the same order as ownership transfer on leave.
	var familyID sql.NullInt64
	if err := tx.QueryRowContext(ctx, GetAccountFamily, userID).Scan(&familyID); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return auth.ErrUserNotFound
		}
		return fmt.Errorf("load account family: %w", err)
	}
	var ownerID int64
	if familyID.Valid {
		var lockedFamilyID int64
		err := tx.QueryRowContext(ctx, familyRepository.LockFamilyOwnerForUpdate, familyID.Int64).Scan(&lockedFamilyID, &ownerID)
		if errors.Is(err, sql.ErrNoRows) {
			return auth.ErrAccountFamilyChanged
		}
		if err != nil {
			return fmt.Errorf("lock account family: %w", err)
		}
	}
	var email, role string
	var currentFamilyID sql.NullInt64
	if err := tx.QueryRowContext(ctx, LockAccountForDeletion, userID).Scan(&email, &currentFamilyID, &role); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return auth.ErrUserNotFound
		}
		return fmt.Errorf("lock account: %w", err)
	}
	if currentFamilyID != familyID {
		return auth.ErrAccountFamilyChanged
	}

	if ownerID == userID {
		if successorUserID == 0 {
			return auth.ErrUserIsFamilyOwner
		}
		if successorUserID == userID {
			return auth.ErrInvalidAccountSuccessor
		}
		var successorID int64
		err := tx.QueryRowContext(ctx, familyRepository.LockEligibleSuccessor, successorUserID, familyID.Int64).Scan(&successorID)
		if errors.Is(err, sql.ErrNoRows) {
			return auth.ErrInvalidAccountSuccessor
		}
		if err != nil {
			return fmt.Errorf("lock account successor: %w", err)
		}
		if _, err := tx.ExecContext(ctx, familyRepository.TransferFamilyOwnership, familyID.Int64, successorID); err != nil {
			return fmt.Errorf("transfer family ownership: %w", err)
		}
	} else if successorUserID != 0 {
		return auth.ErrAccountFamilyChanged
	} else if familyID.Valid && role == "parent" {
		var otherParents int
		if err := tx.QueryRowContext(ctx, familyRepository.CountOtherParents, familyID.Int64, userID).Scan(&otherParents); err != nil {
			return fmt.Errorf("count remaining family parents: %w", err)
		}
		if otherParents == 0 {
			return family.ErrFamilyMustHaveParent
		}
	}

	if _, err := tx.ExecContext(ctx, ReleaseUnfinishedTasks, userID); err != nil {
		return fmt.Errorf("release unfinished tasks: %w", err)
	}
	if _, err := tx.ExecContext(ctx, DeleteMagicLinksByEmail, email); err != nil {
		return fmt.Errorf("delete magic links: %w", err)
	}
	if _, err := tx.ExecContext(ctx, DeleteAccount, userID); err != nil {
		return fmt.Errorf("delete user: %w", err)
	}
	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit account deletion transaction: %w", err)
	}
	return nil
}

func (r *AuthRepository) UpdateProfile(ctx context.Context, userID int64, name, roleDisplayName *string, updateRoleDisplayName bool) (*models.User, error) {
	var updatedUserID int64
	err := r.db.QueryRowContext(ctx, UpdateUserProfile, userID, name, updateRoleDisplayName, roleDisplayName).Scan(&updatedUserID)
	if errors.Is(err, sql.ErrNoRows) {
		return nil, auth.ErrUserNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("update user profile: %w", err)
	}
	return r.GetUserByID(ctx, updatedUserID)
}

func (r *AuthRepository) GetUserByID(ctx context.Context, userID int64) (*models.User, error) {
	user, err := scanUser(r.db.QueryRowContext(ctx, GetUser, userID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, auth.ErrUserNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("load user by id: %w", err)
	}

	return user, nil
}

type refreshSessionState struct {
	tokenID          int64
	sessionID        int64
	userID           int64
	tokenExpiresAt   time.Time
	tokenUsedAt      *time.Time
	tokenRevokedAt   *time.Time
	sessionExpiresAt time.Time
	sessionRevokedAt *time.Time
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanUser(row rowScanner) (*models.User, error) {
	user := &models.User{}
	err := row.Scan(
		&user.ID,
		&user.Email,
		&user.EmailVerified,
		&user.Name,
		&user.RoleID,
		&user.RoleDisplayName,
		&user.FamilyGroupID,
		&user.FamilyJoinedAt,
		&user.CreatedAt,
		&user.Role,
	)
	if err != nil {
		return nil, err
	}

	return user, nil
}
