package server

import (
	"context"
	"errors"
	"fmt"
	"net/http"
	"time"

	"chorly/m/config"
)

type Server struct {
	httpServer *http.Server
}

func New(cfg *config.Config) (*Server, error) {
	if cfg == nil {
		return nil, errors.New("server config is nil")
	}

	if cfg.ServerPort == "" {
		return nil, errors.New("server port is empty")
	}

	s := &Server{}
	s.httpServer = &http.Server{
		Addr:              fmt.Sprintf(":%s", cfg.ServerPort),
		Handler:           s.MapHandlers(),
		ReadHeaderTimeout: 5 * time.Second,
	}

	return s, nil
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
