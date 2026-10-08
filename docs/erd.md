erDiagram

    USERS {
        int user_id PK
        string email UK
        bool email_verified
        string name
        string surname
        string phone
        int role_id FK
        int family_group_id FK
        datetime created_at
    }

    ROLES {
        int role_id PK
        string code
    }

    FAMILY_GROUP {
        int family_group_id PK
        string name
        int owner_user_id FK
        datetime created_at
    }

    SETTINGS {
        int settings_id PK
        int family_group_id FK, UK
        bool require_approval
        string period_type
        int period_close_day
        int points_to_bank_percent
        int points_carry_percent
    }

    PERIODS {
        int period_id PK
        int family_group_id FK
        date start_date
        date end_date
        string status
        int winner_user_id FK
        int bank_total_at_close
        datetime closed_at
    }

    TASKS {
        int task_id PK
        int family_group_id FK
        int creator_id FK
        int assignee_id FK
        string task_name
        string description
        string status
        int points
        date due_at
        int period_id FK
        datetime created_at
        datetime updated_at
        datetime deleted_at
    }

    WISHES {
        int wish_id PK
        int family_group_id FK
        int created_by FK
        string title
        string description
        string status
        int approved_by FK
        datetime created_at
    }

    BANK {
        int bank_id PK
        int family_group_id FK, UK
        int balance
    }

    POINTS_TRANSACTIONS {
        int transaction_id PK
        int family_group_id FK
        int user_id FK
        int task_id FK
        int amount
        string type
        datetime created_at
    }

    MAGIC_LINKS {
        int link_id PK
        string email
        string token UK
        datetime expires_at
        bool used
        datetime used_at
        int attempts
        string ip_address
        datetime created_at
    }

    %% Связи
    ROLES ||--o{ USERS : "has roles"
    FAMILY_GROUP ||--o{ USERS : "contains users"
    FAMILY_GROUP ||--|| SETTINGS : "has 1-to-1 settings"
    FAMILY_GROUP ||--o{ PERIODS : "has periods"
    FAMILY_GROUP ||--o{ TASKS : "has tasks"
    FAMILY_GROUP ||--o{ WISHES : "has wishes"
    FAMILY_GROUP ||--|| BANK : "has 1-to-1 bank"
    FAMILY_GROUP ||--o{ POINTS_TRANSACTIONS : "has transactions"

    USERS ||--o{ TASKS : "creates/assigned tasks"
    USERS ||--o{ WISHES : "creates wishes"
    USERS ||--o{ POINTS_TRANSACTIONS : "receives transactions"
    PERIODS ||--o{ TASKS : "includes tasks"

    USERS ||--|| FAMILY_GROUP : "owner of group"
    USERS }|--o{ TASKS : "assignee of tasks"
    USERS }|--o{ WISHES : "approver of wishes"
