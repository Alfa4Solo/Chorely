# Chorely!
Chorely! — семейный тудулист. Chorely! превращает домашние дела в семейную игру, где очки — это вклад, а награда — реальное желание, утверждённое родителями. Побеждает не один, а выигрывает вся семья.

## Backend

Требования: Go 1.27 и Docker Compose. В корневом `.env` задайте `POSTGRES_PASSWORD` перед локальным запуском.

```bash
docker compose --env-file .env -f deploy/docker-compose.yml -f deploy/docker-compose.local.yml up --build
```

Локальный API доступен на `http://localhost:8080/api`, health-check — `GET /health`. В dev-режиме magic link не отправляется по email, а выводится в логи контейнера `app`.

Для Swagger UI используйте profile `docs`; интерфейс будет доступен на `http://localhost:8081`:

```bash
docker compose --env-file .env -f deploy/docker-compose.yml -f deploy/docker-compose.local.yml --profile docs up --build
```

Для production необходимы `DOMAIN`, `JWT_SECRET` (не менее 32 байт), `MAGIC_LINK_BASE_URL` с HTTPS, `BREVO_API_KEY` и `MAIL_FROM_EMAIL`. Например, `MAGIC_LINK_BASE_URL=https://example.com/api/auth/verify`.

Проверки backend:

```bash
cd backend
go test ./...
go vet ./...
```
