package service

import (
	"context"
	"errors"
	"fmt"

	"chorly/m/internal/models"
	"chorly/m/internal/settings"
)

type Repository interface {
	GetSettings(context.Context, int64, int64) (*models.FamilySettings, error)
	UpdateSettings(context.Context, int64, int64, bool) (*models.FamilySettings, error)
}

type Service struct {
	repository Repository
}

func NewService(repo Repository) (*Service, error) {
	if repo == nil {
		return nil, errors.New("settings repository is nil")
	}
	return &Service{repository: repo}, nil
}

func (s *Service) GetSettings(ctx context.Context, requesterID, familyGroupID int64) (*models.FamilySettings, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}
	return s.repository.GetSettings(ctx, requesterID, familyGroupID)
}

func (s *Service) UpdateSettings(ctx context.Context, requesterID, familyGroupID int64, requireApproval *bool) (*models.FamilySettings, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}
	if requireApproval == nil {
		return nil, fmt.Errorf("%w: requireApproval is required", settings.ErrInvalidInput)
	}
	return s.repository.UpdateSettings(ctx, requesterID, familyGroupID, *requireApproval)
}

func validateIDs(userID, familyGroupID int64) error {
	if userID <= 0 || familyGroupID <= 0 {
		return fmt.Errorf("%w: invalid identifier", settings.ErrInvalidInput)
	}
	return nil
}
