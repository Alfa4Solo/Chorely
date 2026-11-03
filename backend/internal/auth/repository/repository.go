package repository

import (
	"chorly/m/internal/models"
	"context"
	"database/sql"
	"errors"
	"fmt"
	"time"
)

var ErrInvalidMagicLink = errors.New("invalid or expired magic link")
var ErrUserNotFound = errors.New("user not found")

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
		return nil, ErrInvalidMagicLink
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

func (r *AuthRepository) GetUserByID(ctx context.Context, userID int64) (*models.User, error) {
	user, err := scanUser(r.db.QueryRowContext(ctx, GetUser, userID))
	if errors.Is(err, sql.ErrNoRows) {
		return nil, ErrUserNotFound
	}
	if err != nil {
		return nil, fmt.Errorf("load user by id: %w", err)
	}

	return user, nil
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
		&user.CreatedAt,
		&user.Role,
	)
	if err != nil {
		return nil, err
	}

	return user, nil
}
