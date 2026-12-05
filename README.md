# Task Manager API

Spring Boot, PostgreSQL va JWT autentifikatsiya asosidagi REST API. Foydalanuvchilar o'z vazifalarini (task) yaratadi, filtrlaydi va boshqaradi; ADMIN esa barcha foydalanuvchi va tasklarni boshqaradi.

## Ko'rinishi

Ilovani ishga tushirib, brauzerda http://localhost:8080 ni oching.

| Tasklar | Admin panel |
|---|---|
| ![Tasklar](screenshots/2-tasks.png) | ![Admin](screenshots/4-admin-users.png) |

## Texnologiyalar

- Java 21, Spring Boot 3.4
- Spring Web, Spring Data JPA (Hibernate), PostgreSQL
- Spring Security + JWT (jjwt), BCrypt
- Bean Validation, Lombok
- Swagger UI (springdoc-openapi)
- JUnit 5, Mockito
- Frontend: HTML, CSS, vanilla JavaScript (fetch API), Spring Boot `static` papkasidan beriladi

## Arxitektura

```
controller  -> HTTP so'rovlarni qabul qiladi, DTO qaytaradi
service     -> biznes logika, @Transactional
repository  -> Spring Data JPA interfeyslari
entity      -> JPA entity'lar (User, Task)
dto         -> request/response record'lari
security    -> JwtService, JwtAuthenticationFilter, UserDetailsService
config      -> SecurityConfig, OpenApiConfig, DataInitializer
exception   -> custom exception'lar va GlobalExceptionHandler
```

Ma'lumotlar modeli: `User (1) ---- (*) Task`

## Ishga tushirish

1. PostgreSQL'da baza yarating:
   ```sql
   CREATE DATABASE task_manager;
   ```
2. Kerak bo'lsa environment variable'larni bering (default qiymatlar `application.yml` da):
   `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`
3. Ishga tushiring:
   ```bash
   ./mvnw spring-boot:run   # yoki: mvn spring-boot:run
   ```
4. Frontend: http://localhost:8080  
   Swagger UI: http://localhost:8080/swagger-ui/index.html

Ilova birinchi marta ishga tushganda ADMIN user yaratiladi (default: `admin@taskmanager.uz` / `admin123`).

## Endpointlar

| Metod | URL | Ruxsat | Tavsif |
|---|---|---|---|
| POST | `/api/auth/register` | hamma | Ro'yxatdan o'tish (USER) |
| POST | `/api/auth/login` | hamma | Kirish, JWT qaytaradi |
| POST | `/api/tasks` | USER | Task yaratish |
| GET | `/api/tasks?status=&priority=&page=&size=&sort=` | USER | O'z tasklari (filter + pagination) |
| GET | `/api/tasks/{id}` | USER | Bitta task |
| PUT | `/api/tasks/{id}` | USER | To'liq yangilash |
| PATCH | `/api/tasks/{id}/status?status=DONE` | USER | Statusni o'zgartirish |
| DELETE | `/api/tasks/{id}` | USER | O'chirish |
| GET | `/api/admin/users` | ADMIN | Barcha userlar |
| GET | `/api/admin/tasks` | ADMIN | Barcha tasklar |
| PATCH | `/api/admin/users/{id}/role?role=ADMIN` | ADMIN | Rolni o'zgartirish |
| DELETE | `/api/admin/users/{id}` | ADMIN | Userni o'chirish |

Himoyalangan endpointlarga `Authorization: Bearer <token>` header bilan murojaat qilinadi.

## Misol

```bash
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"fullName":"Ali Valiyev","email":"ali@mail.uz","password":"secret123"}'

curl -X POST localhost:8080/api/tasks -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"title":"Interview tayyorlanish","priority":"HIGH","dueDate":"2026-12-31"}'
```

## Xatolar formati

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Task topilmadi: id=5",
  "fieldErrors": null,
  "timestamp": "2026-12-01T10:00:00"
}
```

| Kod | Qachon |
|---|---|
| 400 | Validatsiya xatosi, noto'g'ri format |
| 401 | Token yo'q/yaroqsiz, noto'g'ri parol |
| 403 | Rol yetarli emas (USER -> admin endpoint) |
| 404 | Resurs topilmadi (yoki boshqa userga tegishli) |
| 409 | Email band |

## Testlar

```bash
mvn test
```
# task-manager-api
