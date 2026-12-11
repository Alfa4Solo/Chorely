package mailer

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"html"
	"log/slog"
	"net/http"
	"time"
)

type BrevoMailer struct {
	apiKey    string
	fromEmail string
	fromName  string
	client    *http.Client
}

func NewBrevoMailer(apiKey, fromEmail, fromName string) *BrevoMailer {
	return &BrevoMailer{
		apiKey:    apiKey,
		fromEmail: fromEmail,
		fromName:  fromName,
		client:    &http.Client{Timeout: 10 * time.Second},
	}
}

func (m *BrevoMailer) SendMagicLink(ctx context.Context, to, link string) error {
	body, err := json.Marshal(struct {
		Sender struct {
			Email string `json:"email"`
			Name  string `json:"name"`
		} `json:"sender"`
		To []struct {
			Email string `json:"email"`
		} `json:"to"`
		Subject     string `json:"subject"`
		HTMLContent string `json:"htmlContent"`
		TextContent string `json:"textContent"`
	}{
		Sender: struct {
			Email string `json:"email"`
			Name  string `json:"name"`
		}{Email: m.fromEmail, Name: m.fromName},
		To: []struct {
			Email string `json:"email"`
		}{{Email: to}},
		Subject:     "Вход в Chorely!",
		HTMLContent: `<!doctype html><html lang="ru"><body><p><a href="` + html.EscapeString(link) + `">Войти в Chorely!</a></p><p>Ссылка действует 20 минут.</p></body></html>`,
		TextContent: "Войти в Chorely!\n" + link + "\nСсылка действует 20 минут.",
	})
	if err != nil {
		return fmt.Errorf("encode Brevo email: %w", err)
	}

	req, err := http.NewRequestWithContext(ctx, http.MethodPost, "https://api.brevo.com/v3/smtp/email", bytes.NewReader(body))
	if err != nil {
		return fmt.Errorf("create Brevo request: %w", err)
	}
	req.Header.Set("api-key", m.apiKey)
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Accept", "application/json")

	resp, err := m.client.Do(req)
	if err != nil {
		return fmt.Errorf("send Brevo email: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode < http.StatusOK || resp.StatusCode >= http.StatusMultipleChoices {
		return fmt.Errorf("Brevo returned HTTP status %d", resp.StatusCode)
	}

	return nil
}

type LogMailer struct {
	logger *slog.Logger
}

func NewLogMailer(logger *slog.Logger) *LogMailer {
	if logger == nil {
		logger = slog.Default()
	}
	return &LogMailer{logger: logger}
}

func (m *LogMailer) SendMagicLink(ctx context.Context, _ string, link string) error {
	m.logger.InfoContext(ctx, "development magic link", "link", link)
	return nil
}
