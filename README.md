# AutoMate

Мобільний застосунок для автомобілістів: водій вводить OBD-II код помилки, який показав
сканер, а застосунок повертає зрозуміле пояснення несправності, можливі причини,
рівень серйозності та рекомендації щодо подальших дій.

Сценарій MVP: **як водій я вводжу OBD-II код помилки, щоб зрозуміти, що саме сталося з
автомобілем і чи можна продовжувати поїздку.**

## Склад проєкту

| Частина | Технології | Розташування |
|---|---|---|
| Мобільний застосунок | Kotlin, Jetpack Compose, Retrofit, Room, Navigation | `app/` |
| Backend API | Python, FastAPI, Pydantic | `backend/app/` |
| Інтелектуальний компонент | довідник кодів + евристичний розбір структури коду | `backend/app/infrastructure/providers/` |
| Knowledge Base проєкту | документація для контрольованої розробки з coding-агентом | `docs/` |

Потік даних:
`Compose UI → ViewModel → Retrofit → POST /analyze → FastAPI → analyze_error() → JSON → ViewModel → UI`,
а після успішної відповіді: `ViewModel → HistoryRepository → Room → Flow → екран історії`.

Екрани: діагностика, історія діагностик, деталі запису.

## Архітектура після лабораторної роботи 5

Виконано **обидва варіанти** рефакторингу:

| Варіант | Що зроблено |
|---|---|
| **А, Mobile** | `feature/diagnostics/` поділено на `presentation` / `domain` / `data`; введено `DiagnosticsRepository` і `DiagnosticHistoryWriter` з двома реалізаціями кожен; сценарій виніс у `AnalyzeObdCodeUseCase`; технічні виключення перетворюються на 8 категорій `DiagnosticError`; залежності передаються через `AppContainer`. Контрольне розширення: повтор останнього невдалого запиту. |
| **Б, FastAPI** | backend поділено на `api` / `schemas` / `domain` / `services` / `infrastructure` / `core`; введено `Protocol DiagnosticsProvider` з реалізаціями `LocalKnowledgeBaseProvider` і `MockDiagnosticsProvider`; доменні помилки централізовано мапляться на HTTP-статуси; конфігурація лише через environment variables. Контрольне розширення: наскрізний `request_id`. |

Схеми «до» і «після», таблиця відповідальності та потоки виклику наведені
у `docs/architecture.md`.

### Запуск без backend

Щоб показати мобільний сценарій без запущеного сервера, достатньо змінити одну
константу в composition root:

```kotlin
// app/src/main/java/com/example/automate/di/AppContainer.kt
const val USE_FAKE_DIAGNOSTICS = true
```

Екрани, ViewModel і use case при цьому не змінюються.

### Запуск backend на mock-провайдері

```bash
AUTOMATE_PROVIDER=mock uvicorn main:app --reload --host 0.0.0.0 --port 8000
curl http://localhost:8000/health    # "provider": "mock"
```

## Knowledge Base

Документація проєкту живе в `docs/` і описує **фактичний стан коду**, а не задум.
Перед будь-якою зміною coding-агент читає `docs/ai-instructions.md`.

| Файл | Про що |
|---|---|
| `docs/project-overview.md` | проблема, користувач, основний сценарій, межі MVP |
| `docs/requirements.md` | реалізовані вимоги, критерії готовності, незавершені функції |
| `docs/architecture.md` | фактична структура коду і потік даних |
| `docs/api-contract.md` | endpoints, моделі, помилки, узгодженість з клієнтом |
| `docs/ai-component.md` | призначення, формат даних, обмеження, fallback |
| `docs/testing.md` | команди запуску тестів і обов'язкові сценарії |
| `docs/known-limitations.md` | обмеження, технічний борг, ризики |
| `docs/decisions.md` | прийняті технічні рішення (ADR) і причини |
| `docs/ai-instructions.md` | правила роботи coding-агента з репозиторієм |
| `docs/vibe-coding/` | два плани однакової задачі, порівняння, збережені prompts |
| `docs/concept-roadmap.md` | сім можливостей концепції лаб. 1 і в якій лабораторній кожна реалізується |

## Вимоги до середовища

- Android Studio з Android SDK (compileSdk 37, minSdk 26)
- Python 3.11 або новіший
- Емулятор Android або фізичний пристрій з Android 8.0+

