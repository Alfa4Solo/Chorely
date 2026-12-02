package service

import (
	"context"
	"errors"
	"fmt"

	"chorly/m/internal/models"
	"chorly/m/internal/points"
)

type Repository interface {
	GetBank(context.Context, int64, int64) (*models.Bank, error)
	GetRating(context.Context, int64, int64) ([]models.RatingEntry, error)
	GetHistory(context.Context, int64, int64) ([]models.TaskHistoryEntry, error)
}

type Service struct {
	repository Repository
}

func NewService(repo Repository) (*Service, error) {
	if repo == nil {
		return nil, errors.New("points repository is nil")
	}
	return &Service{repository: repo}, nil
}

func (s *Service) GetBank(ctx context.Context, requesterID, familyGroupID int64) (*models.Bank, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}
	return s.repository.GetBank(ctx, requesterID, familyGroupID)
}

func (s *Service) GetRating(ctx context.Context, requesterID, familyGroupID int64) ([]models.RatingEntry, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}

	entries, err := s.repository.GetRating(ctx, requesterID, familyGroupID)
	if err != nil {
		return nil, err
	}

	rank := 1
	for i := range entries {
		if i > 0 && entries[i].Points < entries[i-1].Points {
			rank = i + 1
		}
		entries[i].Rank = rank
	}
	return entries, nil
}

func (s *Service) GetHistory(ctx context.Context, requesterID, familyGroupID int64) ([]models.TaskHistoryEntry, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}
	return s.repository.GetHistory(ctx, requesterID, familyGroupID)
}

func validateIDs(userID, familyGroupID int64) error {
	if userID <= 0 || familyGroupID <= 0 {
		return fmt.Errorf("%w: invalid identifier", points.ErrInvalidInput)
	}
	return nil
}
