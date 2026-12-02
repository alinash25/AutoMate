# AutoMate

Мобільний застосунок для автомобілістів: водій вводить OBD-II код помилки, який показав
сканер, а застосунок повертає зрозуміле пояснення несправності, можливі причини,
рівень серйозності та рекомендації щодо подальших дій. Навколо цього сценарію
побудований цифровий помічник автомобіліста: гараж, обслуговування, витрати та
довідник допомоги на дорозі (усі сім можливостей концепції лаб. 1).

Сценарій MVP: **як водій я вводжу OBD-II код помилки, щоб зрозуміти, що саме сталося з
автомобілем і чи можна продовжувати поїздку.**


## Розділи застосунку (нижня навігація)

| Розділ | Що робить | Модуль | Зʼявився |
|---|---|---|---|
| Діагностика | OBD-II код → AI-пояснення несправності; враховує активне авто з гаража | `feature/diagnostics/` | лаб. 2, AI лаб. 6 |
| Гараж | авто користувача: марка, модель, рік, пробіг, VIN, пальне, бак; вибір активного | `feature/garage/` | лаб. 3 (одне авто) → лаб. 4 (Room) |
| Обслуговування | журнал ТО і ремонтів + нагадування «гаразд / скоро / прострочено» | `feature/maintenance/` | лаб. 4, нагадування лаб. 6 |
| Витрати | облік за категоріями, підсумки, середня витрата пального | `feature/expenses/` | лаб. 6, витрата пального лаб. 7 |
| Допомога | екстрені номери + власні СТО й евакуатори, дзвінок одним дотиком | `feature/assistance/` | лаб. 7 |

Як концепція лаб. 1 реалізовувалась по лабораторних: `docs/concept-roadmap.md`.
Деталі фінальної версії: `docs/requirements-concept.md`, `docs/architecture-concept.md`,
`docs/storage-concept.md`, `docs/decisions-concept.md`, `docs/testing-concept.md`,
`docs/known-limitations-concept.md`.

## Збірка

Шлях до проєкту курсу містить кириличні символи, тому AGP блокує звичайний
`./gradlew`. Скрипт робить ASCII-копію і запускає Gradle у ній:

```bash
./scripts/build.sh                          # APK (:app:assembleDebug)
./scripts/build.sh :app:testDebugUnitTest   # юніт-тести
```

APK зʼявляється в `app/build/outputs/apk/debug/app-debug.apk`.
Для проєкту в ASCII-шляху працює і звичайний `./gradlew assembleDebug`.

## Склад проєкту

| Частина | Технології | Розташування |
|---|---|---|
| Мобільний застосунок | Kotlin, Jetpack Compose, Retrofit, Room, Navigation | `app/` |
| Backend API | Python, FastAPI, Pydantic | `backend/app/` |
| Інтелектуальний компонент | Gemini (`google-genai`) з fallback на локальний довідник | `backend/app/infrastructure/providers/` |
| Knowledge Base проєкту | документація для контрольованої розробки з coding-агентом | `docs/` |

Потік даних:
`Compose UI → ViewModel → Retrofit → POST /analyze → FastAPI → analyze_error() → JSON → ViewModel → UI`,
а після успішної відповіді: `ViewModel → HistoryRepository → Room → Flow → екран історії`.

Екрани: діагностика, історія діагностик, деталі запису.

## AI-функція

Розбір коду виконує генеративна модель **Gemini** на backend. Модель отримує
код помилки і марку, модель і рік активного авто з гаража (їх можна змінити для одного запиту).
Відповідь приходить структурованим JSON за заданою схемою і перевіряється
перед показом.

Якщо модель недоступна або не дала придатного результату, відповідь дає
локальний довідник. Користувач завжди бачить **джерело розбору**:

| Джерело на екрані | Що означає |
|---|---|
| модель Gemini | конкретний розбір від моделі |
| довідник несправностей | перевірений вручну опис одного з 6 кодів |
| структура коду (без приладової діагностики) | визначено лише підсистему |

Числової «впевненості» в застосунку немає свідомо: self-reported confidence
від генеративної моделі нічого не гарантує (`docs/decisions.md`, ADR-23).

### Увімкнути модель

