FROM golang:1.27-alpine3.24 AS build
WORKDIR /app
COPY backend/go.mod backend/go.sum ./
RUN go mod download
COPY backend ./backend
WORKDIR /app/backend
RUN CGO_ENABLED=0 GOOS=linux go build -trimpath -o /app/kindo ./cmd/api

FROM alpine:3.24
RUN apk add --no-cache ca-certificates && adduser -D -H -u 10001 kindo
WORKDIR /app
COPY --from=build /app/kindo ./kindo
USER kindo
EXPOSE 8080
CMD ["./kindo"]
