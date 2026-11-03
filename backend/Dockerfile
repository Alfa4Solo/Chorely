FROM golang:1.27-alpine3.24 AS build
WORKDIR /app
COPY backend/go.mod backend/go.sum ./
RUN go mod download
COPY backend ./backend
WORKDIR /app/backend
RUN CGO_ENABLED=0 GOOS=linux go build -trimpath -o /app/chorly ./cmd/api

FROM alpine:3.24
RUN apk add --no-cache ca-certificates && adduser -D -H -u 10001 chorly
WORKDIR /app
COPY --from=build /app/chorly ./chorly
USER chorly
EXPOSE 8080
CMD ["./chorly"]
