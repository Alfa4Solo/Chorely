package main

import (
	"context"
	"errors"
	"fmt"
	"log/slog"
	"os"
	"os/signal"
	"syscall"

	"chorly/m/config"
	"chorly/m/internal/app"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil))
	if err := run(logger); err != nil {
		logger.Error("application failed", "error", err)
		os.Exit(1)
	}
}

func run(logger *slog.Logger) error {
	cfg, err := config.Load()
	if err != nil {
		return fmt.Errorf("load config: %w", err)
	}

	application, err := app.Run(cfg)
	if err != nil {
		return fmt.Errorf("initialize app: %w", err)
	}

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	serverErrors := make(chan error, 1)
	go func() {
		serverErrors <- application.Server.Run()
	}()

	select {
	case <-ctx.Done():
		logger.Info("shutdown requested")
		closeErr := application.Close()
		serverErr := <-serverErrors
		return errors.Join(closeErr, serverErr)
	case serverErr := <-serverErrors:
		return errors.Join(serverErr, application.Close())
	}
}
