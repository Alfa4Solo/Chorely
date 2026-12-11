package family

import "errors"

var (
	ErrInvalidInput          = errors.New("invalid input")
	ErrFamilyNotFound        = errors.New("family not found")
	ErrInviteNotFound        = errors.New("invite code not found")
	ErrNotFamilyMember       = errors.New("user is not a member of this family")
	ErrMemberNotFound        = errors.New("family member not found")
	ErrAlreadyInFamily       = errors.New("user already belongs to a family")
	ErrForbidden             = errors.New("insufficient family permissions")
	ErrSuccessorRequired     = errors.New("select another parent as owner")
	ErrInvalidSuccessor      = errors.New("selected successor is no longer eligible")
	ErrConfirmFamilyDeletion = errors.New("confirm family deletion")
	ErrOwnerMustBeParent     = errors.New("family owner must remain a parent")
	ErrFamilyMustHaveParent  = errors.New("family must have at least one parent")
)