## Запуск backend

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate          # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cp .env.example .env               # за потреби змінити значення
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```

Перевірка доступності:

```bash
curl http://localhost:8000/health
# {"status":"ok","message":"AutoMate backend is running","provider":"local"}
```

Документація API згенерована автоматично: <http://localhost:8000/docs>

## Запуск мобільного застосунку

1. Відкрити корінь проєкту в Android Studio, дочекатися Gradle Sync.
2. Переконатися, що backend запущено на тій самій машині.
3. Перевірити адресу backend у `app/src/main/java/com/example/automate/network/ApiService.kt`:
   - емулятор: `http://10.0.2.2:8000/` (10.0.2.2 це localhost хост-машини з емулятора);
   - фізичний пристрій: `http://<IP-ноутбука>:8000/`, обидва пристрої в одній Wi-Fi мережі.
4. Запустити конфігурацію `app` на емуляторі або пристрої.

Для роботи по HTTP без TLS у `AndroidManifest.xml` встановлено
`android:usesCleartextTraffic="true"`, і це допустимо лише для локальної розробки.

## Тести

```bash
# backend - 42 тести, без мережі й без ключів
cd backend && pip install -r requirements-dev.txt && pytest tests -q

# мобільний застосунок - JVM-тестів: 77, без емулятора
./gradlew testDebugUnitTest

# тести бази - instrumented: 7, потрібен емулятор або пристрій
./gradlew connectedDebugAndroidTest
```

Усього тестів: 126. Усі, крім instrumented, виконуються без мережі, запущеного
backend і API-ключів: зовнішні залежності підміняються
`FakeDiagnosticsRepository`, fake DAO гаража і `MockDiagnosticsProvider`.

Перелік тестів і обов'язкові сценарії перевірки вручну наведені у `docs/testing.md`.

## API

### `GET /health`

```json
{ "status": "ok", "message": "AutoMate backend is running", "provider": "local" }
```

### `POST /analyze`

Запит:

```json
{ "code": "P0301", "brand": "Skoda", "model": "Octavia", "year": 2014 }
```

Необов'язковий заголовок `X-Request-ID` повертається у відповіді, що зручно для
звірки з логами.

Обов'язкове поле лише `code`. Поля `brand`, `model`, `year` опційні і в MVP
не впливають на результат.

Успішна відповідь (200):

```json
{
  "code": "P0301",
  "problem": "Виявлено пропуски запалювання в першому циліндрі",
  "possible_causes": [
    "Несправність свічки запалювання або котушки",
    "Проблема із високовольтними проводами",
    "Недостатня подача пального у циліндр"
  ],
  "severity": "medium",
  "recommendations": [
    "Перевірити свічку та котушку запалювання першого циліндра",
    "За нестабільної роботи двигуна звернутися до автосервісу"
  ],
  "needs_service": true,
  "request_id": "a1b2c3d4e5f6"
}
```

Помилки:

| Код | Умова |
|---|---|
| 422 | код не відповідає формату `[PCBU]NNNN` |
| 404 | код коректний, але не піддається інтерпретації |
| 503 | джерело розборів недоступне |
| 504 | джерело розборів не відповіло вчасно |

Тіло помилки: `{"detail": "<текст для користувача>", "request_id": "…"}`.
Повний перелік і відповідність категоріям помилок клієнта наведені
у `docs/api-contract.md`.

Приклади перевірки вручну:

```bash
# happy path
curl -X POST http://localhost:8000/analyze \
  -H "Content-Type: application/json" \
  -d '{"code":"P0301"}'

# порожній код -> 422
curl -X POST http://localhost:8000/analyze \
  -H "Content-Type: application/json" \
  -d '{"code":""}'

# невідомий код -> евристичний розбір
curl -X POST http://localhost:8000/analyze \
  -H "Content-Type: application/json" \
  -d '{"code":"P0133"}'
```

## Інтелектуальний компонент

`analyze_error()` працює у два кроки:

1. **Довідник.** Код шукається серед відомих несправностей (`KNOWN_ERRORS`), де для кожної
   заздалегідь описані причини, серйозність і рекомендації.
2. **Евристика.** Якщо коду в довіднику немає, розбирається структура самого коду: перша
   літера визначає підсистему (`P` це двигун і трансмісія, `B` кузов, `C` шасі,
   `U` мережа блоків), а третій символ для кодів `P` задає групу несправності. Відповідь
   отримує `severity: "unknown"` і рекомендацію пройти приладову діагностику.

Такий підхід дає осмислений результат навіть для кодів, яких немає у довіднику, і при
цьому ніколи не вигадує конкретну причину несправності.

## Історія діагностик

Кожна успішна відповідь backend зберігається у локальній базі Room
(`automate.db`, таблиця `diagnostic_records`) і доступна після повного закриття
та повторного запуску застосунку.

- **Екран історії**: список записів у зворотному хронологічному порядку; для
  порожньої історії показується окреме повідомлення.
- **Екран деталей**: вхідні дані і повний результат саме цього запису, з явною
  позначкою «Збережений результат від …».
- **Видалення**: окремий запис або вся історія, обидва з діалогом підтвердження.

