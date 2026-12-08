package wish

import "errors"

var (
	ErrInvalidInput       = errors.New("invalid input")
	ErrWishNotFound       = errors.New("wish not found")
	ErrNotFamilyMember    = errors.New("user is not a member of this family")
	ErrForbidden          = errors.New("insufficient wish permissions")
	ErrInvalidTransition  = errors.New("invalid wish status transition")
	ErrInsufficientPoints = errors.New("insufficient points")
)

const (
	StatusPending   = "pending"
	StatusApproved  = "approved"
	StatusRejected  = "rejected"
	StatusPurchased = "purchased"
	StatusFulfilled = "fulfilled"
)

type UpdateInput struct {
	Title             *string
	Description       *string
	UpdateDescription bool
	Price             *int
}
