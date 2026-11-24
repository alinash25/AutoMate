# Архітектура

Документ описує фактичну структуру коду після лабораторної роботи 6.

У лабораторній роботі 5 виконано **обидва варіанти** рефакторингу: А
(архітектура мобільного клієнта) і Б (архітектура backend на FastAPI).
У лабораторній роботі 6 поверх цієї структури додано генеративну модель як
як ще одну реалізацію того самого `DiagnosticsProvider`.

## До рефакторингу (стан після лаб. 4)

```
Mobile                                        Backend
──────                                        ───────
DiagnosticsScreen                             main.py
  └─ DiagnosticsViewModel                       ├─ app = FastAPI(...)
       ├─ RetrofitClient.api.analyze()           ├─ GET /health
       ├─ buildString { ... }   (форматування)   ├─ POST /analyze
       ├─ historyRepository.save(...)            │    ├─ re.fullmatch(...)
       └─ catch (e) -> "Помилка: ${e.class}"     │    ├─ analyze_error(code)
                                                 │    └─ HTTPException(...)
AnalyzeResponse (DTO)                            └─ AnalyzeRequest/Response
  └─ використовується і як модель екрана
                                               ai_service.py
                                                 └─ analyze_error()  (виклик напряму)
```

Проблеми: один клас робить усе; зовнішня залежність створюється всередині
того, хто її використовує; DTO = модель екрана; помилки це довільні рядки;
для тесту потрібен запущений backend.

## Після рефакторингу

### Варіант А: мобільний клієнт

```
feature/diagnostics/
├── presentation/
│   ├── DiagnosticsScreen.kt      - лише відображення станів
│   ├── DiagnosticsViewModel.kt   - стан екрана, виклик use case, повтор
│   └── DiagnosticsUiState.kt     - Idle / Loading / Success / NoResult / Error
├── domain/
│   ├── model/
│   │   ├── Diagnosis.kt          - доменна модель результату
│   │   ├── Severity.kt           - enum замість рядка
│   │   ├── DiagnosisSource.kt    - джерело розбору замість confidence
│   │   ├── VehicleContext.kt     - марка, модель, рік
│   │   └── DiagnosticError.kt    - 8 категорій помилок
│   ├── repository/
│   │   ├── DiagnosticsRepository.kt      - інтерфейс джерела розборів
│   │   └── DiagnosticHistoryWriter.kt    - інтерфейс запису в історію
│   └── usecase/
│       └── AnalyzeObdCodeUseCase.kt      - прикладний сценарій
└── data/
    ├── remote/
    │   ├── DiagnosticsApi.kt     - інтерфейс Retrofit
    │   ├── RetrofitFactory.kt    - створення клієнта, таймаути
    │   └── dto/                  - AnalyzeRequestDto, AnalyzeResponseDto
    ├── mapper/
    │   ├── DiagnosisMapper.kt    - DTO → доменна модель
    │   └── ErrorMapper.kt        - виключення → категорія помилки
    ├── repository/
    │   ├── RemoteDiagnosticsRepository.kt - реальна реалізація (HTTP)
    │   └── FakeDiagnosticsRepository.kt   - друга реалізація (без мережі)
    └── history/
        └── RoomDiagnosticHistoryWriter.kt - адаптер до Room

di/
├── AppContainer.kt          - composition root
└── ViewModelFactories.kt    - передача залежностей у конструктори ViewModel
```

Потік виклику:

```
DiagnosticsScreen
   │ viewModel.analyze()
   ▼
DiagnosticsViewModel ──────► DiagnosticsUiState.Loading
   │ analyzeObdCode(code)
   ▼
AnalyzeObdCodeUseCase        нормалізація, перевірка «не порожньо»
   │ repository.analyze(code)
   ▼
DiagnosticsRepository (інтерфейс)
   ├── RemoteDiagnosticsRepository ──► DiagnosticsApi ──► HTTP
   └── FakeDiagnosticsRepository  ──► відповідь у пам'яті
   │
   │ Result<Diagnosis> | Result.failure(DiagnosticError)
   ▼
AnalyzeObdCodeUseCase ──► historyWriter.save(diagnosis)   лише при успіху
   ▼
DiagnosticsViewModel ──► Success(diagnosis) | Error(category)
```

