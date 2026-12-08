package service

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"

	"chorly/m/internal/models"
	"chorly/m/internal/wish"
)

const (
	maxWishTitleLength       = 200
	maxWishDescriptionLength = 1000
	maxWishPrice             = 100000
)

type Repository interface {
	CreateWish(context.Context, int64, int64, string, *string, int) (*models.Wish, error)
	ListWishes(context.Context, int64, int64) ([]models.Wish, error)
	UpdateWish(context.Context, int64, int64, wish.UpdateInput) (*models.Wish, error)
	DeleteWish(context.Context, int64, int64) error
	ApproveWish(context.Context, int64, int64) (*models.Wish, error)
	RejectWish(context.Context, int64, int64) (*models.Wish, error)
	BuyWish(context.Context, int64, int64, time.Time) (*models.Wish, error)
	FulfillWish(context.Context, int64, int64, time.Time) (*models.Wish, error)
}

type Service struct {
	repository Repository
	now        func() time.Time
}

func NewService(repo Repository) (*Service, error) {
	if repo == nil {
		return nil, errors.New("wish repository is nil")
	}
	return &Service{repository: repo, now: time.Now}, nil
}

func (s *Service) CreateWish(ctx context.Context, userID, familyGroupID int64, title string, description *string, price int) (*models.Wish, error) {
	if err := validateIDs(userID, familyGroupID); err != nil {
		return nil, err
	}
	title = strings.TrimSpace(title)
	if title == "" || len(title) > maxWishTitleLength {
		return nil, fmt.Errorf("%w: invalid wish title", wish.ErrInvalidInput)
	}
	if description != nil {
		value := strings.TrimSpace(*description)
		if len(value) > maxWishDescriptionLength {
			return nil, fmt.Errorf("%w: wish description is too long", wish.ErrInvalidInput)
		}
		if value == "" {
			description = nil
		} else {
			description = &value
		}
	}
	if price <= 0 || price > maxWishPrice {
		return nil, fmt.Errorf("%w: invalid wish price", wish.ErrInvalidInput)
	}
	return s.repository.CreateWish(ctx, userID, familyGroupID, title, description, price)
}

func (s *Service) ListWishes(ctx context.Context, requesterID, familyGroupID int64) ([]models.Wish, error) {
	if err := validateIDs(requesterID, familyGroupID); err != nil {
		return nil, err
	}
	return s.repository.ListWishes(ctx, requesterID, familyGroupID)
}

func (s *Service) UpdateWish(ctx context.Context, userID, wishID int64, input wish.UpdateInput) (*models.Wish, error) {
	if err := validateIDs(userID, wishID); err != nil {
		return nil, err
	}
	if input.Title == nil && !input.UpdateDescription && input.Price == nil {
		return nil, fmt.Errorf("%w: at least one field is required", wish.ErrInvalidInput)
	}
	if input.Title != nil {
		title := strings.TrimSpace(*input.Title)
		if title == "" || len(title) > maxWishTitleLength {
			return nil, fmt.Errorf("%w: invalid wish title", wish.ErrInvalidInput)
		}
		input.Title = &title
	}
	if input.UpdateDescription && input.Description != nil {
		description := strings.TrimSpace(*input.Description)
		if len(description) > maxWishDescriptionLength {
			return nil, fmt.Errorf("%w: wish description is too long", wish.ErrInvalidInput)
		}
		if description == "" {
			input.Description = nil
		} else {
			input.Description = &description
		}
	}
	if input.Price != nil && (*input.Price <= 0 || *input.Price > maxWishPrice) {
		return nil, fmt.Errorf("%w: invalid wish price", wish.ErrInvalidInput)
	}
	return s.repository.UpdateWish(ctx, userID, wishID, input)
}

func (s *Service) DeleteWish(ctx context.Context, userID, wishID int64) error {
	if err := validateIDs(userID, wishID); err != nil {
		return err
	}
	return s.repository.DeleteWish(ctx, userID, wishID)
}

func (s *Service) ApproveWish(ctx context.Context, requesterID, wishID int64) (*models.Wish, error) {
	if err := validateIDs(requesterID, wishID); err != nil {
		return nil, err
	}
	return s.repository.ApproveWish(ctx, requesterID, wishID)
}

func (s *Service) RejectWish(ctx context.Context, requesterID, wishID int64) (*models.Wish, error) {
	if err := validateIDs(requesterID, wishID); err != nil {
		return nil, err
	}
	return s.repository.RejectWish(ctx, requesterID, wishID)
}

func (s *Service) BuyWish(ctx context.Context, userID, wishID int64) (*models.Wish, error) {
	if err := validateIDs(userID, wishID); err != nil {
		return nil, err
	}
	return s.repository.BuyWish(ctx, userID, wishID, s.now())
}

func (s *Service) FulfillWish(ctx context.Context, requesterID, wishID int64) (*models.Wish, error) {
	if err := validateIDs(requesterID, wishID); err != nil {
		return nil, err
	}
	return s.repository.FulfillWish(ctx, requesterID, wishID, s.now())
}

func validateIDs(userID, entityID int64) error {
	if userID <= 0 || entityID <= 0 {
		return fmt.Errorf("%w: invalid identifier", wish.ErrInvalidInput)
	}
	return nil
}
