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

// RequireAuth проверяет Bearer JWT (HS256) и кладёт user_id из sub в контекст.
func RequireAuth(jwtSecret []byte) func(http.Handler) http.Handler {
	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			header := r.Header.Get("Authorization")
			tokenString, ok := strings.CutPrefix(header, "Bearer ")
			if !ok || tokenString == "" {
				writeUnauthorized(w, r, "Требуется авторизация")
				return
			}

			userID, err := token.ParseAccessToken(tokenString, jwtSecret, time.Now())
			if err != nil {
				writeUnauthorized(w, r, "Токен недействителен или истёк")
				return
			}

			ctx := context.WithValue(r.Context(), userIDContextKey{}, userID)
			next.ServeHTTP(w, r.WithContext(ctx))
		})
	}
}

func writeUnauthorized(w http.ResponseWriter, r *http.Request, message string) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(http.StatusUnauthorized)
	json.NewEncoder(w).Encode(struct {
		Code    string `json:"code"`
		Message string `json:"message"`
	}{Code: "UNAUTHORIZED", Message: message})
}
