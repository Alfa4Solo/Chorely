package http

import (
	_ "embed"
	"net/http"
)

//go:embed verify_page.html
var verifyPageHTML []byte

// VerifyPage отдаёт страницу подтверждения входа по magic link.
// Почтовые сканеры открывают ссылку по GET — страница лишь показывает кнопку,
// токен гасится только после явного клика (POST /api/auth/verify из JS страницы).
func (h *Handler) VerifyPage(w http.ResponseWriter, r *http.Request) {
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.WriteHeader(http.StatusOK)
	if _, err := w.Write(verifyPageHTML); err != nil {
		h.logger.ErrorContext(r.Context(), "write verify page failed", "error", err)
	}
}
