package repository

import (
	"chorly/m/internal/models"
	"context"
	"database/sql"
	"time"
)

type AuthRepository struct {
	db *sql.DB
}

func NewAuthRepository(db *sql.DB) *AuthRepository {
	return &AuthRepository{db: db}
}

// CreateMagicLink сохраняет токен в БД
func (r *AuthRepository) CreateMagicLink(ctx context.Context, email, token string, expiresAt time.Time) error {
	query := `
		INSERT INTO magic_links (email, token, expires_at)
		VALUES ($1, $2, $3)
	`
	_, err := r.db.ExecContext(ctx, query, email, token, expiresAt)
	return err
}

// GetMagicLinkByToken ищет токен для проверки
func (r *AuthRepository) GetMagicLinkByToken(ctx context.Context, token string) (*models.MagicLink, error) {
	query := `
		SELECT id, email, token, expires_at, used
		FROM magic_links
		WHERE token = $1
	`
	var ml models.MagicLink
	err := r.db.QueryRowContext(ctx, query, token).Scan(
		&ml.ID, &ml.Email, &ml.Token, &ml.ExpiresAt, &ml.Used,
	)
	if err != nil {
		return nil, err
	}
	return &ml, nil
}

// MarkTokenAsUsed помечает токен использованным
func (r *AuthRepository) MarkTokenAsUsed(ctx context.Context, tokenID int64) error {
	query := `UPDATE magic_links SET used = true WHERE id = $1`
	_, err := r.db.ExecContext(ctx, query, tokenID)
	return err
}

// GetUserByEmail ищет пользователя (нужно для логина)
func (r *AuthRepository) GetUserByEmail(ctx context.Context, email string) (*models.User, error) {
	query := `
		SELECT u.user_id, u.email, u.name, u.role_display_name, u.family_group_id, r.code
		FROM users u
		JOIN roles r ON u.role_id = r.role_id
		WHERE u.email = $1
	`
	var u models.User
	err := r.db.QueryRowContext(ctx, query, email).Scan(
		&u.ID, &u.Email, &u.Name, &u.RoleDisplayName, &u.FamilyGroupID, &u.Role,
	)
	if err != nil {
		return nil, err
	}
	return &u, nil
}

// CreateUser создает нового пользователя (при первом входе)
func (r *AuthRepository) CreateUser(ctx context.Context, email, name string) (*models.User, error) {
	// По умолчанию делаем роль child (id=2)
	query := `
		INSERT INTO users (email, name, role_id, email_verified)
		VALUES ($1, $2, 2, true)
		RETURNING user_id, email, name
	`
	var u models.User
	err := r.db.QueryRowContext(ctx, query, email, name).Scan(
		&u.ID, &u.Email, &u.Name,
	)
	if err != nil {
		return nil, err
	}
	u.Role = "child" // Захардкодили для MVP
	return &u, nil
}