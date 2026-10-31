package config

import (
	"fmt"
	"os"
)

type Config struct {
	ServerPort  string
	DBHost      string
	DBPort      string
	DBUser      string
	DBPassword  string
	DBName      string
	JWTSecret   string
	BrevoAPIKey string
	BrevoSender string
}

func Load() (*Config, error) {
	cfg := &Config{
		ServerPort:  getEnv("SERVER_PORT", "8080"),
		DBHost:      getEnv("DB_HOST", "localhost"),
		DBPort:      getEnv("DB_PORT", "5432"),
		DBUser:      getEnv("DB_USER", "chorly_user"),
		DBPassword:  getEnv("DB_PASSWORD", ""),
		DBName:      getEnv("DB_NAME", "kindo_db"),
		JWTSecret:   getEnv("JWT_SECRET", "super_secret_dev_key"),
		BrevoAPIKey: getEnv("BREVO_API_KEY", ""),
		BrevoSender: getEnv("BREVO_SENDER_EMAIL", ""),
	}

	if cfg.BrevoAPIKey == "" {
		fmt.Println("WARNING: BREVO_API_KEY не задан. Отправка писем не будет работать.")
	}

	return cfg, nil
}

func getEnv(key, fallback string) string {
	if value, exists := os.LookupEnv(key); exists {
		return value
	}
	return fallback
}
