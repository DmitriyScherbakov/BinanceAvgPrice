# Binance Avg Price

Сервис по расписанию запрашивает среднюю цену торговой пары на [Binance](https://developers.binance.com/docs/binance-spot-api-docs/rest-api/market-data-endpoints#current-average-price) (`/api/v3/avgPrice`), сохраняет снимки в PostgreSQL и отдаёт данные через REST API.

Стек: Java 17, Spring Boot 3.5, PostgreSQL, Flyway, Maven.

## Быстрый старт (Docker)

Требования: Docker Desktop (или Docker Engine + Compose v2).

```bash
docker compose up --build
```

Первый запуск может занять несколько минут (сборка образа приложения). API доступен на порту **8080**. Подождите **30–60 секунд** после старта: пока сработает Flyway, опрос Binance и появится первая запись в БД.

Проверка:

```bash
curl.exe -s http://localhost:8080/api/v1/prices/latest
```

Остановка: `Ctrl+C`, затем при необходимости `docker compose down`. Данные PostgreSQL сохраняются в volume `postgres_data`. Полное удаление данных: `docker compose down -v`.

### Порт 5432 занят

Если на хосте уже крутится PostgreSQL, измените в `docker-compose.yml` у сервиса `postgres` строку портов, например на `"5433:5432"`, или уберите `ports` целиком — приложению внутри compose хост-порт не нужен.

## Переменные окружения

| Переменная | По умолчанию | Описание |
|------------|--------------|----------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/prices` | JDBC URL PostgreSQL |
| `DB_USERNAME` | `prices` | Пользователь БД |
| `DB_PASSWORD` | `prices` | Пароль БД |
| `BINANCE_POLL_INTERVAL` | `PT30S` | Интервал опроса Binance, [ISO-8601 duration](https://en.wikipedia.org/wiki/ISO_8601#Durations) (`PT1M`, `PT2H`, …) |
| `BINANCE_SYMBOL` | `BNBUSDT` | Торговая пара; та же символ используется во всех ответах API |
| `BINANCE_API_BASE_URL` | `https://api.binance.com` | Базовый URL REST Binance |

В `docker-compose.yml` для приложения уже заданы значения под контейнерную сеть (`DB_URL=jdbc:postgresql://postgres:5432/prices`).

## Локальный запуск без Docker

1. PostgreSQL с БД `prices`, пользователь/пароль `prices` (или свои — через переменные выше).
2. JDK 17+ и Maven 3.9+.
3. Сборка и запуск:

```bash
mvn -B spring-boot:run
```

## REST API

Базовый путь: `http://localhost:8080/api/v1/prices`.

Параметры **`from`** и **`to`** — дата-время в **UTC**, формат ISO-8601 с суффиксом **`Z`**, например `2026-12-14T00:00:00Z`. Без `Z` или только дата `2026-12-14` сервер вернёт **400** с подсказкой.

В **PowerShell** для HTTP используйте `curl.exe` и берите URL в кавычки (символ `&` иначе обрывает команду).

### Последняя запись

```http
GET /api/v1/prices/latest
```

```bash
curl.exe -s "http://localhost:8080/api/v1/prices/latest"
```

Пример ответа:

```json
{
  "symbol": "BNBUSDT",
  "price": "446.9871917600",
  "fetchedAt": "2026-12-14T12:57:31.355219Z"
}
```

### Средняя цена за период

```http
GET /api/v1/prices/average?from=...&to=...
```

```bash
curl.exe -s "http://localhost:8080/api/v1/prices/average?from=2026-12-14T00:00:00Z&to=2026-12-14T23:59:59Z"
```

```json
{ "averagePrice": 446.9878591675 }
```

### Список записей с пагинацией

```http
GET /api/v1/prices?from=...&to=...&page=0&size=20
```

Сортировка по умолчанию: `fetchedAt` по возрастанию.

```bash
curl.exe -s "http://localhost:8080/api/v1/prices?from=2026-12-14T00:00:00Z&to=2026-12-14T23:59:59Z&page=0&size=5"
```

### Тренд за период

Линейная регрессия по ценам в интервале; порог около **0,1%** для класса `FLAT`.

```http
GET /api/v1/prices/trend?from=...&to=...
```

```bash
curl.exe -s "http://localhost:8080/api/v1/prices/trend?from=2026-12-14T00:00:00Z&to=2026-12-14T23:59:59Z"
```

```json
{
  "symbol": "BNBUSDT",
  "start_date": "2026-12-14",
  "end_date": "2026-12-14",
  "trend": "FLAT"
}
```

Значения `trend`: `UPWARD`, `DOWNWARD`, `FLAT`.

### Ошибки

| Код | Когда |
|-----|--------|
| 400 | Неверный формат `from` / `to` |
| 404 | Нет данных за период или ещё нет ни одной записи (`latest`) |

Тело ошибки: `{ "message": "…" }`.

## Тесты

```bash
mvn -B test
```

Интеграционные тесты с Testcontainers требуют запущенный Docker. Unit-тесты бизнес-логики и клиента Binance (WireMock) работают без внешней сети.

## Структура проекта

- `domain` — сущности и расчёт тренда  
- `client` — HTTP к Binance  
- `repository` / `service` — БД и сценарии  
- `scheduler` — периодический опрос  
- `web` — REST и обработка ошибок  
- `resources/db/migration` — Flyway  

## Публикация на GitHub

Репозиторий инициализирован локально. `target/`, `.idea/`, `.vscode/`, `.cursor/` в `.gitignore`.

1. На [GitHub](https://github.com/new) создайте **пустой** репозиторий (без README и `.gitignore`), например `BinanceAvgPrice`.
2. Привяжите remote и отправьте ветку `main`:

```powershell
cd D:\GitHub\BinanceAvgPrice
git remote add origin https://github.com/<ВАШ_ЛОГИН>/BinanceAvgPrice.git
git push -u origin main
```

Если remote уже был добавлен с другим URL: `git remote set-url origin …`.

SSH вместо HTTPS:

```powershell
git remote add origin git@github.com:<ВАШ_ЛОГИН>/BinanceAvgPrice.git
```

Проверка после push: на GitHub видны `pom.xml`, `src/`, `Dockerfile`, `docker-compose.yml`, этот `README.md`.