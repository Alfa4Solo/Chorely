package app

import (
	"chorly/m/config"
	"chorly/m/internal/server"
)

type App struct {
	Server *server.Server
	Config *config.Config
}

func Run(cfg *config.Config) (*App, error) {
	httpServer, err := server.New(cfg)
	if err != nil {
		return nil, err
	}

	return &App{
		Server: httpServer,
		Config: cfg,
	}, nil
}

func (a *App) Close() error {
	return a.Server.Close()
}
