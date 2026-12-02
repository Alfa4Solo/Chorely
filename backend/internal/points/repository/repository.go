package repository

import (
	"context"
	"database/sql"
	"errors"
	"fmt"

	"chorly/m/internal/models"
	"chorly/m/internal/points"
)

type PointsRepository struct {
	db *sql.DB
}

func NewPointsRepository(db *sql.DB) *PointsRepository {
	return &PointsRepository{db: db}
}

func (r *PointsRepository) GetBank(ctx context.Context, requesterID, familyGroupID int64) (*models.Bank, error) {
	if _, err := getMemberRole(ctx, r.db, requesterID, familyGroupID); err != nil {
		return nil, err
	}

	bank := &models.Bank{FamilyGroupID: familyGroupID}
	if err := r.db.QueryRowContext(ctx, GetBankBalance, familyGroupID).Scan(&bank.Balance); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return bank, nil
		}
		return nil, fmt.Errorf("load family bank: %w", err)
	}
	return bank, nil
}

func (r *PointsRepository) GetRating(ctx context.Context, requesterID, familyGroupID int64) ([]models.RatingEntry, error) {
	if _, err := getMemberRole(ctx, r.db, requesterID, familyGroupID); err != nil {
		return nil, err
	}

	rows, err := r.db.QueryContext(ctx, RatingEntries, familyGroupID)
	if err != nil {
		return nil, fmt.Errorf("load family rating: %w", err)
	}
	defer rows.Close()

	entries := []models.RatingEntry{}
	for rows.Next() {
		var entry models.RatingEntry
		if err := rows.Scan(&entry.UserID, &entry.Name, &entry.RoleDisplayName, &entry.Points); err != nil {
			return nil, fmt.Errorf("scan rating entry: %w", err)
		}
		entries = append(entries, entry)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate rating entries: %w", err)
	}
	return entries, nil
}

func (r *PointsRepository) GetHistory(ctx context.Context, requesterID, familyGroupID int64) ([]models.TaskHistoryEntry, error) {
	role, err := getMemberRole(ctx, r.db, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}

	var rows *sql.Rows
	if role == "parent" {
		rows, err = r.db.QueryContext(ctx, ListFamilyHistory, familyGroupID)
	} else {
		rows, err = r.db.QueryContext(ctx, ListMemberHistory, familyGroupID, requesterID)
	}
	if err != nil {
		return nil, fmt.Errorf("load task history: %w", err)
	}
	defer rows.Close()

	entries := []models.TaskHistoryEntry{}
	for rows.Next() {
		var entry models.TaskHistoryEntry
		if err := rows.Scan(&entry.TaskID, &entry.Name, &entry.AssigneeID, &entry.Points, &entry.CompletedAt); err != nil {
			return nil, fmt.Errorf("scan history entry: %w", err)
		}
		entries = append(entries, entry)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate history entries: %w", err)
	}
	return entries, nil
}

type rowQueryer interface {
	QueryRowContext(context.Context, string, ...any) *sql.Row
}

func getMemberRole(ctx context.Context, queryer rowQueryer, userID, familyGroupID int64) (string, error) {
	var role string
	if err := queryer.QueryRowContext(ctx, GetMemberRole, userID, familyGroupID).Scan(&role); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return "", points.ErrNotFamilyMember
		}
		return "", fmt.Errorf("load family member role: %w", err)
	}
	return role, nil
}
