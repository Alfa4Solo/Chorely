package server

import (
	"context"
	"errors"
	"fmt"
	"log/slog"
	"net/http"
	"time"

	"chorly/m/config"
	"chorly/m/internal/middleware"
)

// Server — тонкая обёртка над http.Server: порт, таймауты, graceful shutdown.
// Ничего не знает о бизнес-фичах — готовый handler собирается в composition root (app).
type Server struct {
	httpServer *http.Server
}

func New(cfg *config.Config, logger *slog.Logger, handler http.Handler) (*Server, error) {
	if cfg == nil {
		return nil, errors.New("server config is nil")
	}

	if cfg.ServerPort == "" {
		return nil, errors.New("server port is empty")
	}

	if logger == nil {
		logger = slog.Default()
	}
	if handler == nil {
		return nil, errors.New("http handler is nil")
	}

	return &Server{httpServer: &http.Server{
		Addr:              fmt.Sprintf(":%s", cfg.ServerPort),
		Handler:           middleware.LoggingMiddleware(logger)(middleware.RecoveryMiddleware(logger)(handler)),
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       15 * time.Second,
		WriteTimeout:      30 * time.Second,
		IdleTimeout:       60 * time.Second,
		MaxHeaderBytes:    1 << 20,
	}}, nil
}

func (s *Server) Run() error {
	if err := s.httpServer.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
		return err
	}

	return nil
}

func (s *Server) Close() error {
	ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancel()

	return s.httpServer.Shutdown(ctx)
}
