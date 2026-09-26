# KinDo — Roadmap план на 6 спринтов

## Структура спринтов

- Sprint 0: 28.09.2026 — 11.10.2026
- Sprint 1: 12.10.2026 — 25.10.2026
- Sprint 2: 26.10.2026 — 08.11.2026
- Sprint 3: 09.11.2026 — 22.11.2026
- Sprint 4: 23.11.2026 — 06.12.2026
- Sprint 5: 07.12.2026 — 20.12.2026
- Sprint 6 (расширенный): 21.12.2026 — 14.01.2027

## Эпики

- `epic:infra` — CI/CD, Docker, деплой, OpenAPI, домен + HTTPS, infra
- `epic:onboarding` — регистрация, семья, роли, приглашения
- `epic:tasks-kanban` — задачи, канбан, workflow approve/reject
- `epic:points-bank` — очки, рейтинг, банк, история, желания
- `epic:period-results` — итог периода, награда, экран результатов
- `epic:extras` — FCM/push, рандомайзер, повторяющиеся задачи (если останется время)

## Labels

- `type:feature`, `type:bug`, `type:chore`, `type:docs`
- `priority:P0`, `priority:P1`, `priority:P2`
- `estimate:1`, `estimate:2`, `estimate:3`, `estimate:5`, `estimate:8`
- `status:blocked`, `status:ready-for-dev`

## Sprint 0 — Фундамент (организационный)

### Chore / Docs
- Настроить GitHub Project Board: Backlog / Ready / In Progress / Review / QA / Done
- Проверить ISSUE_TEMPLATE: feature.md / bug.md / chore.md
- Проверить .github/labels.md и gh CLI instructions
- OpenAPI skeleton: auth, users, families
- OpenAPI: families/membership endpoints incl. `/families/join/{code}`
- OpenAPI: tasks / points / wishes / period endpoints
- ERD для User / Family / Role / Task / Wish / Bank / Period
- Утвердить бизнес-правила: approve обязателен, reject → назад в work, reward-given — флаг
- Repo setup: branches, .gitignore, README skeleton
- Чек-лист обучения: Google Android Basics in Kotlin

### Definition of Done
- Все документы и шаблоны согласованы
- Стек и архитектура зафиксированы
- Есть базовый API contract, чтобы команды могли работать параллельно

## Sprint 1 — Skeleton: Go + PostgreSQL + Auth + Android

### Infra / backend
- Поднять VPS + PostgreSQL + Docker
- Настро��ть домен + Let's Encrypt + HTTPS on VPS
- Обновить `baseUrl` в клиенте
- Go skeleton: net/http + ServeMux + /health
- Миграции golang-migrate + users table
- Swagger UI для dev документации
- `POST /auth/register`
- `POST /auth/login` + JWT

### Android
- Создать Android project (Compose)
- Настроить Hilt + Navigation Compose
- Ktor Client + OkHttp + auth interceptor
- Splash screen и token storage (`DataStore` + in-memory cache)
- Register + Login screens

### Acceptance criteria
- Backend отвечает на health-check
- Auth работает end-to-end в dev-среде
- Android app сохраняет JWT и начинает работу с API

## Sprint 2 — Семья и роли

### Backend
- Модель Family + Membership + Role
- `POST /families`
- `POST /families/join`
- `GET /families/join/{code}`
- `GET /families/{id}/members`
- `PATCH /members/{id}/role`
- `PATCH /members/{id}/role-name`
- `DELETE /families/{id}/leave`
- Room schema для family/members

### Android
- Экран онбординга: создать / присоединиться
- Экран семьи: список участников
- Экран управления ролями
- Экран выхода из семьи

### Business rules
- `Parent` has business ability to approve/reject tasks and wishes
- `owner` stays as a separate ownership field, not a role

## Sprint 3 — Задачи и канбан

### Backend
- `Task` model + migration
- `POST /tasks`
- `GET /tasks?family_id=`
- `PATCH /tasks/{id}`
- `DELETE /tasks/{id}`
- `PATCH /tasks/{id}/complete` → status `pending_approve`
- `PATCH /tasks/{id}/approve`
- `PATCH /tasks/{id}/reject`

### Android
- Room schema for tasks
- Экран создания задачи
- Канбан-доска: надо / в работе / готово
- Отметка выполнения и approve/reject workflow

### Business rules
- Approve обязателен
- Reject -> task returns to `В работе`
- Очки не начисляются в Sprint 3

## Sprint 4 — Очки, банк, рейтинг, история

### Backend
- Logic for points accrual after approve
- Bank model and migration
- `GET /families/{id}/rating`
- `GET /families/{id}/history`
- `GET /families/{id}/bank`
- QA: unit tests for points logic
- Room schema for points/bank

### Android
- Экран рейтинга семьи
- Экран истории задач
- Экран семейного банка
- Отображение очков в профиле

## Sprint 5 — Желания и итоги периода

### Backend
- Wish model + migration
- `POST /wishes`
- `PATCH /wishes/{id}/approve`
- `PATCH /wishes/{id}/reject`
- Cron logic for closing period
- `GET /families/{id}/period/results`
- `PATCH /periods/{id}/reward-given`
- QA: unit tests for auto period closure
- Room schema for wishes

### Android
- Экран создания желания
- Экран утверждения желаний
- Экран итогов периода
- Кнопка «Награда вручена»
- Настройки периода и распределения очков

### Business rules
- Банк — отдельный счётчик; при вручении награды очки из банка не списываются
- `reward-given` — только флаг, не изменяет счётчик банка

## Sprint 6 (расширенный) — Полировка, документация, защита

### P1
- FCM/push: notify about tasks and period close
- Рандомайзер исполнителя — если останется время
- Повторяющиеся задачи — если останется время
- Багфиксы, UX, polish, fixes
- README, docs, final presentation

### Definition of Done
- MVP целиком закрыт и демо готово
- Документация и презентация проработаны
- Сборка и инструкции проверены

## Рекомендуемый порядок работы по ролям

- Лид: backend + infra + OpenAPI contract
- Разработчик 1: Android UI + Compose + навигация
- Разработчик 2: Android logic + Room + Ktor + API integration

## Velocity

- Консервативная команда: 8–10 SP за спринт
- 1 SP ≈ 3 часа
- Учитывайте буфер на баги и team overlap (вузовские пересечения)

## Как использовать в GitHub

1. Создать milestones: Sprint 0..6
2. Привязать issues к milestone
3. Добавить labels по списку выше
4. Использовать проект board: Backlog -> Ready -> In Progress -> Review -> QA -> Done

## Примечание

В этом окружении GitHub REST API не предоставляет удобных средств для создания milestones через стандартный доступ, поэтому в репозитории хранится готовый список и структура для последующего создания в UI/CLI.
