package config

import (
	"os"
	"strings"
)

type Config struct {
	AppEnv            string
	ServerPort        string
	DBHost            string
	DBPort            string
	DBUser            string
	DBPassword        string
	DBName            string
	DBSSLMode         string
	JWTSecret         string
	BrevoAPIKey       string
	MailFromEmail     string
	MailFromName      string
	MagicLinkBaseURL  string
	TrustProxyHeaders bool
}

func Load() (*Config, error) {
	appEnv := strings.ToLower(getEnv("APP_ENV", "dev"))
	dbSSLMode := getEnv("DB_SSLMODE", "")
	if dbSSLMode == "" {
		dbSSLMode = "require"
		if appEnv == "dev" {
			dbSSLMode = "disable"
		}
	}
	jwtSecret := getEnv("JWT_SECRET", "")
	if appEnv == "dev" && jwtSecret == "" {
		jwtSecret = "super_secret_dev_key_change_this_before_deploy"
	}

	magicLinkBaseURL := getEnv("MAGIC_LINK_BASE_URL", "")
	if appEnv == "dev" && magicLinkBaseURL == "" {
		magicLinkBaseURL = "http://localhost:8080/api/auth/verify"
	}

	cfg := &Config{
		AppEnv:            appEnv,
		ServerPort:        getEnv("SERVER_PORT", "8080"),
		DBHost:            getEnv("DB_HOST", "localhost"),
		DBPort:            getEnv("DB_PORT", "5432"),
		DBUser:            getEnv("DB_USER", "chorly_user"),
		DBPassword:        getEnv("DB_PASSWORD", ""),
		DBName:            getEnv("DB_NAME", "chorly_db"),
		DBSSLMode:         dbSSLMode,
		JWTSecret:         jwtSecret,
		BrevoAPIKey:       getEnv("BREVO_API_KEY", ""),
		MailFromEmail:     getEnv("MAIL_FROM_EMAIL", ""),
		MailFromName:      getEnv("MAIL_FROM_NAME", "Chorly!"),
		MagicLinkBaseURL:  magicLinkBaseURL,
		TrustProxyHeaders: strings.EqualFold(getEnv("TRUST_PROXY_HEADERS", "false"), "true"),
	}

	return cfg, nil
}

func getEnv(key, fallback string) string {
	if value, exists := os.LookupEnv(key); exists {
		return value
	}
	return fallback
}
