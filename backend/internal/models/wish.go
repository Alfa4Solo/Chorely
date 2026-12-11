package models

import "time"

type Wish struct {
	ID            int64
	FamilyGroupID int64
	CreatedBy     *int64
	Title         string
	Description   *string
	Price         int
	Status        string
	ApprovedBy    *int64
	CreatedAt     time.Time
	PurchasedAt   *time.Time
	FulfilledAt   *time.Time
}
