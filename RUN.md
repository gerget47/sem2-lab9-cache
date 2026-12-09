# Лабораторная работа 9

Выполнил Игорь Гергет

## Запуск

В свежем клоне создайте `.env` из `.env.example`.

Для запуска через Compose укажите `REDIS_HOST=redis` и `REDIS_PORT=6379`

```powershell
docker compose up --build -d
curl.exe http://localhost:8080/api/v1/restaurants
curl.exe http://localhost:8080/api/v1/restaurants
docker compose exec redis redis-cli --scan
docker compose exec redis redis-cli TTL "restaurants::SimpleKey []"
```

Для двух одинаковых GET в логах будет одна загрузка из PostgreSQL.

TTL списка и карточек ресторанов это 10 минут, а в меню  5 минут

Swagger доступен по `http://localhost:8080/swagger-ui.html`

## Тесты

```powershell
.\mvnw.cmd test
```

Testcontainers поднимает PostgreSQL и Redis. Для запуска нужен Docker
