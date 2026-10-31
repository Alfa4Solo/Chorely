package main

import (
	"chorly/m/config"
	"chorly/m/internal/app"
	"log"
)

func main() {
	cfg, _ := config.Load()

	app, err := app.Run(cfg)
	if err != nil {
		log.Fatalf("Error running app: %s", err)
	}
	defer app.Close()

	if err := app.Server.Run(); err != nil {
		log.Fatal(err)
	}
}
