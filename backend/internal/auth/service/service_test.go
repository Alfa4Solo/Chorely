package service

import (
	"chorly/m/internal/auth"
	"chorly/m/internal/auth/token"
	"chorly/m/internal/models"
	"context"
	"encoding/base64"
	"errors"
	"testing"
	"time"
)

type fakeRepository struct {
	user                   *models.User
	createdTokenHash       string
	createdAt              time.Time
	expiresAt              time.Time
	rotatedOldHash         string
	rotatedNewHash         string
	revokedTokenHash       string
	rotateErr              error
	rotateCallCount        int
	createSessionErr       error
	createSessionCall      int
	deletedUserID          int64
	deletedUserSuccessorID int64
	deleteErr              error
}

func (r *fakeRepository) CreateMagicLink(context.Context, string, string, time.Time) error {
	return nil
}

func (r *fakeRepository) ConsumeMagicLink(context.Context, string) (*models.User, error) {
	return r.user, nil
}

func (r *fakeRepository) GetUserByID(context.Context, int64) (*models.User, error) {
	return r.user, nil
}

func (r *fakeRepository) UpdateProfile(context.Context, int64, *string, *string, bool) (*models.User, error) {
	return r.user, nil
}

func (r *fakeRepository) CreateSession(_ context.Context, _ int64, tokenHash string, now, expiresAt time.Time) error {
	r.createSessionCall++
	r.createdTokenHash = tokenHash
	r.createdAt = now
	r.expiresAt = expiresAt
	return r.createSessionErr
}

func (r *fakeRepository) RotateSession(_ context.Context, oldHash, newHash string, _ time.Time) (*models.User, error) {
	r.rotateCallCount++
	r.rotatedOldHash = oldHash
	r.rotatedNewHash = newHash
	if r.rotateErr != nil {
		return nil, r.rotateErr
	}
	return r.user, nil
}

func (r *fakeRepository) RevokeSession(_ context.Context, tokenHash string, _ time.Time) error {
	r.revokedTokenHash = tokenHash
	return nil
}

func (r *fakeRepository) DeleteUser(_ context.Context, userID, successorUserID int64) error {
	r.deletedUserID = userID
	r.deletedUserSuccessorID = successorUserID
	return r.deleteErr
}

type fakeMailer struct{}

func (fakeMailer) SendMagicLink(context.Context, string, string) error { return nil }

func TestVerifyMagicLinkCreatesSession(t *testing.T) {
	repository := &fakeRepository{user: &models.User{ID: 42}}
	service := newTestService(t, repository)
	magicLinkToken := validTestToken(1)

	tokens, err := service.VerifyMagicLink(context.Background(), magicLinkToken)
	if err != nil {
		t.Fatalf("verify magic link: %v", err)
	}
	if tokens.AccessToken == "" || tokens.RefreshToken == "" {
		t.Fatalf("expected both tokens, got %+v", tokens)
	}
	if repository.createSessionCall != 1 {
		t.Fatalf("expected one new session, got %d", repository.createSessionCall)
	}
	if repository.createdTokenHash != hashToken(tokens.RefreshToken) {
		t.Fatal("repository did not receive the refresh token hash")
	}
	if repository.createdTokenHash == tokens.RefreshToken {
		t.Fatal("raw refresh token must not be persisted")
	}
	if !repository.createdAt.Equal(service.now()) || !repository.expiresAt.Equal(service.now().Add(RefreshTokenTTL)) {
		t.Fatalf("unexpected session lifetime: %s - %s", repository.createdAt, repository.expiresAt)
	}

	userID, err := token.ParseAccessToken(tokens.AccessToken, service.jwtSecret, service.now())
	if err != nil || userID != 42 {
		t.Fatalf("unexpected access token: userID=%d error=%v", userID, err)
	}
}

