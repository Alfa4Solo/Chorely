package points

import "errors"

var (
	ErrInvalidInput    = errors.New("invalid input")
	ErrNotFamilyMember = errors.New("user is not a member of this family")
)
