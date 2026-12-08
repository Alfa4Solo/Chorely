package app

import (
	"context"
	"database/sql"
	"errors"
	"fmt"
	"log/slog"
	"net"
	"net/http"
	"net/url"
	"os"
	"time"

	"chorly/m/config"
	"chorly/m/internal/auth/mailer"
	"chorly/m/internal/auth/repository"
	"chorly/m/internal/auth/service"
	authHTTP "chorly/m/internal/auth/transport/http"
	familyRepository "chorly/m/internal/family/repository"
	familyService "chorly/m/internal/family/service"
	familyHTTP "chorly/m/internal/family/transport/http"
	"chorly/m/internal/middleware"
	pointsRepository "chorly/m/internal/points/repository"
	pointsService "chorly/m/internal/points/service"
	pointsHTTP "chorly/m/internal/points/transport/http"
	"chorly/m/internal/server"
	settingsRepository "chorly/m/internal/settings/repository"
	settingsService "chorly/m/internal/settings/service"
	settingsHTTP "chorly/m/internal/settings/transport/http"
	taskRepository "chorly/m/internal/task/repository"
	taskService "chorly/m/internal/task/service"
	taskHTTP "chorly/m/internal/task/transport/http"
	wishRepository "chorly/m/internal/wish/repository"
	wishService "chorly/m/internal/wish/service"
	wishHTTP "chorly/m/internal/wish/transport/http"

	_ "github.com/lib/pq"
)

type App struct {
	Server *server.Server
	Config *config.Config
	Logger *slog.Logger
	db     *sql.DB
}

func Run(cfg *config.Config) (*App, error) {
	if cfg == nil {
		return nil, errors.New("app config is nil")
	}

	logger := slog.New(slog.NewJSONHandler(os.Stdout, &slog.HandlerOptions{Level: slog.LevelInfo}))

	mailer, err := createMailer(cfg, logger)
	if err != nil {
		return nil, err
	}

	db, err := sql.Open("postgres", databaseURL(cfg))
	if err != nil {
		return nil, fmt.Errorf("open PostgreSQL connection: %w", err)
	}

	ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancel()
	if err := db.PingContext(ctx); err != nil {
		db.Close()
		return nil, fmt.Errorf("connect to PostgreSQL: %w", err)
	}

	authService, err := service.NewService(
		repository.NewAuthRepository(db),
		mailer,
		cfg.MagicLinkBaseURL,
		cfg.JWTSecret,
	)
	if err != nil {
		db.Close()
		return nil, err
	}

	authHandler := authHTTP.NewHandler(authService, logger)

	familyRepo := familyRepository.NewFamilyRepository(db)
	familySvc, err := familyService.NewService(familyRepo)
	if err != nil {
		db.Close()
		return nil, err
	}
	familyHandler := familyHTTP.NewHandler(familySvc, logger)

	taskRepo := taskRepository.NewTaskRepository(db)
	taskSvc, err := taskService.NewService(taskRepo)
	if err != nil {
		db.Close()
		return nil, err
	}
	taskHandler := taskHTTP.NewHandler(taskSvc, logger)

	pointsRepo := pointsRepository.NewPointsRepository(db)
	pointsSvc, err := pointsService.NewService(pointsRepo)
	if err != nil {
		db.Close()
		return nil, err
	}
	pointsHandler := pointsHTTP.NewHandler(pointsSvc, logger)

	settingsRepo := settingsRepository.NewSettingsRepository(db)
	settingsSvc, err := settingsService.NewService(settingsRepo)
	if err != nil {
		db.Close()
		return nil, err
	}
	settingsHandler := settingsHTTP.NewHandler(settingsSvc, logger)

	wishRepo := wishRepository.NewWishRepository(db)
	wishSvc, err := wishService.NewService(wishRepo)
	if err != nil {
		db.Close()
		return nil, err
	}
	wishHandler := wishHTTP.NewHandler(wishSvc, logger)

	mux := http.NewServeMux()
	mux.HandleFunc("GET /api/health", func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusOK)
	})
	authHTTP.MapAuthRoutes(mux, authHandler, middleware.RequireAuth([]byte(cfg.JWTSecret)), cfg.TrustProxyHeaders)
	familyHTTP.MapFamilyRoutes(mux, familyHandler, middleware.RequireAuth([]byte(cfg.JWTSecret)), cfg.TrustProxyHeaders, familyHTTP.Subroutes{
		Rating:        pointsHandler.GetRating,
		History:       pointsHandler.GetHistory,
		SettingsGet:   settingsHandler.GetSettings,
		SettingsPatch: settingsHandler.UpdateSettings,
	})
	taskHTTP.MapTaskRoutes(mux, taskHandler, middleware.RequireAuth([]byte(cfg.JWTSecret)))
	wishHTTP.MapWishRoutes(mux, wishHandler, middleware.RequireAuth([]byte(cfg.JWTSecret)))

	httpServer, err := server.New(cfg, logger, mux)
	if err != nil {
		db.Close()
		return nil, err
	}

	return &App{
		Server: httpServer,
		Config: cfg,
		Logger: logger,
		db:     db,
	}, nil
}

func (a *App) Close() error {
	serverErr := a.Server.Close()
	dbErr := a.db.Close()
	return errors.Join(serverErr, dbErr)
}

func createMailer(cfg *config.Config, logger *slog.Logger) (service.Mailer, error) {
	if cfg.BrevoAPIKey == "" {
		if cfg.AppEnv == "dev" {
			return mailer.NewLogMailer(logger), nil
		}
		return nil, errors.New("BREVO_API_KEY is required outside development")
	}
	if cfg.MailFromEmail == "" {
		return nil, errors.New("MAIL_FROM_EMAIL is required when Brevo is enabled")
	}

	return mailer.NewBrevoMailer(cfg.BrevoAPIKey, cfg.MailFromEmail, cfg.MailFromName), nil
}

func databaseURL(cfg *config.Config) string {
	connectionURL := &url.URL{
		Scheme: "postgres",
		User:   url.UserPassword(cfg.DBUser, cfg.DBPassword),
		Host:   net.JoinHostPort(cfg.DBHost, cfg.DBPort),
		Path:   "/" + cfg.DBName,
	}
	query := connectionURL.Query()
	query.Set("sslmode", cfg.DBSSLMode)
	query.Set("connect_timeout", "5")
	connectionURL.RawQuery = query.Encode()
	return connectionURL.String()
}
