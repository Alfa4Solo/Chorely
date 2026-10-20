```mermaid
erDiagram

    USERS {
        int user_id PK "Уникальный идентификатор"
        string email UK "Email для входа"
        bool email_verified "Подтверждён ли email"
        string name
        int role_id FK "Ссылка на роль"
        string roleDisplayName
        int family_group_id FK "Ссылка на семью"
        datetime created_at
    }
    ROLES {
        int role_id PK
        string code "parent или child"
    }

    FAMILY_GROUP {
        int family_group_id PK
        string name "Название семьи"
        int owner_user_id FK "Владелец для передачи прав"
        string invite_code UK "8 символов base32, для входа"
        datetime invite_code_updated_at "Дата последней смены кода"
        datetime created_at
    }

    SETTINGS {
        int settings_id PK
        int family_group_id FK "Одна семья - одни настройки"
        bool require_approval "Нужно ли подтверждение родителя"
        string period_type "week или month"
        int period_close_day "День закрытия периода"
        int points_to_bank_percent "Процент в банк"
        int points_carry_percent "Процент переноса"
    }

    PERIODS {
        int period_id PK
        int family_group_id FK
        date start_date
        date end_date
        string status "active или closed"
        int winner_user_id FK "Победитель периода"
        int bank_total_at_close "Банк на момент закрытия"
        datetime closed_at
    }

    TASKS {
        int task_id PK
        int family_group_id FK "Задача принадлежит семье"
        int creator_id FK "Кто создал"
        int assignee_id FK "Кому назначена"
        string task_name
        string description
        string status "todo in_progress pending_approve done"
        int points "Очки за выполнение"
        date due_at "Срок"
        int period_id FK "Период задачи"
        datetime created_at
        datetime updated_at
        datetime deleted_at "Soft delete"
    }

    WISHES {
        int wish_id PK
        int family_group_id FK
        int created_by FK "Ребёнок, создавший желание"
        string title
        string description
        string status "pending approved rejected rewarded"
        int approved_by FK "Родитель, утвердивший"
        datetime created_at
    }

    BANK {
        int bank_id PK
        int family_group_id FK "Одна семья - один банк"
        int balance "Текущий баланс очков"
    }

    POINTS_TRANSACTIONS {
        int transaction_id PK
        int family_group_id FK
        int user_id FK "Получатель очков"
        int task_id FK "За какую задачу"
        int amount "Сколько очков"
        string type "accrual или bank_deposit"
        datetime created_at
    }

    MAGIC_LINKS {
        int link_id PK
        string email "Кому отправлена"
        string token UK "Уникальный токен ссылки"
        datetime expires_at "Живёт 15 минут"
        bool used "Одноразовая"
        datetime used_at
        int attempts "Защита от брутфорса"
        string ip_address "Для rate limit"
        datetime created_at
    }

    ROLES ||--o{ USERS : has
    FAMILY_GROUP ||--o{ USERS : contains
    FAMILY_GROUP ||--|| SETTINGS : has
    FAMILY_GROUP ||--o{ PERIODS : has
    FAMILY_GROUP ||--o{ TASKS : has
    FAMILY_GROUP ||--o{ WISHES : has
    FAMILY_GROUP ||--|| BANK : has
    FAMILY_GROUP ||--o{ POINTS_TRANSACTIONS : has
    USERS ||--o{ TASKS : creates
    USERS ||--o{ WISHES : creates
    USERS ||--o{ POINTS_TRANSACTIONS : receives
    PERIODS ||--o{ TASKS : includes
```
