package models

import "time"

type Task struct {
	ID            int64
	FamilyGroupID int64
	CreatorID     int64
	AssigneeID    *int64
	TaskName      string
	Description   *string
	Status        string
	Points        int
	DueAt         *time.Time
	PeriodID      int64
	CreatedAt     time.Time
	UpdatedAt     time.Time
	DeletedAt     *time.Time
}
