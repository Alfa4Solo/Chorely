```mermaid
erDiagram

    USERS {
        bigint user_id PK "Уникальный идентификатор"
        string email UK "Email для входа"
        bool email_verified "Подтверждён ли email"
        string name
        bigint role_id FK "Ссылка на роль"
        string role_display_name "Отображаемое имя роли"
        bigint family_group_id FK "Ссылка на семью"
        timestamptz created_at
    }
    ROLES {
        bigint role_id PK
        string code "parent или child"
    }

    FAMILY_GROUPS {
        bigint family_group_id PK
        string name "Название семьи"
        bigint owner_user_id FK "Владелец для передачи прав"
        string invite_code UK "Ровно 8 символов, для входа"
        timestamptz invite_code_updated_at "Дата последней смены кода"
        timestamptz created_at
    }

    SETTINGS {
        bigint settings_id PK
        bigint family_group_id FK "Одна семья - одни настройки"
        bool require_approval "Нужно ли подтверждение родителя"
        string period_type "week или month"
        int period_close_day "День закрытия периода"
        int points_to_bank_percent "Процент в банк"
        int points_carry_percent "Процент переноса"
    }

    PERIODS {
        bigint period_id PK
        bigint family_group_id FK
        date start_date
        date end_date
        string status "active или closed"
        bigint winner_user_id FK "Победитель периода"
        int bank_total_at_close "Банк на момент закрытия"
        timestamptz closed_at
    }

    TASKS {
        bigint task_id PK
        bigint family_group_id FK "Задача принадлежит семье"
        bigint creator_id FK "Кто создал"
        bigint assignee_id FK "Кому назначена"
        string task_name
        string description
        string status "todo in_progress pending_approve done"
        int points "Очки за выполнение"
        date due_at "Срок"
        bigint period_id FK "Период задачи"
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at "Soft delete"
    }

    WISHES {
        bigint wish_id PK
        bigint family_group_id FK
        bigint created_by FK "Ребёнок, создавший желание"
        string title
        string description
        string status "pending approved rejected rewarded"
        bigint approved_by FK "Родитель, утвердивший"
        timestamptz created_at
    }

    BANKS {
        bigint bank_id PK
        bigint family_group_id FK "Одна семья - один банк"
        int balance "Текущий баланс очков"
    }

    POINTS_TRANSACTIONS {
        bigint transaction_id PK
        bigint family_group_id FK
        bigint user_id FK "Получатель очков"
        bigint task_id FK "За какую задачу"
        int amount "Сколько очков"
        string type "accrual или bank_deposit"
        timestamptz created_at
    }

    MAGIC_LINKS {
        bigint link_id PK
        string email "Кому отправлена"
        string token UK "SHA-256-хеш одноразового токена"
        timestamptz expires_at "Живёт 20 минут"
        bool used "Одноразовая"
        timestamptz used_at
        int attempts "Защита от брутфорса"
        string ip_address "Для rate limit"
        timestamptz created_at
    }

    AUTH_SESSIONS {
        bigint session_id PK
        bigint user_id FK
        timestamptz created_at
        timestamptz expires_at "Абсолютный срок сессии — 30 дней"
        timestamptz revoked_at "Отзыв сессии при logout или reuse"
    }

    REFRESH_TOKENS {
        bigint token_id PK
        bigint session_id FK
        string token_hash UK "SHA-256-хеш rotating refresh token"
        timestamptz created_at
        timestamptz expires_at
        timestamptz used_at "Одноразовый токен после ротации"
        timestamptz revoked_at
    }

    ROLES ||--o{ USERS : has
    USERS ||--o{ FAMILY_GROUPS : owns
    FAMILY_GROUPS ||--o{ USERS : contains
    FAMILY_GROUPS ||--|| SETTINGS : has
    FAMILY_GROUPS ||--o{ PERIODS : has
    FAMILY_GROUPS ||--o{ TASKS : has
    FAMILY_GROUPS ||--o{ WISHES : has
    FAMILY_GROUPS ||--|| BANKS : has
    FAMILY_GROUPS ||--o{ POINTS_TRANSACTIONS : has
    USERS ||--o{ TASKS : creates
    USERS ||--o{ TASKS : receives
    USERS ||--o{ WISHES : creates
    USERS ||--o{ WISHES : approves
    USERS ||--o{ POINTS_TRANSACTIONS : receives
    USERS ||--o{ PERIODS : wins
    PERIODS ||--o{ TASKS : includes
    TASKS ||--o{ POINTS_TRANSACTIONS : generates
    USERS ||--o{ AUTH_SESSIONS : starts
    AUTH_SESSIONS ||--o{ REFRESH_TOKENS : rotates
```
