package family

import "errors"

var (
	ErrInvalidInput         = errors.New("invalid input")
	ErrFamilyNotFound       = errors.New("family not found")
	ErrInviteNotFound       = errors.New("invite code not found")
	ErrNotFamilyMember      = errors.New("user is not a member of this family")
	ErrMemberNotFound       = errors.New("family member not found")
	ErrAlreadyInFamily      = errors.New("user already belongs to a family")
	ErrForbidden            = errors.New("insufficient family permissions")
	ErrFamilyMustHaveParent = errors.New("family must have at least one parent")
)
