package middleware

import (
	"context"
	"encoding/json"
	"net/http"
	"strings"
	"time"

	"chorly/m/internal/auth/token"
)

type userIDContextKey struct{}

// UserID возвращает идентификатор пользователя, положенный RequireAuth.
func UserID(ctx context.Context) (int64, bool) {
	userID, ok := ctx.Value(userIDContextKey{}).(int64)
	return userID, ok
}

// RequireAuth проверяет Bearer JWT и наличие аккаунта перед передачей user_id в обработчик.
func RequireAuth(jwtSecret []byte, userExists func(context.Context, int64) (bool, error)) func(http.Handler) http.Handler {
	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			header := r.Header.Get("Authorization")
			tokenString, ok := strings.CutPrefix(header, "Bearer ")
			if !ok || tokenString == "" {
				writeUnauthorized(w, "Требуется авторизация")
				return
			}

			userID, err := token.ParseAccessToken(tokenString, jwtSecret, time.Now())
			if err != nil {
				writeUnauthorized(w, "Токен недействителен или истёк")
				return
			}

			exists, err := userExists(r.Context(), userID)
			if err != nil {
				writeAuthError(w, http.StatusServiceUnavailable, "AUTH_UNAVAILABLE", "Не удалось проверить аккаунт")
				return
			}
			if !exists {
				writeUnauthorized(w, "Пользователь не найден")
				return
			}

			ctx := context.WithValue(r.Context(), userIDContextKey{}, userID)
			next.ServeHTTP(w, r.WithContext(ctx))
		})
	}
}

func writeUnauthorized(w http.ResponseWriter, message string) {
	writeAuthError(w, http.StatusUnauthorized, "UNAUTHORIZED", message)
}

func writeAuthError(w http.ResponseWriter, status int, code, message string) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	json.NewEncoder(w).Encode(struct {
		Code    string `json:"code"`
		Message string `json:"message"`
	}{Code: code, Message: message})
}
