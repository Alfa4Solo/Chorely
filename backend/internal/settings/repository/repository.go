package repository

import (
	"context"
	"database/sql"
	"errors"
	"fmt"

	"chorly/m/internal/models"
	"chorly/m/internal/settings"
)

type SettingsRepository struct {
	db *sql.DB
}

func NewSettingsRepository(db *sql.DB) *SettingsRepository {
	return &SettingsRepository{db: db}
}

func (r *SettingsRepository) GetSettings(ctx context.Context, requesterID, familyGroupID int64) (*models.FamilySettings, error) {
	if _, err := getMemberRole(ctx, r.db, requesterID, familyGroupID); err != nil {
		return nil, err
	}
	if _, err := r.db.ExecContext(ctx, EnsureSettings, familyGroupID); err != nil {
		return nil, fmt.Errorf("ensure family settings: %w", err)
	}

	result, err := scanSettings(r.db.QueryRowContext(ctx, GetSettings, familyGroupID))
	if err != nil {
		return nil, fmt.Errorf("load family settings: %w", err)
	}
	return result, nil
}

func (r *SettingsRepository) UpdateSettings(ctx context.Context, requesterID, familyGroupID int64, requireApproval bool) (*models.FamilySettings, error) {
	role, err := getMemberRole(ctx, r.db, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}
	if role != "parent" {
		return nil, settings.ErrForbidden
	}

	result, err := scanSettings(r.db.QueryRowContext(ctx, UpdateSettings, familyGroupID, requireApproval))
	if err != nil {
		return nil, fmt.Errorf("update family settings: %w", err)
	}
	return result, nil
}

type rowQueryer interface {
	QueryRowContext(context.Context, string, ...any) *sql.Row
}

func getMemberRole(ctx context.Context, queryer rowQueryer, userID, familyGroupID int64) (string, error) {
	var role string
	if err := queryer.QueryRowContext(ctx, GetMemberRole, userID, familyGroupID).Scan(&role); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return "", settings.ErrNotFamilyMember
		}
		return "", fmt.Errorf("load family member role: %w", err)
	}
	return role, nil
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanSettings(row rowScanner) (*models.FamilySettings, error) {
	result := &models.FamilySettings{}
	if err := row.Scan(&result.FamilyGroupID, &result.RequireApproval); err != nil {
		return nil, err
	}
	return result, nil
}
