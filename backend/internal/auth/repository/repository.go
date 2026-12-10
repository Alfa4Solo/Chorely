package repository

import (
	"chorly/m/internal/auth"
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

func (r *AuthRepository) DeleteUser(ctx context.Context, userID int64) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin account deletion transaction: %w", err)
	}
	defer tx.Rollback()

	var email string
	if err := tx.QueryRowContext(ctx, `SELECT email FROM users WHERE user_id = $1 FOR UPDATE`, userID).Scan(&email); errors.Is(err, sql.ErrNoRows) {
		return auth.ErrUserNotFound
	} else if err != nil {
		return fmt.Errorf("load user for deletion: %w", err)
	}

	var ownedGroups int
	if err := tx.QueryRowContext(ctx, CountOwnedFamilyGroups, userID).Scan(&ownedGroups); err != nil {
		return fmt.Errorf("check owned family groups: %w", err)
	}
	if ownedGroups > 0 {
		return auth.ErrUserIsFamilyOwner
	}

	if _, err := tx.ExecContext(ctx, DeleteMagicLinksByEmail, email); err != nil {
		return fmt.Errorf("delete magic links: %w", err)
	}
	if _, err := tx.ExecContext(ctx, DeleteAuthSessionsByUser, userID); err != nil {
		return fmt.Errorf("delete auth sessions: %w", err)
	}

	anonymizedEmail := fmt.Sprintf("deleted-%d@deleted.invalid", userID)
	var deletedUserID int64
	if err := tx.QueryRowContext(ctx, AnonymizeUser, userID, anonymizedEmail).Scan(&deletedUserID); err != nil {
		return fmt.Errorf("anonymize user: %w", err)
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
