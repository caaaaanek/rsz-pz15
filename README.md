# rsz-gz14 — MovieStore

Навчальний інтернет-магазин фільмів (самостійна робота до заняття 1.4 — тести та обробка помилок,
лише backend). Продовження проєкту із занять 1.1–1.3: фільми (`Movie`) і рецензії (`Review`)
з повним CRUD, тепер — з валідацією вхідних даних, глобальною обробкою помилок і тестами.

**Стек:** Spring Boot 3.4.13, Java 21, Maven.

## Структура

Пакет `com.ua.moviestore`, багатошарова архітектура з інтерфейсами на межах шарів:

- `domain` — доменні моделі `Movie`, `Review`
- `repository` — `MovieRepository` / `ReviewRepository` + in-memory реалізації
- `service` — `MovieService` / `ReviewService` + реалізації, маппери `MovieMapper` / `ReviewMapper`
- `web` — `MovieController`, `ReviewController`; DTO `...CardDto` / `...DetailDto` (вихідні), `...Request` (вхідні, без `id`, з правилами валідації)
- `web` — `GlobalExceptionHandler` (`@RestControllerAdvice`) і `ErrorResponse` — єдиний формат помилок
- `exception` — `MovieNotFoundException`, `ReviewNotFoundException` (перетворюються на `404` у `GlobalExceptionHandler`)
- `config` — `MovieSeeder` (5 фільмів), `ReviewSeeder` (5 рецензій)

## Запуск

```bash
./mvnw spring-boot:run
```

### Через Docker Compose

```bash
docker compose up -d --build   # зібрати образ і запустити на http://localhost:8080
docker compose logs -f         # логи
docker compose down            # зупинити
```

Образ збирається у два етапи (`Dockerfile`): JDK 21 + Maven Wrapper збирають jar,
у фінальному образі лишається тільки JRE 21 і `app.jar`.

## Ендпоінти

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/movies` | перелік карток фільмів (`200`) |
| GET | `/api/movies?genre=Драма` | перелік, відфільтрований за жанром (`200`) |
| GET | `/api/movies?minRating=8` | фільми з рейтингом від 8 (`200`); поєднується з `genre` |
| GET | `/api/movies/{id}` | один фільм з деталями (`200`); неіснуючий id → `404` |
| POST | `/api/movies` | створити фільм з тіла `MovieRequest` → `201 Created` |
| PUT | `/api/movies/{id}` | оновити фільм → `200`; неіснуючий id → `404` |
| DELETE | `/api/movies/{id}` | видалити фільм → `204 No Content`; неіснуючий id → `404` |
| GET | `/api/reviews` | перелік карток рецензій (`200`) |
| GET | `/api/reviews?movieId=1` | рецензії до одного фільму (`200`) |
| GET | `/api/reviews/{id}` | одна рецензія з деталями (`200`); неіснуючий id → `404` |
| POST | `/api/reviews` | створити рецензію з `ReviewRequest` → `201`; неіснуючий фільм → `404` |
| PUT | `/api/reviews/{id}` | оновити рецензію → `200`; неіснуюча рецензія чи фільм → `404` |
| DELETE | `/api/reviews/{id}` | видалити рецензію → `204`; неіснуючий id → `404` |

Приклади `curl` — у [requests.md](requests.md).

## Помилки

Усі помилки повертаються в одному форматі `ErrorResponse`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Помилка валідації вхідних даних",
  "details": ["title: назва обов'язкова", "price: ціна має бути додатною"]
}
```

| Ситуація | Код |
|---|---|
| фільм / рецензія з таким id не існує (GET, PUT, DELETE) | `404` |
| рецензія посилається на неіснуючий фільм (POST, PUT) | `404` |
| тіло не пройшло валідацію `@Valid` — у `details` перелік полів | `400` |
| тіло не є коректним JSON | `400` |
| параметр не того типу (`/api/movies/abc`, `?minRating=abc`) | `400` |

Правила валідації:
- `MovieRequest` — `title`, `director`, `genre` обов'язкові; `price` обов'язкова й додатна;
  `year`, `durationMinutes` додатні; `rating` від 0 до 10.
- `ReviewRequest` — `movieId`, `author`, `title`, `text` обов'язкові; `rating` обов'язкова, від 1 до 10.

## Тести

> Тести запускати під **Java 21** — Mockito не працює під новішими JDK (напр. 25).

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./mvnw test
```

60 тестів трьох рівнів піраміди. Порядок класів і методів випадковий
(`src/test/resources/junit-platform.properties`) — тести не залежать один від одного.

**Модульні (Mockito, без Spring)** — репозиторії замокано, маппер справжній:
- `MovieServiceImplTest` — перелік без фільтрів, фільтр за жанром (через репозиторій),
  за мінімальним рейтингом (фільми без рейтингу відкидаються, межа включно), обидва фільтри разом;
  `findById` / `update` / `delete` для неіснуючого id кидають `MovieNotFoundException`
  (і `update` нічого не зберігає); `create` повертає id від репозиторію; `update` бере id зі шляху.
- `ReviewServiceImplTest` — фільтр за фільмом; `create` ставить `createdAt`;
  `update` зберігає id і початковий `createdAt`; `create` / `update` до неіснуючого фільму →
  `MovieNotFoundException` без збереження; неіснуюча рецензія → `ReviewNotFoundException`.
- `MapperTest` — `toDomain` не встановлює `id` (і `createdAt`), `toCard` містить лише поля картки.

**Зрізи веб-шару (`@WebMvcTest` + `MockMvc`, сервіс — `@MockitoBean`)**:
- `MovieControllerTest`, `ReviewControllerTest` — усі 5 ендпоінтів зі статусами `200/201/204`
  і полями через `jsonPath`; фільтри передаються в сервіс; `404` зі структурованим тілом;
  `400` для невалідного тіла (перелік у `details`, сервіс не викликається), некоректного JSON
  і параметра не того типу.

**Наскрізний (`@SpringBootTest`, нічого не мокаємо)** — `MovieStoreApiIntegrationTest`:
- автономний: `@BeforeEach` очищає обидва сховища (`deleteAll()`), кожен тест сам створює свої дані через API;
- повний цикл фільму створити → прочитати → оновити → видалити → `404`;
- фільтри `genre` + `minRating`; рецензії за `movieId`;
- рецензія: `createdAt` не змінюється після `PUT`; до неіснуючого фільму → `404` і нічого не створено;
- невалідні фільм / рецензія → `400` через реальну валідацію.
