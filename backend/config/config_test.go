package config

import (
	"strings"
	"testing"
)

func TestLoadUsesDevelopmentDefaults(t *testing.T) {
	t.Setenv("APP_ENV", "dev")
	t.Setenv("JWT_SECRET", "")
	t.Setenv("MAGIC_LINK_BASE_URL", "")

	cfg, err := Load()
	if err != nil {
		t.Fatalf("load development config: %v", err)
	}
	if len(cfg.JWTSecret) < 32 {
		t.Fatal("expected a development JWT secret")
	}
	if cfg.MagicLinkBaseURL == "" || cfg.DBSSLMode != "disable" {
		t.Fatalf("unexpected development defaults: %+v", cfg)
	}
}

func TestLoadRequiresProductionJWTSecret(t *testing.T) {
	t.Setenv("APP_ENV", "prod")
	t.Setenv("JWT_SECRET", "")
	t.Setenv("MAGIC_LINK_BASE_URL", "https://example.com/api/auth/verify")

	if _, err := Load(); err == nil || !strings.Contains(err.Error(), "JWT_SECRET") {
		t.Fatalf("expected JWT_SECRET validation error, got %v", err)
	}
}

func TestLoadRequiresProductionHTTPSMagicLink(t *testing.T) {
	t.Setenv("APP_ENV", "prod")
	t.Setenv("JWT_SECRET", "01234567890123456789012345678901")
	t.Setenv("MAGIC_LINK_BASE_URL", "http://example.com/api/auth/verify")

	if _, err := Load(); err == nil || !strings.Contains(err.Error(), "MAGIC_LINK_BASE_URL") {
		t.Fatalf("expected MAGIC_LINK_BASE_URL validation error, got %v", err)
	}
}
