package token

import (
	"encoding/base64"
	"errors"
	"strings"
	"testing"
	"time"
)

func TestAccessTokenRoundTrip(t *testing.T) {
	now := time.Date(2026, time.November, 3, 12, 0, 0, 0, time.UTC)
	secret := []byte("01234567890123456789012345678901")

	accessToken, err := SignAccessToken(42, secret, now)
	if err != nil {
		t.Fatalf("sign access token: %v", err)
	}
	userID, err := ParseAccessToken(accessToken, secret, now.Add(AccessTokenTTL-time.Second))
	if err != nil {
		t.Fatalf("parse access token: %v", err)
	}
	if userID != 42 {
		t.Fatalf("expected user 42, got %d", userID)
	}
}

func TestAccessTokenRejectsExpiredToken(t *testing.T) {
	now := time.Date(2026, time.November, 3, 12, 0, 0, 0, time.UTC)
	secret := []byte("01234567890123456789012345678901")
	accessToken, err := SignAccessToken(42, secret, now)
	if err != nil {
		t.Fatalf("sign access token: %v", err)
	}

	if _, err := ParseAccessToken(accessToken, secret, now.Add(AccessTokenTTL)); !errors.Is(err, ErrInvalidToken) {
		t.Fatalf("expected ErrInvalidToken, got %v", err)
	}
}

func TestAccessTokenRejectsWrongSecret(t *testing.T) {
	now := time.Now()
	accessToken, err := SignAccessToken(42, []byte("01234567890123456789012345678901"), now)
	if err != nil {
		t.Fatalf("sign access token: %v", err)
	}

	if _, err := ParseAccessToken(accessToken, []byte("12345678901234567890123456789012"), now); !errors.Is(err, ErrInvalidToken) {
		t.Fatalf("expected ErrInvalidToken, got %v", err)
	}
}

func TestAccessTokenRejectsUnexpectedAlgorithmHeader(t *testing.T) {
	now := time.Now()
	secret := []byte("01234567890123456789012345678901")
	accessToken, err := SignAccessToken(42, secret, now)
	if err != nil {
		t.Fatalf("sign access token: %v", err)
	}

	parts := strings.Split(accessToken, ".")
	header := base64.RawURLEncoding.EncodeToString([]byte(`{"alg":"HS512","typ":"JWT"}`))
	unsigned := header + "." + parts[1]
	accessToken = unsigned + "." + sign(unsigned, secret)

	if _, err := ParseAccessToken(accessToken, secret, now); !errors.Is(err, ErrInvalidToken) {
		t.Fatalf("expected ErrInvalidToken, got %v", err)
	}
}