func TestRefreshSessionRotatesToken(t *testing.T) {
	repository := &fakeRepository{user: &models.User{ID: 42}}
	service := newTestService(t, repository)
	oldRefreshToken := validTestToken(2)

	tokens, err := service.RefreshSession(context.Background(), oldRefreshToken)
	if err != nil {
		t.Fatalf("refresh session: %v", err)
	}
	if repository.rotatedOldHash != hashToken(oldRefreshToken) {
		t.Fatal("repository did not receive the current token hash")
	}
	if repository.rotatedNewHash != hashToken(tokens.RefreshToken) {
		t.Fatal("repository did not receive the new token hash")
	}
	if tokens.RefreshToken == oldRefreshToken {
		t.Fatal("refresh token was not rotated")
	}
	if tokens.AccessToken == "" {
		t.Fatal("expected a new access token")
	}
}

func TestRefreshSessionRejectsMalformedToken(t *testing.T) {
	repository := &fakeRepository{user: &models.User{ID: 42}}
	service := newTestService(t, repository)

	if _, err := service.RefreshSession(context.Background(), "invalid"); !errors.Is(err, auth.ErrInvalidRefreshToken) {
		t.Fatalf("expected ErrInvalidRefreshToken, got %v", err)
	}
	if repository.rotateCallCount != 0 {
		t.Fatal("repository must not be called for a malformed token")
	}
}

func TestRefreshSessionPropagatesReuseDetection(t *testing.T) {
	repository := &fakeRepository{user: &models.User{ID: 42}, rotateErr: auth.ErrRefreshTokenReuse}
	service := newTestService(t, repository)

	if _, err := service.RefreshSession(context.Background(), validTestToken(3)); !errors.Is(err, auth.ErrRefreshTokenReuse) {
		t.Fatalf("expected ErrRefreshTokenReuse, got %v", err)
	}
}

func TestLogoutRevokesSessionByTokenHash(t *testing.T) {
	repository := &fakeRepository{}
	service := newTestService(t, repository)
	refreshToken := validTestToken(4)

	if err := service.Logout(context.Background(), refreshToken); err != nil {
		t.Fatalf("logout: %v", err)
	}
	if repository.revokedTokenHash != hashToken(refreshToken) {
		t.Fatal("repository did not receive the refresh token hash")
	}
}

func newTestService(t *testing.T, repository *fakeRepository) *Service {
	t.Helper()
	service, err := NewService(repository, fakeMailer{}, "https://example.com/api/auth/verify", "01234567890123456789012345678901")
	if err != nil {
		t.Fatalf("create service: %v", err)
	}
	service.now = func() time.Time {
		return time.Date(2026, time.November, 3, 12, 0, 0, 0, time.UTC)
	}
	return service
}

func validTestToken(seed byte) string {
	raw := make([]byte, 32)
	for i := range raw {
		raw[i] = seed
	}
	return base64.RawURLEncoding.EncodeToString(raw)
}

func TestDeleteAccountDelegatesToRepository(t *testing.T) {
	repository := &fakeRepository{}
	service := newTestService(t, repository)

	if err := service.DeleteAccount(context.Background(), 42, 17); err != nil {
		t.Fatalf("delete account: %v", err)
	}
	if repository.deletedUserSuccessorID != 17 {
		t.Fatalf("unexpected successor ID: %d", repository.deletedUserSuccessorID)
	}
	if repository.deletedUserID != 42 {
		t.Fatalf("expected repository DeleteUser called with userID 42, got %d", repository.deletedUserID)
	}
}

func TestDeleteAccountPropagatesFamilyOwnerError(t *testing.T) {
	repository := &fakeRepository{deleteErr: auth.ErrUserIsFamilyOwner}
	service := newTestService(t, repository)

	err := service.DeleteAccount(context.Background(), 42, 0)
	if !errors.Is(err, auth.ErrUserIsFamilyOwner) {
		t.Fatalf("expected ErrUserIsFamilyOwner, got %v", err)
	}
}