Що зберігається у записі: `id`, час отримання, код, короткий опис запиту,
короткий опис результату, повний текст результату (до 4000 символів),
серйозність, прапорець потреби у сервісі, статус.

Невдалі спроби в історію не потрапляють: `historyRepository.save(...)`
викликається тільки у гілці успішної відповіді (`docs/decisions.md`, ADR-07).
Повторний запит того самого коду створює **новий** запис, а не перезаписує
попередній (ADR-10).

Видалити дані можна кнопками в застосунку або через «Стерти дані» для
застосунку в налаштуваннях Android. Перелік того, що свідомо **не**
зберігається на пристрої, наведений у `docs/known-limitations.md`.

## Гараж і журнал обслуговування

У лаб. 3 був блок «Мій автомобіль» з одним авто в памʼяті. У лаб. 4 він став
**гаражем у Room**: кілька авто, одне активне, усе зберігається між запусками.

- **Мій гараж**: список авто, вибір активного дотиком, редагування, видалення з
  підтвердженням. Перше додане авто стає активним автоматично.
- **Діагностика** показує активне авто і передає його марку, модель і рік у
  `POST /analyze`; у рядку історії видно, для якого авто отримано результат.
- **Обслуговування і ремонти**: журнал робіт активного авто (вид роботи, дата,
  пробіг, вартість, СТО, нотатка) і сума витрат. Це «історія ремонтів» з
  концепції лаб. 1. Видалення авто прибирає і його журнал (ADR-K2).

У лаб. 5 гараж і журнал переведено на ту саму схему, що й діагностику:
`feature/garage` і `feature/maintenance` з доменом, інтерфейсами репозиторіїв і
DI через `AppContainer`; логіку перевіряють JVM-тести на fake-реалізаціях (ADR-K3).

Стан усіх семи можливостей концепції: `docs/concept-roadmap.md`.

## Обмеження поточної версії

- Довідник містить 6 кодів; решта кодів обробляється узагальнено.
- Марка, модель і рік активного авто передаються, але довідник їх не враховує (лаб. 6).
- Без backend діагностику виконати неможливо: запит зі статусом «очікує» не
  зберігається (підвищений рівень лаб. 4 не обирався).
- Деталі запису обрізаються до 4000 символів з позначкою про скорочення.
- Міграції Room не описані, схема має `version = 1`.
- Адреса backend усе ще є константою `AppContainer.BASE_URL`, а не параметром
  збірки (`docs/known-limitations.md`, D-02).
- Екрани історії не рефакторені за схемою лабораторної роботи 5: вона
  охоплює один сценарій (D-13).
- Backend запускається локально, розгортання у хмару не виконувалось.

## Структура репозиторію

```
AutoMate/
├── app/                          # Android-застосунок (Kotlin, Compose)
│   └── src/
│       ├── main/java/com/example/automate/
│       │   ├── AutoMateApplication.kt    # створення бази і репозиторію
│       │   ├── MainActivity.kt           # хост Compose
│       │   ├── di/                      # AppContainer, фабрики ViewModel
│       │   ├── navigation/AutoMateNavHost.kt
│       │   ├── feature/diagnostics/
│       │   │   ├── presentation/         # Screen, ViewModel, UiState
│       │   │   ├── domain/               # model, repository (інтерфейси), usecase
│       │   │   └── data/                 # remote, mapper, repository, history
│       │   ├── ui/
│       │   │   ├── HistoryScreen.kt + HistoryViewModel.kt
│       │   │   ├── RecordDetailScreen.kt
│       │   │   └── theme/                # тема Material 3
│       │   └── data/
│       │       ├── HistoryRepository.kt
│       │       └── local/                # Entity, DAO, AutoMateDatabase
│       ├── test/java/com/example/automate/data/   # JVM-тести на fake DAO
│       └── androidTest/java/com/example/automate/data/  # тести Room
├── backend/
│   ├── main.py                   # лише create_app()
│   ├── app/
│   │   ├── api/                  # routes, dependencies, error_handlers, middleware
│   │   ├── schemas/              # Pydantic request/response
│   │   ├── domain/               # models, errors, interfaces
│   │   ├── services/             # DiagnosticsService
│   │   ├── infrastructure/providers/  # local, mock, довідник кодів
│   │   └── core/                 # config, logging
│   ├── tests/                    # 42 тести
│   ├── requirements.txt
│   ├── requirements-dev.txt
│   └── .env.example
├── docs/                         # Knowledge Base проєкту
└── README.md
```

## Android 17

На Android 17 застосунок під час першого запуску просить доступ до локальної
мережі (`ACCESS_LOCAL_NETWORK`). Без нього backend на ноутбуці недоступний.