Типи Retrofit, OkHttp, Gson і Room не виходять за межі шару `data`:
`domain` і `presentation` про них не знають.

### Варіант Б: backend на FastAPI

```
backend/
├── main.py                       - лише create_app()
├── app/
│   ├── api/
│   │   ├── app_factory.py        - складання застосунку
│   │   ├── dependencies.py       - composition root HTTP-шару
│   │   ├── error_handlers.py     - доменна помилка → HTTP-статус
│   │   ├── middleware.py         - наскрізний request_id
│   │   └── routes/
│   │       ├── health.py         - GET /health
│   │       └── diagnostics.py    - POST /analyze
│   ├── schemas/                  - Pydantic request/response
│   ├── domain/
│   │   ├── models.py             - ObdCode, VehicleContext, Diagnosis, Severity
│   │   ├── errors.py             - InvalidCode, UnknownCode, ProviderUnavailable, ProviderTimeout
│   │   └── interfaces.py         - Protocol DiagnosticsProvider
│   ├── services/
│   │   └── diagnostics_service.py - прикладний сценарій
│   ├── infrastructure/providers/
│   │   ├── knowledge_base.py     - довідник кодів
│   │   ├── local_provider.py     - довідник + евристика
│   │   ├── mock_provider.py      - тестова реалізація (success / error / unknown)
│   │   ├── fallback_provider.py  - Gemini як основне, довідник як резервне
│   │   └── gemini/
│   │       ├── prompt.py         - підготовка даних і схема відповіді
│   │       ├── client.py         - виклик моделі, єдине місце з SDK
│   │       ├── parser.py         - перетворення і перевірка результату
│   │       └── provider.py       - з'єднує три кроки
│   └── core/
│       ├── config.py             - Settings з environment variables
│       └── logging.py
└── tests/                        - 42 тести, без мережі й без ключів
```

Потік виклику:

```
POST /analyze
   │
   ▼
RequestIdMiddleware        призначає або приймає X-Request-ID
   │
   ▼
routes/diagnostics.py      приймає AnalyzeRequest, викликає сервіс
   │ service.analyze(raw_code, context)
   ▼
DiagnosticsService         нормалізація → валідація → asyncio.wait_for(timeout)
   │ provider.analyze(code, context)
   ▼
DiagnosticsProvider (Protocol)
   ├── FallbackDiagnosticsProvider ──► Gemini, при збої - довідник
   │      ├── GeminiDiagnosticsProvider ──► prompt → client → parser
   │      └── LocalKnowledgeBaseProvider
   ├── LocalKnowledgeBaseProvider  ──► довідник, далі евристика
   └── MockDiagnosticsProvider     ──► фіксована відповідь або помилка
   │
   │ Diagnosis | None | ProviderUnavailableError | ProviderConfigurationError
   ▼
DiagnosticsService         None → UnknownCodeError, виключення → ProviderUnavailableError
   │
   ▼
error_handlers.py          InvalidCode→422, UnknownCode→404, Unavailable→503, Timeout→504
   │
   ▼
AnalyzeResponse            + request_id у тілі та заголовку
```

Конкретний FastAPI існує лише у шарі `api`; сервіс і домен про HTTP не знають.

### Гараж і журнал ТО (концепція лаб. 1, перенесено на ту саму схему)

```
feature/garage/
├── domain/model/Vehicle.kt            Vehicle, VehicleInfo, FuelKind, VehicleRules
├── domain/repository/GarageRepository.kt   GarageRepository, ActiveVehicleIdStore
├── data/RoomGarageRepository.kt       Room + SharedPrefsActiveVehicleStore
└── presentation/                      GarageScreen, VehicleFormScreen, GarageViewModel
feature/maintenance/
├── domain/model/MaintenanceRecord.kt  MaintenanceRecord, MaintenanceKind, MaintenanceRules
├── domain/repository/MaintenanceRepository.kt
├── data/RoomMaintenanceRepository.kt
└── presentation/                      MaintenanceScreen, MaintenanceViewModel
```

