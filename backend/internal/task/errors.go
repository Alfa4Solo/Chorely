package task

import (
	"errors"
	"time"
)

var (
	ErrInvalidInput      = errors.New("invalid input")
	ErrTaskNotFound      = errors.New("task not found")
	ErrFamilyNotFound    = errors.New("family not found")
	ErrNotFamilyMember   = errors.New("user is not a member of this family")
	ErrForbidden         = errors.New("insufficient task permissions")
	ErrInvalidTransition = errors.New("invalid task status transition")
)

const (
	StatusTodo          = "todo"
	StatusInProgress    = "in_progress"
	StatusPendingReview = "pending_approve"
	StatusDone          = "done"
)

type CreateInput struct {
	FamilyGroupID int64
	AssigneeID    *int64
	Name          string
	Description   *string
	Points        int
	DueAt         *time.Time
}

type UpdateInput struct {
	Name              *string
	Description       *string
	UpdateDescription bool
	AssigneeID        *int64
	UpdateAssignee    bool
	Points            *int
	DueAt             *time.Time
	UpdateDueAt       bool
}
