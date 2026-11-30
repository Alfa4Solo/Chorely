package models

import "time"

type Bank struct {
	FamilyGroupID int64
	Balance       int
}

type RatingEntry struct {
	UserID          int64
	Name            string
	RoleDisplayName *string
	Points          int
	Rank            int
}

type TaskHistoryEntry struct {
	TaskID      int64
	Name        string
	AssigneeID  *int64
	Points      int
	CompletedAt time.Time
}
