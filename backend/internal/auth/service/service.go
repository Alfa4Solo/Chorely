package service

import (
	"chorly/m/internal/auth/repository"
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

var (
	ErrEmailDelivery    = errors.New("magic link email delivery failed")
	ErrInvalidMagicLink = repository.ErrInvalidMagicLink
)

type MagicLinkRepository interface {
	CreateMagicLink(context.Context, string, string, time.Time) error
	ConsumeMagicLink(context.Context, string) (*models.User, error)
	GetUserByID(context.Context, int64) (*models.User, error)
}

type Mailer interface {
	SendMagicLink(context.Context, string, string) error
}

type Service struct {
	repository MagicLinkRepository
	mailer     Mailer
	baseURL    *url.URL
	jwtSecret  []byte
	now        func() time.Time
}

func NewService(repo MagicLinkRepository, mailer Mailer, magicLinkBaseURL, jwtSecret string) (*Service, error) {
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
	rawToken, err := newMagicLinkToken()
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

func (s *Service) VerifyMagicLink(ctx context.Context, rawToken string) (string, *models.User, error) {
	decoded, err := base64.RawURLEncoding.DecodeString(rawToken)
	if err != nil || len(decoded) != 32 {
		return "", nil, ErrInvalidMagicLink
	}

	user, err := s.repository.ConsumeMagicLink(ctx, hashToken(rawToken))
	if err != nil {
		return "", nil, err
	}

	accessToken, err := token.SignAccessToken(user.ID, s.jwtSecret, s.now())
	if err != nil {
		return "", nil, err
	}

	return accessToken, user, nil
}

// Me возвращает профиль пользователя по id из access token.
func (s *Service) Me(ctx context.Context, userID int64) (*models.User, error) {
	return s.repository.GetUserByID(ctx, userID)
}

func newMagicLinkToken() (string, error) {
	var raw [32]byte
	if _, err := rand.Read(raw[:]); err != nil {
		return "", err
	}

	return base64.RawURLEncoding.EncodeToString(raw[:]), nil
}

func hashToken(rawToken string) string {
	hash := sha256.Sum256([]byte(rawToken))
	return hex.EncodeToString(hash[:])
}