Гараж → діагностика: `AppContainer` передає `garageRepository.observeActive()`
у `DiagnosticsViewModel`; той будує `VehicleContext` і передає його в
`AnalyzeObdCodeUseCase(code, vehicle)` → `DiagnosticsRepository.analyze(code, vehicle)`
→ `AnalyzeRequestDto(brand, model, year)`. Той самий контекст пишеться в історію.

## Таблиця відповідальності після рефакторингу

| Компонент | Відповідальність | Що НЕ робить |
|---|---|---|
| `DiagnosticsScreen` | показ станів, передача дій | не знає про HTTP, DTO, базу |
| `DiagnosticsViewModel` | стан екрана, повтор, захист від подвійного натискання | не формує запит, не форматує текст для бази |
| `AnalyzeObdCodeUseCase` | нормалізація, перевірка входу, запис в історію | не знає про Retrofit і Room |
| `RemoteDiagnosticsRepository` | HTTP-виклик, перехід на доменні типи | не вирішує, що робити з помилкою |
| `ErrorMapper` / `DiagnosisMapper` | переклад технічних типів у доменні | не містить логіки сценарію |
| `AppContainer` | створення реалізацій | не містить логіки |
| `GarageViewModel` / `MaintenanceViewModel` | стан екранів гаража і журналу | не знають про Room і SharedPreferences |
| `RoomGarageRepository` | сутність ↔ домен, вибір активного авто | не знає про екрани |
| `routes/diagnostics.py` | приймання запиту і повернення response model | не містить бізнес-логіки |
| `DiagnosticsService` | сценарій, таймаут, категоризація | не знає про HTTP-статуси |
| `LocalKnowledgeBaseProvider` | розбір коду | не знає, хто його викликає |
| `gemini/prompt.py` | підготовка даних для моделі | не викликає модель і не розбирає відповідь |
| `gemini/client.py` | виклик SDK | не формує промпт і не тлумачить результат |
| `gemini/parser.py` | перевірка і перетворення відповіді | не знає, звідки відповідь прийшла |
| `FallbackDiagnosticsProvider` | вибір джерела, вимкнення при помилці налаштування | не розбирає коди сам |
| `error_handlers.py` | доменна помилка → HTTP | не містить сценарію |

## Заміна реалізації

| Що замінити | Де змінюється | Що НЕ змінюється |
|---|---|---|
| Mobile: real → fake репозиторій | `AppContainer.USE_FAKE_DIAGNOSTICS` | екрани, ViewModel, use case |
| Backend: local → mock провайдер | `AUTOMATE_PROVIDER=mock` у `.env` | routes, service, schemas |
| Backend: довідник → Gemini з fallback | `AUTOMATE_PROVIDER=gemini` + ключ у `.env` | routes, service, schemas, мобільний клієнт |
| Backend у тестах | `app.dependency_overrides[get_diagnostics_service]` | продакшн-код |

## Структура запису історії

Таблиця `diagnostic_records` лишилась без змін з лабораторної роботи 4.
Текст для поля `result_details` формує
`RoomDiagnosticHistoryWriter.formatDetails()`, а не ViewModel.

| Поле | Тип | Призначення |
|---|---|---|
| `id` | INTEGER PK autoGenerate | локальний ідентифікатор |
| `created_at` | INTEGER | час отримання результату |
| `code` | TEXT | нормалізований код OBD-II |
| `input_summary` | TEXT | короткий опис запиту |
| `result_summary` | TEXT | короткий опис результату |
| `result_details` | TEXT | повний текст (до 4000 символів) |
| `severity` | TEXT | low / medium / high / unknown |
| `needs_service` | INTEGER | чи потрібен сервіс |
| `vehicle` | TEXT \| NULL | марка, модель і рік автомобіля (додано у версії 2) |
| `status` | TEXT | стан обробки, завжди «готово» |

Міграція з версії 1 на 2 додає колонку `vehicle`; деталі та причини вибору
міграції замість перестворення бази лежать у `docs/storage.md`.

## Адресація backend

| Середовище | Base URL | Де задається |
|---|---|---|
| Емулятор Android | `http://10.0.2.2:8000/` | `AppContainer.BASE_URL` |
| Фізичний пристрій | `http://<IP хост-машини>:8000/` | там само |

Адреса все ще є константою в коді: це борг D-02, запланований на лаб. 7.
