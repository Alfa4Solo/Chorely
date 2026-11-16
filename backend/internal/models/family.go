package models

import "time"

type Family struct {
	ID                  int64
	Name                string
	OwnerUserID         int64
	InviteCode          string
	InviteCodeUpdatedAt time.Time
	CreatedAt           time.Time
}

type FamilyMember struct {
	UserID          int64
	Email           string
	Name            string
	Role            string
	RoleDisplayName *string
	IsOwner         bool
	FamilyJoinedAt  time.Time
	CreatedAt       time.Time
}

type FamilyJoinPreview struct {
	FamilyGroupID int64
	Name          string
	MemberCount   int
}
