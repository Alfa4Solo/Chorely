package auth

import "errors"

var (
	ErrInvalidMagicLink    = errors.New("invalid or expired magic link")
	ErrInvalidRefreshToken = errors.New("invalid or expired refresh token")
	ErrRefreshTokenReuse   = errors.New("refresh token reuse detected")
	ErrUserNotFound        = errors.New("user not found")
	ErrUserIsFamilyOwner   = errors.New("user is a family group owner")
)
