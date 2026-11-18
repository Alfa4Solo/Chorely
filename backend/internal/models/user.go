package models

import "time"

type User struct {
	ID              int64      `json:"id"`
	Email           string     `json:"email"`
	EmailVerified   bool       `json:"email_verified"`
	Name            string     `json:"name"`
	RoleID          int        `json:"role_id"`
	Role            string     `json:"role"`
	RoleDisplayName *string    `json:"role_display_name,omitempty"`
	FamilyGroupID   *int64     `json:"family_group_id,omitempty"`
	FamilyJoinedAt  *time.Time `json:"family_joined_at,omitempty"`
	CreatedAt       time.Time  `json:"created_at"`
}
