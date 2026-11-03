package main

import (
	"log/slog"
	"os"

	"chorly/m/config"
	"chorly/m/internal/app"
)

func main() {
	cfg, err := config.Load()
	if err != nil {
		slog.New(slog.NewJSONHandler(os.Stdout, nil)).Error("config load failed", "error", err)
		os.Exit(1)
	}

	app, err := app.Run(cfg)
	if err != nil {
		slog.New(slog.NewJSONHandler(os.Stdout, nil)).Error("app start failed", "error", err)
		os.Exit(1)
	}
	defer app.Close()

	if err := app.Server.Run(); err != nil {
		slog.New(slog.NewJSONHandler(os.Stdout, nil)).Error("server run failed", "error", err)
		os.Exit(1)
	}
}
