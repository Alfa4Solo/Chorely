package service

import (
	"context"
	"errors"
	"fmt"
	"strings"
	"time"

	"chorly/m/internal/models"
	"chorly/m/internal/task"
)

const (
	maxTaskNameLength        = 200
	maxTaskDescriptionLength = 1000
	maxTaskPoints            = 10000
)

type Repository interface {
	CreateTask(context.Context, int64, task.CreateInput, time.Time) (*models.Task, error)
	ListTasks(context.Context, int64, int64) ([]models.Task, error)
	GetTask(context.Context, int64, int64) (*models.Task, error)
	UpdateTask(context.Context, int64, int64, task.UpdateInput, time.Time) (*models.Task, error)
	DeleteTask(context.Context, int64, int64, time.Time) error
	DoTask(context.Context, int64, int64, time.Time) (*models.Task, error)
	CompleteTask(context.Context, int64, int64, time.Time) (*models.Task, error)
	ApproveTask(context.Context, int64, int64, time.Time) (*models.Task, error)
	RejectTask(context.Context, int64, int64, time.Time) (*models.Task, error)
}

type Service struct {
	repository Repository
	now        func() time.Time
}

func NewService(repo Repository) (*Service, error) {
	if repo == nil {
		return nil, errors.New("task repository is nil")
	}
	return &Service{repository: repo, now: time.Now}, nil
}

func (s *Service) CreateTask(ctx context.Context, creatorID int64, input task.CreateInput) (*models.Task, error) {
	if err := validateCreateInput(&input); err != nil {
		return nil, err
	}
	return s.repository.CreateTask(ctx, creatorID, input, s.now())
}

func (s *Service) ListTasks(ctx context.Context, requesterID, familyGroupID int64) ([]models.Task, error) {
	return s.repository.ListTasks(ctx, requesterID, familyGroupID)
}

func (s *Service) GetTask(ctx context.Context, requesterID, taskID int64) (*models.Task, error) {
	return s.repository.GetTask(ctx, requesterID, taskID)
}

func (s *Service) UpdateTask(ctx context.Context, requesterID, taskID int64, input task.UpdateInput) (*models.Task, error) {
	if err := validateUpdateInput(&input); err != nil {
		return nil, err
	}
	return s.repository.UpdateTask(ctx, requesterID, taskID, input, s.now())
}

func (s *Service) DeleteTask(ctx context.Context, requesterID, taskID int64) error {
	return s.repository.DeleteTask(ctx, requesterID, taskID, s.now())
}

func (s *Service) DoTask(ctx context.Context, userID, taskID int64) (*models.Task, error) {
	return s.repository.DoTask(ctx, userID, taskID, s.now())
}

func (s *Service) CompleteTask(ctx context.Context, userID, taskID int64) (*models.Task, error) {
	return s.repository.CompleteTask(ctx, userID, taskID, s.now())
}

func (s *Service) ApproveTask(ctx context.Context, requesterID, taskID int64) (*models.Task, error) {
	return s.repository.ApproveTask(ctx, requesterID, taskID, s.now())
}

func (s *Service) RejectTask(ctx context.Context, requesterID, taskID int64) (*models.Task, error) {
	return s.repository.RejectTask(ctx, requesterID, taskID, s.now())
}

func validateCreateInput(input *task.CreateInput) error {
	name := strings.TrimSpace(input.Name)
	if name == "" || len(name) > maxTaskNameLength {
		return fmt.Errorf("%w: invalid task name", task.ErrInvalidInput)
	}
	input.Name = name

	if input.Description != nil {
		description := strings.TrimSpace(*input.Description)
		if len(description) > maxTaskDescriptionLength {
			return fmt.Errorf("%w: task description is too long", task.ErrInvalidInput)
		}
		if description == "" {
			input.Description = nil
		} else {
			input.Description = &description
		}
	}
	if input.Points < 0 || input.Points > maxTaskPoints {
		return fmt.Errorf("%w: invalid task points", task.ErrInvalidInput)
	}
	input.DueAt = normalizeDate(input.DueAt)
	return nil
}

func validateUpdateInput(input *task.UpdateInput) error {
	if input.Name == nil && !input.UpdateDescription && !input.UpdateAssignee && input.Points == nil && !input.UpdateDueAt {
		return fmt.Errorf("%w: at least one field is required", task.ErrInvalidInput)
	}

	if input.Name != nil {
		name := strings.TrimSpace(*input.Name)
		if name == "" || len(name) > maxTaskNameLength {
			return fmt.Errorf("%w: invalid task name", task.ErrInvalidInput)
		}
		input.Name = &name
	}

	if input.UpdateDescription && input.Description != nil {
		description := strings.TrimSpace(*input.Description)
		if len(description) > maxTaskDescriptionLength {
			return fmt.Errorf("%w: task description is too long", task.ErrInvalidInput)
		}
		if description == "" {
			input.Description = nil
		} else {
			input.Description = &description
		}
	}

	if input.Points != nil && (*input.Points < 0 || *input.Points > maxTaskPoints) {
		return fmt.Errorf("%w: invalid task points", task.ErrInvalidInput)
	}
	if input.UpdateDueAt {
		input.DueAt = normalizeDate(input.DueAt)
	}
	return nil
}

func normalizeDate(value *time.Time) *time.Time {
	if value == nil {
		return nil
	}
	normalized := time.Date(value.Year(), value.Month(), value.Day(), 0, 0, 0, 0, time.UTC)
	return &normalized
}
