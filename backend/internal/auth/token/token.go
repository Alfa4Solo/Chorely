package token

import (
	"crypto/hmac"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"strconv"
	"strings"
	"time"
)

const AccessTokenTTL = 15 * time.Minute

const issuer = "chorly"

var ErrInvalidToken = errors.New("invalid or expired access token")

type claims struct {
	Subject   string `json:"sub"`
	IssuedAt  int64  `json:"iat"`
	ExpiresAt int64  `json:"exp"`
	Issuer    string `json:"iss"`
}

// SignAccessToken выпускает JWT (HS256) с userID в sub.
func SignAccessToken(userID int64, secret []byte, now time.Time) (string, error) {
	header, err := json.Marshal(struct {
		Algorithm string `json:"alg"`
		Type      string `json:"typ"`
	}{Algorithm: "HS256", Type: "JWT"})
	if err != nil {
		return "", fmt.Errorf("encode access token header: %w", err)
	}

	payload, err := json.Marshal(claims{
		Subject:   strconv.FormatInt(userID, 10),
		IssuedAt:  now.Unix(),
		ExpiresAt: now.Add(AccessTokenTTL).Unix(),
		Issuer:    issuer,
	})
	if err != nil {
		return "", fmt.Errorf("encode access token claims: %w", err)
	}

	unsigned := base64.RawURLEncoding.EncodeToString(header) + "." +
		base64.RawURLEncoding.EncodeToString(payload)

	return unsigned + "." + sign(unsigned, secret), nil
}

// ParseAccessToken проверяет подпись и срок действия, возвращает userID из sub.
func ParseAccessToken(tokenString string, secret []byte, now time.Time) (int64, error) {
	parts := strings.Split(tokenString, ".")
	if len(parts) != 3 {
		return 0, ErrInvalidToken
	}

	encodedHeader, err := base64.RawURLEncoding.DecodeString(parts[0])
	if err != nil {
		return 0, ErrInvalidToken
	}
	var header struct {
		Algorithm string `json:"alg"`
		Type      string `json:"typ"`
	}
	if err := json.Unmarshal(encodedHeader, &header); err != nil || header.Algorithm != "HS256" || header.Type != "JWT" {
		return 0, ErrInvalidToken
	}

	unsigned := parts[0] + "." + parts[1]
	expected := sign(unsigned, secret)
	if !hmac.Equal([]byte(parts[2]), []byte(expected)) {
		return 0, ErrInvalidToken
	}

	payload, err := base64.RawURLEncoding.DecodeString(parts[1])
	if err != nil {
		return 0, ErrInvalidToken
	}

	var c claims
	if err := json.Unmarshal(payload, &c); err != nil {
		return 0, ErrInvalidToken
	}

	if c.Issuer != issuer || now.Unix() >= c.ExpiresAt || c.ExpiresAt <= c.IssuedAt {
		return 0, ErrInvalidToken
	}

	userID, err := strconv.ParseInt(c.Subject, 10, 64)
	if err != nil || userID <= 0 {
		return 0, ErrInvalidToken
	}

	return userID, nil
}

func sign(unsigned string, secret []byte) string {
	mac := hmac.New(sha256.New, secret)
	mac.Write([]byte(unsigned))
	return base64.RawURLEncoding.EncodeToString(mac.Sum(nil))
}