```bash
cd backend
cp .env.example .env
# у .env вписати власний ключ з https://aistudio.google.com/apikey
#   AUTOMATE_PROVIDER=gemini
#   AUTOMATE_GEMINI_API_KEY=<ваш ключ>
uvicorn main:app --reload --host 0.0.0.0 --port 8000
curl http://localhost:8000/health    # "provider": "gemini+local"
```

Без ключа застосунок автоматично працює на довіднику і пише про це в лог,
нічого не падає.

### Що передається у зовнішній сервіс

Лише код помилки і, за наявності, марка, модель, рік. Ні історії запитів,
ні VIN, ні номерного знака, ні ідентифікатора пристрою. Ключ моделі лишається
на сервері: у APK він не потрапляє.

### Контрольний набір прикладів

```bash
cd backend
python scripts/evaluate.py --repeat 3
```

Скрипт проганяє 15 прикладів (6 типових, 2 граничних, 2 некоректних,
5 на регресію) через запущений backend і друкує таблицю у Markdown.
Критерії приймання і результати лежать у `docs/evaluation.md`.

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
| `docs/spec-driven.md` | що таке spec-driven development у цьому проєкті і що це дало |
| `docs/storage.md` | що зберігається локально, чим, міграція схеми, шифрування і синхронізація |
| `docs/testing.md` | команди запуску тестів і обов'язкові сценарії |
| `docs/issues.md` | трекер дефектів: серйозність, стан, спосіб повторної перевірки |
| `docs/known-limitations.md` | обмеження, технічний борг, ризики |
| `docs/decisions.md` | прийняті технічні рішення (ADR) і причини |
| `docs/ai-instructions.md` | правила роботи coding-агента з репозиторієм |
| `docs/evaluation.md` | контрольний набір прикладів, критерії приймання, результати |
| `docs/features/` | специфікації фіч з вимогами і критеріями приймання |
| `docs/functional-tests.md` | функціональні перевірки фінальної збірки, виправлені дефекти |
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
2. Скопіювати приклад конфігурації і вписати адресу backend:

   ```bash
   cp local.properties.example local.properties
   ```

   | Де запускаєте | `automate.api.baseUrl` |
   |---|---|
   | Емулятор | `http://10.0.2.2:8000/`, тобто localhost хост-машини з емулятора |
   | Фізичний пристрій | `http://<IP-ноутбука>:8000/`, обидва пристрої в одній Wi-Fi мережі |

   Адреса потрапляє у `BuildConfig.API_BASE_URL` на етапі збірки; у коді її немає.

3. Для фізичного пристрою додати той самий IP у
   `app/src/main/res/xml/network_security_config.xml`: відкритий HTTP
   дозволено лише для перелічених там адрес.
4. Переконатися, що backend запущено, і запустити конфігурацію `app`.

### Збірка і встановлення APK

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

APK це debug-збірка: вона встановлюється через `adb`, а не через Google Play.
Фінальна версія позначена тегом `lab7-final`.

### Запуск без backend (для демонстрації UI)

```kotlin
// app/src/main/java/com/example/automate/di/AppContainer.kt
const val USE_FAKE_DIAGNOSTICS = true
```

Працює лише в debug-збірці: у release умова `BuildConfig.DEBUG` вимикає
fake-реалізацію.

## Тести

```bash
# backend - 76 тестів, без мережі й без ключів
cd backend && pip install -r requirements-dev.txt && pytest tests -q

# мобільний застосунок - JVM-тестів: 121, без емулятора
./gradlew testDebugUnitTest

# тести бази - instrumented: 11, потрібен емулятор або пристрій
./gradlew connectedDebugAndroidTest
```

Усього тестів: 208. Усі, крім instrumented, виконуються без мережі, запущеного
backend і API-ключів: зовнішні залежності підміняються
`FakeDiagnosticsRepository`, `MockDiagnosticsProvider` і `FakeGeminiClient`.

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

Обов'язкове поле лише `code`. Поля `brand`, `model`, `year` опційні; у режимі
`gemini` вони потрапляють у промпт моделі.

Необов'язковий заголовок `X-Request-ID` повертається у відповіді, що зручно для
звірки з логами.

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
  "source": "knowledge_base",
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
серйозність, прапорець потреби у сервісі, марка з моделлю і роком автомобіля,
статус.

Схема має версію 2; міграція з версії 1 додає колонку `vehicle` і не втрачає
наявні записи. Чому саме міграція, а не перестворення бази, і що зроблено
щодо шифрування та синхронізації, описано у `docs/storage.md`.

