# UC-07. Формирование недельного черновика

Участники соответствуют компонентам API из ЛР2. Внутри «Планирования недели» отдельно показаны прикладная служба и предметная логика. Пунктиром обозначены ответы. Запрос проходит через фильтр Spring Security до вызова контроллера.

```mermaid
sequenceDiagram
    actor S as Специалист
    participant H as HTTP-клиент
    participant A as Контроль доступа
    participant C as REST-контроллеры
    participant W as Планирование недели (DraftService)
    participant P as Планирование недели (Planner)
    participant R as Репозитории
    participant D as PostgreSQL
    S->>H: Сформировать черновик(week, mode)
    H->>A: POST /api/specialists/{id}/drafts?week=…&mode=… (Basic, X-Draft-Request=1)
    opt Переданы данные HTTP Basic
        A->>R: loadUserByUsername(username)
        R->>D: SELECT user_account WHERE username = ?
        D-->>R: Учётная запись или пустой результат
        R-->>A: AccountPrincipal или UsernameNotFoundException
        Note over A: Проверка пароля по хешу BCrypt
    end
    alt Нет действительных учётных данных
        A-->>H: 401 Unauthorized
    else У пользователя нет роли SPECIALIST
        A-->>H: 403 Forbidden
    else Специалист аутентифицирован
        A->>C: create(user, id, week, mode)
        C->>A: checkOwner(user, id)
        alt Запрошен чужой календарь
            A-->>C: ResponseStatusException(403)
            C-->>A: Обработчик ошибок MVC формирует 403 Forbidden
        else Свой календарь
            A-->>C: Доступ разрешён
            alt week не понедельник
                C-->>A: 400 Bad Request
            else Начало недели корректно
                C->>W: generate(id, week, mode)
                Note over W,D: Одна транзакция REPEATABLE READ
                W->>R: load(id, week)
                R->>D: SELECT slot(id специалиста, from, until)
                D-->>R: Рабочие окна
                R->>D: SELECT regular_client(id специалиста)
                D-->>R: Постоянные клиенты
                R->>D: SELECT confirmed_visit и unavailability(from, until, id)
                D-->>R: Занятость и недоступность
                R->>D: SELECT preference(id специалиста, from, until)
                D-->>R: Предпочтения
                R-->>W: Input(slots, clients, busy, preferences)
                W->>P: plan(input, mode)
                alt mode = ASSIGN
                    P->>P: assign(input, доступные окна)
                    P-->>P: Назначения
                else mode = FREE
                    Note right of P: Каждое свободное окно получает clientId = null
                end
                P-->>W: entries
                W->>R: save(id, week, mode, entries)
                R->>D: INSERT draft(id специалиста, week, mode)
                D-->>R: draftId
                opt Есть строки
                    R->>D: batch INSERT draft_entry(draftId, slotId, clientId)
                    D-->>R: Число добавленных строк
                end
                R-->>W: draftId
                W-->>C: Draft(draftId, week, mode, entries) после фиксации
                C-->>A: 201 Created, Draft
            end
        end
        A-->>H: HTTP-ответ с выбранным статусом
    end
    H-->>S: Черновик или сообщение об ошибке
```

До вызова контроллера JdbcAccountRepository загружает учётную запись. После проверки владельца JdbcDraftStore читает расписание и сохраняет черновик. Имена SQL-операций сокращены. Параметры `from` и `until` ограничивают неделю от полуночи понедельника до начала следующего понедельника. Вызов контроллера показан через цепочку фильтров без внутренних объектов Spring MVC. При ошибке сохранения транзакция откатывается.
