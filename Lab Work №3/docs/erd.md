# Данные недельного черновика

В [схеме PostgreSQL](../src/main/resources/schema.sql) у каждого специалиста есть набор рабочих окон. Постоянные клиенты связаны со специалистами через `regular_client`. Одному клиенту можно подобрать время у разных специалистов, поэтому при расчёте учитываются подтверждённые посещения у каждого из них.

```mermaid
erDiagram
    specialist |o--o| user_account : "входит под учётной записью"
    specialist ||--o{ regular_client : "обслуживает"
    client ||--o{ regular_client : "занимается регулярно"
    specialist ||--o{ slot : "задаёт"
    slot ||--o| confirmed_visit : "занят посещением"
    client ||--o{ confirmed_visit : "подтвердил"
    client ||--o{ unavailability : "указал"
    client ||--o{ preference : "выбрал"
    slot ||--o{ preference : "предпочитают"
    specialist ||--o{ draft : "запрашивает"
    draft ||--o{ draft_entry : "содержит"
    slot ||--o{ draft_entry : "входит в черновики"
    client |o--o{ draft_entry : "предварительно назначен"

    user_account {
        bigint id PK "NN"
        varchar username UK "NN"
        varchar password_hash "NN"
        varchar role "NN"
        bigint specialist_id FK, UK "NULL для других ролей"
    }
    specialist {
        bigint id PK "NN"
        text name "NN"
    }
    client {
        bigint id PK "NN"
        text name "NN"
    }
    regular_client {
        bigint specialist_id PK, FK "NN"
        bigint client_id PK, FK "NN"
    }
    slot {
        bigint id PK "NN"
        bigint specialist_id FK "NN"
        timestamp starts_at "NN"
        timestamp ends_at "NN"
        boolean preferred "NN"
    }
    confirmed_visit {
        bigint slot_id PK, FK "NN"
        bigint client_id FK "NN"
    }
    unavailability {
        bigint client_id PK, FK "NN"
        timestamp starts_at PK "NN"
        timestamp ends_at PK "NN"
    }
    preference {
        bigint client_id PK, FK "NN"
        bigint slot_id PK, FK "NN"
    }
    draft {
        bigint id PK "NN"
        bigint specialist_id FK "NN"
        date week_start "NN"
        text mode "NN"
    }
    draft_entry {
        bigint draft_id PK, FK, UK "NN"
        bigint slot_id PK, FK "NN"
        bigint client_id FK, UK "NULL"
    }
```

**Обозначения.** NN — обязательное поле, NULL — допустимо отсутствие значения. PK обозначает первичный ключ, FK — внешний, UK — дополнительный уникальный ключ. Несколько полей PK образуют составной первичный ключ. В `draft_entry` метки UK обозначают уникальную пару. В `user_account` каждое поле UK уникально отдельно. Связи «многие ко многим» раскрыты через промежуточные таблицы.

**Доступ к расписанию.** У роли `SPECIALIST` обязательно есть ссылка на специалиста. Уникальность `specialist_id` исключает вторую учётную запись для того же специалиста. Для остальных ролей это поле пустое. В базе хранится хеш пароля BCrypt.

**Рабочее время.** Все даты и часы заданы в одном местном времени. Интервалы включают начало и исключают конец. Ограничение PostgreSQL `EXCLUDE` с расширением `btree_gist` запрещает пересечение окон одного специалиста. Соседние занятия могут идти подряд. Флаг `slot.preferred` выражает пожелание специалиста, а пара в `preference` — пожелание клиента.

**Результат расчёта.** Каждое формирование создаёт отдельный черновик. Первичный ключ `(draft_id, slot_id)` исключает повтор окна в нём. В режиме `ASSIGN` уникальная пара `(draft_id, client_id)` ограничивает число новых назначений клиента одним в пределах черновика. В режиме `FREE` клиент отсутствует, поэтому PostgreSQL допускает несколько строк с NULL для разных окон. Режим определяет планировщик по запросу специалиста. Пустой черновик допустим на уровне схемы. Сохранение черновика не резервирует окна и не создаёт подтверждённых посещений.