Невдалі спроби в історію не потрапляють: `historyRepository.save(...)`
викликається тільки у гілці успішної відповіді (`docs/decisions.md`, ADR-07).
Повторний запит того самого коду створює **новий** запис, а не перезаписує
попередній (ADR-10).

Видалити дані можна кнопками в застосунку або через «Стерти дані» для
застосунку в налаштуваннях Android. Перелік того, що свідомо **не**
зберігається на пристрої, наведений у `docs/known-limitations.md`.

## Кроки перевірки

Мінімальний прогін, яким перевіряється, що все працює:

| № | Дія | Очікуваний результат |
|---|---|---|
| 1 | `curl http://localhost:8000/health` | `{"status":"ok", …, "provider":"…"}` |
| 2 | `cd backend && pytest tests -q` | 76 passed |
| 3 | `./gradlew testDebugUnitTest` | 71 тест зелений |
| 4 | У застосунку ввести `P0301` → «Проаналізувати» | Картка з описом, причинами, рекомендаціями і джерелом розбору |
| 5 | Відкрити «Історія діагностик» | Запис з'явився у списку |
| 6 | Вимкнути backend, повторити запит | Повідомлення «Немає з'єднання…» + кнопка «Повторити» |
| 7 | Увімкнути backend, натиснути «Повторити» | Результат приходить без перезапуску застосунку |
| 8 | `adb shell am force-stop com.example.automate`, запустити знову | Записи історії на місці |

Повний перелік функціональних перевірок, умови прогону і виправлені дефекти наведені у
`docs/functional-tests.md`. Контрольний набір прикладів AI описаний у
`docs/evaluation.md`.

## Конфігурація

| Файл | Призначення | У Git |
|---|---|---|
| `local.properties.example` | приклад: шлях до SDK, адреса backend | так |
| `local.properties` | реальні значення | **ні** |
| `backend/.env.example` | приклад: провайдер, таймаут, модель | так |
| `backend/.env` | реальні значення, включно з ключем Gemini | **ні** |

Жодного ключа немає ні в коді, ні в APK, ні в репозиторії.

## Обмеження поточної версії

- Режим `gemini` вимагає особистого ключа і працює лише онлайн; без ключа
  застосунок працює на довіднику з 6 кодів.
- Відповідь генеративної моделі нестабільна між прогонами навіть при
  `temperature=0.2`.
- Технічну істинність розборів моделі не перевіряв фахівець: критерії
  приймання перевіряють структуру результату, а не правильність діагнозу.
- Після помилки налаштування моделі (неправильний ключ) її потрібно
  перезапустити разом із процесом uvicorn.
- Без backend діагностику виконати неможливо: запит зі статусом «очікує» не
  зберігається (підвищений рівень лаб. 4 не обирався).
- Деталі запису обрізаються до 4000 символів з позначкою про скорочення.
- Екрани історії не рефакторені за схемою лабораторної роботи 5: вона
  охоплює один сценарій (D-13).
- Немає instrumented-тестів Compose UI: стани екрана перевіряються через
  ViewModel, а не через реальний рендер (L-16).
- Для фізичного пристрою IP ноутбука треба вписати у двох місцях:
  `local.properties` і `network_security_config.xml` (L-19).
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
├── local.properties.example      # приклад: SDK і адреса backend
├── backend/
│   ├── main.py                   # лише create_app()
│   ├── app/
│   │   ├── api/                  # routes, dependencies, error_handlers, middleware
│   │   ├── schemas/              # Pydantic request/response
│   │   ├── domain/               # models, errors, interfaces
│   │   ├── services/             # DiagnosticsService
│   │   ├── infrastructure/providers/  # local, mock, довідник кодів
│   │   └── core/                 # config, logging
│   ├── scripts/evaluate.py       # прогін контрольного набору прикладів
│   ├── tests/                    # 76 тестів
│   ├── requirements.txt
│   ├── requirements-dev.txt
│   └── .env.example
├── docs/                         # Knowledge Base проєкту
└── README.md
```

## Android 17

На Android 17 застосунок під час першого запуску просить доступ до локальної
мережі (`ACCESS_LOCAL_NETWORK`). Без нього backend на ноутбуці недоступний.
