package settings

import "errors"

var (
	ErrInvalidInput    = errors.New("invalid input")
	ErrNotFamilyMember = errors.New("user is not a member of this family")
	ErrForbidden       = errors.New("insufficient settings permissions")
)
