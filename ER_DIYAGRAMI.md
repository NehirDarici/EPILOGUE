# EPILOGUE — Veritabanı Varlık-İlişki (ER) Diyagramı (PostgreSQL 3NF)

![EPILOGUE ER Diyagramı](./EPILOGUE_ER_DIYAGRAMI.png)

---

## Mermaid `erDiagram` Şeması

```mermaid
erDiagram
    ROLES ||--o{ USERS : "1:N (role_id)"
    USERS ||--o{ USER_BOOKS : "1:N (user_id)"
    USERS ||--o{ EPILOGUES : "1:N (user_id)"
    USERS ||--o{ QUOTES : "1:N (user_id)"
    USERS ||--o{ QUOTE_LIKES : "1:N (user_id)"
    USERS ||--o{ RECENT_VIEWS : "1:N (user_id)"
    USERS ||--o{ BOOKS : "1:N (added_by_user_id)"

    CATEGORIES ||--o{ BOOKS : "1:N (category_id)"
    BOOKS ||--o{ BOOK_AUTHORS : "1:N (book_id)"
    AUTHORS ||--o{ BOOK_AUTHORS : "1:N (author_id)"

    BOOKS ||--o{ USER_BOOKS : "1:N (book_id)"
    BOOKS ||--o{ EPILOGUES : "1:N (book_id)"
    BOOKS ||--o{ QUOTES : "1:N (book_id)"
    BOOKS ||--o{ RECENT_VIEWS : "1:N (book_id)"

    QUOTES ||--o{ QUOTE_LIKES : "1:N (quote_id)"

    ROLES {
        serial role_id PK
        varchar role_code UK
        varchar role_name
        boolean can_manage_books
        boolean can_manage_users
        text description
    }

    USERS {
        serial user_id PK
        varchar username UK
        varchar email UK
        varchar password_hash
        int role_id FK
        varchar avatar_type
        boolean is_public
        varchar bio
        timestamp created_at
    }

    CATEGORIES {
        serial category_id PK
        varchar category_name UK
    }

    AUTHORS {
        serial author_id PK
        varchar author_name UK
    }

    BOOKS {
        serial book_id PK
        varchar isbn13 UK
        varchar isbn10
        varchar title
        varchar subtitle
        int category_id FK
        text thumbnail_url
        text description
        int published_year
        int num_pages
        numeric base_rating
        int base_ratings_count
        numeric average_rating
        int ratings_count
        int added_by_user_id FK
        timestamp created_at
    }

    BOOK_AUTHORS {
        int book_id PK, FK
        int author_id PK, FK
        int author_order
    }

    USER_BOOKS {
        serial user_book_id PK
        int user_id FK
        int book_id FK
        varchar reading_status
        boolean is_favorite
        timestamp added_at
        timestamp updated_at
    }

    EPILOGUES {
        serial epilogue_id PK
        int user_id FK
        int book_id FK
        int rating
        text epilogue_text
        timestamp created_at
        timestamp updated_at
    }

    QUOTES {
        serial quote_id PK
        int user_id FK
        int book_id FK
        text quote_text
        int like_count
        timestamp created_at
    }

    QUOTE_LIKES {
        int user_id PK, FK
        int quote_id PK, FK
        timestamp liked_at
    }

    RECENT_VIEWS {
        serial view_id PK
        int user_id FK
        int book_id FK
        timestamp viewed_at
    }

    AUDIT_LOGS {
        serial log_id PK
        varchar table_name
        varchar operation_type
        text record_summary
        timestamp created_at
    }
```
