package service

import (
	"chorly/m/internal/auth"
	"chorly/m/internal/auth/token"
	"chorly/m/internal/models"
	"context"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/hex"
	"errors"
	"fmt"
	"net/url"
	"time"
)

const magicLinkTTL = 20 * time.Minute
const RefreshTokenTTL = 30 * 24 * time.Hour

var ErrEmailDelivery = errors.New("magic link email delivery failed")

type Repository interface {
	CreateMagicLink(context.Context, string, string, time.Time) error
	ConsumeMagicLink(context.Context, string) (*models.User, error)
	GetUserByID(context.Context, int64) (*models.User, error)
	UpdateProfile(context.Context, int64, *string, *string, bool) (*models.User, error)
	DeleteUser(context.Context, int64, int64) error
	CreateSession(context.Context, int64, string, time.Time, time.Time) error
	RotateSession(context.Context, string, string, time.Time) (*models.User, error)
	RevokeSession(context.Context, string, time.Time) error
}

type Mailer interface {
	SendMagicLink(context.Context, string, string) error
}

type Tokens struct {
	AccessToken  string
	RefreshToken string
	User         *models.User
}

type Service struct {
	repository Repository
	mailer     Mailer
	baseURL    *url.URL
	jwtSecret  []byte
	now        func() time.Time
}

func NewService(repo Repository, mailer Mailer, magicLinkBaseURL, jwtSecret string) (*Service, error) {
	if repo == nil {
		return nil, errors.New("auth repository is nil")
	}
	if mailer == nil {
		return nil, errors.New("auth mailer is nil")
	}
	if len(jwtSecret) < 32 {
		return nil, errors.New("JWT secret must be at least 32 bytes")
	}

	baseURL, err := url.Parse(magicLinkBaseURL)
	if err != nil {
		return nil, fmt.Errorf("parse magic link base URL: %w", err)
	}
	if (baseURL.Scheme != "https" && baseURL.Scheme != "http") ||
		baseURL.Host == "" ||
		baseURL.User != nil ||
		baseURL.Fragment != "" {
		return nil, errors.New("magic link base URL must be an absolute HTTP(S) URL without credentials or fragment")
	}

	return &Service{
		repository: repo,
		mailer:     mailer,
		baseURL:    baseURL,
		jwtSecret:  []byte(jwtSecret),
		now:        time.Now,
	}, nil
}

func (s *Service) RequestMagicLink(ctx context.Context, email string) error {
	rawToken, err := newRandomToken()
	if err != nil {
		return fmt.Errorf("generate magic link token: %w", err)
	}

	expiresAt := s.now().Add(magicLinkTTL)
	if err := s.repository.CreateMagicLink(ctx, email, hashToken(rawToken), expiresAt); err != nil {
		return err
	}

	link := *s.baseURL
	query := link.Query()
	query.Set("token", rawToken)
	link.RawQuery = query.Encode()

	if err := s.mailer.SendMagicLink(ctx, email, link.String()); err != nil {
		return fmt.Errorf("%w: %w", ErrEmailDelivery, err)
	}

	return nil
}

func (s *Service) VerifyMagicLink(ctx context.Context, rawToken string) (*Tokens, error) {
	if !validRandomToken(rawToken) {
		return nil, auth.ErrInvalidMagicLink
	}

	user, err := s.repository.ConsumeMagicLink(ctx, hashToken(rawToken))
	if err != nil {
		return nil, err
	}

	return s.createSession(ctx, user)
}

func (s *Service) RefreshSession(ctx context.Context, rawToken string) (*Tokens, error) {
	if !validRandomToken(rawToken) {
		return nil, auth.ErrInvalidRefreshToken
	}

	newRefreshToken, err := newRandomToken()
	if err != nil {
		return nil, fmt.Errorf("generate refresh token: %w", err)
	}

	now := s.now()
	user, err := s.repository.RotateSession(ctx, hashToken(rawToken), hashToken(newRefreshToken), now)
	if err != nil {
		return nil, err
	}

	accessToken, err := token.SignAccessToken(user.ID, s.jwtSecret, now)
	if err != nil {
		return nil, err
	}

	return &Tokens{AccessToken: accessToken, RefreshToken: newRefreshToken, User: user}, nil
}

func (s *Service) Logout(ctx context.Context, rawToken string) error {
	return s.repository.RevokeSession(ctx, hashToken(rawToken), s.now())
}

func (s *Service) Me(ctx context.Context, userID int64) (*models.User, error) {
	return s.repository.GetUserByID(ctx, userID)
}

func (s *Service) UpdateProfile(ctx context.Context, userID int64, name, roleDisplayName *string, updateRoleDisplayName bool) (*models.User, error) {
	return s.repository.UpdateProfile(ctx, userID, name, roleDisplayName, updateRoleDisplayName)
}

func (s *Service) DeleteAccount(ctx context.Context, userID, successorUserID int64) error {
	return s.repository.DeleteUser(ctx, userID, successorUserID)
}

func (s *Service) createSession(ctx context.Context, user *models.User) (*Tokens, error) {
	refreshToken, err := newRandomToken()
	if err != nil {
		return nil, fmt.Errorf("generate refresh token: %w", err)
	}

	now := s.now()
	if err := s.repository.CreateSession(ctx, user.ID, hashToken(refreshToken), now, now.Add(RefreshTokenTTL)); err != nil {
		return nil, err
	}

	accessToken, err := token.SignAccessToken(user.ID, s.jwtSecret, now)
	if err != nil {
		return nil, err
	}

	return &Tokens{AccessToken: accessToken, RefreshToken: refreshToken, User: user}, nil
}

func newRandomToken() (string, error) {
	var raw [32]byte
	if _, err := rand.Read(raw[:]); err != nil {
		return "", err
	}

	return base64.RawURLEncoding.EncodeToString(raw[:]), nil
}

func validRandomToken(rawToken string) bool {
	decoded, err := base64.RawURLEncoding.DecodeString(rawToken)
	return err == nil && len(decoded) == 32
}

func hashToken(rawToken string) string {
	hash := sha256.Sum256([]byte(rawToken))
	return hex.EncodeToString(hash[:])
}
