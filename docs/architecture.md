# Архітектура

Документ описує фактичну структуру коду після лабораторної роботи 4.

## Компоненти

```
┌─────────────────────────── Android (Kotlin, Compose) ──────────────────────────┐
│                                                                                │
│  AutoMateApplication.kt     - service locator: database, historyRepository      │
│  MainActivity.kt            - хост Compose, передає Application у NavHost       │
│  navigation/AutoMateNavHost.kt - три маршрути: diagnostics, history, history/{id}│
│                                                                                │
│  ui/                                                                           │
│    DiagnosticsScreen.kt     - поле введення, кнопка, стани, картка результату   │
│    DiagnosticsViewModel.kt  - стан екрана, запит до backend, запис в історію    │
│    HistoryScreen.kt         - список записів, порожній стан, діалоги видалення  │
│    HistoryViewModel.kt      - HistoryUiState (Loading / Empty / Records)        │
│    RecordDetailScreen.kt    - вхідні дані і повний результат одного запису      │
│    Formatting.kt            - формат дати, назва рівня серйозності              │
│                                                                                │
│  data/                                                                         │
│    HistoryRepository.kt     - шар між DAO і ViewModel                           │
│    local/DiagnosticRecordEntity.kt - сутність таблиці diagnostic_records        │
│    local/DiagnosticRecordDao.kt    - observeAll, findById, insert, delete       │
│    local/AutoMateDatabase.kt       - RoomDatabase, version = 1                  │
│                                                                                │
│  network/ApiService.kt      - Retrofit, моделі JSON, RetrofitClient             │
│  ui/theme/                  - тема Material 3                                   │
└────────────────────────────────────┬───────────────────────────────────────────┘
                                     │ HTTP POST /analyze (JSON)
                                     ▼
┌──────────────────────────── Backend (Python, FastAPI) ─────────────────────────┐
│  main.py       - GET /health, POST /analyze, валідація, моделі Pydantic         │
│  ai_service.py - analyze_error(): довідник KNOWN_ERRORS, далі евристика         │
└────────────────────────────────────────────────────────────────────────────────┘
```

Backend і інтелектуальний компонент у лабораторній роботі 4 не змінювались.

## Гараж і журнал обслуговування (лаб. 4)

```
GarageScreen / VehicleFormScreen ─► GarageViewModel ─► GarageRepository ─► VehicleDao ─► vehicles
                                                            │
                                                            └─► ActiveVehicleStore (SharedPreferences)
MaintenanceScreen ─► MaintenanceViewModel ─► MaintenanceRepository ─► MaintenanceRecordDao ─► maintenance_records
DiagnosticsViewModel ─► (активне авто) ─► AnalyzeRequest(brand, model, year)
```

Ланцюжок той самий, що й для історії: екран не бачить DAO, ViewModel отримує
репозиторій з `AutoMateApplication`. Журнал ТО завжди привʼязаний до активного
авто; перемикання авто в гаражі одразу перемикає журнал (`flatMapLatest`).

## Потік даних основного сценарію

```
DiagnosticsScreen            користувач вводить код, натискає «Проаналізувати»
      │ viewModel.analyze()
      ▼
DiagnosticsViewModel         перевірка «поле не порожнє» → loading = true
      │ RetrofitClient.api.analyze(AnalyzeRequest(code))
      ▼
POST /analyze ──► FastAPI ──► analyze_error() ──► JSON
      │
      ▼
DiagnosticsViewModel         формує текст результату
      │                      ← точка валідності результату
      │ historyRepository.save(...)        ТІЛЬКИ у гілці успіху
      ▼
HistoryRepository ──► DiagnosticRecordDao.insert() ──► SQLite (automate.db)
      │
      │ Flow<List<DiagnosticRecordEntity>>
      ▼
HistoryViewModel ──► HistoryUiState ──► HistoryScreen (оновлюється автоматично)
```

Точка збереження одна: `DiagnosticsViewModel.analyze()`, у блоці після
успішного розбору відповіді. У `catch` історія не торкається, тому мережева
помилка або 422 не створюють запис зі статусом «готово».

## Структура запису історії

Таблиця `diagnostic_records`:

| Поле | Тип | Призначення |
|---|---|---|
| `id` | INTEGER PK autoGenerate | локальний ідентифікатор |
| `created_at` | INTEGER | час отримання результату, epoch millis |
| `code` | TEXT | нормалізований код OBD-II |
| `input_summary` | TEXT | короткий опис запиту для списку |
| `result_summary` | TEXT | короткий опис результату для списку |
| `result_details` | TEXT | повний текст для екрана деталей (до 4000 символів) |
| `severity` | TEXT | `low` / `medium` / `high` / `unknown` |
| `needs_service` | INTEGER (boolean) | чи потрібен сервіс |
| `status` | TEXT | стан обробки, у базовому рівні завжди «готово» |

Принцип: у базі лежить **факт** (що запитали, що отримали, коли), а похідні
значення обчислюються під час показу. Наприклад, назва рівня серйозності
українською (`severityLabel()`) не зберігається, бо вона формується в UI, тому
зміна формулювання не вимагає переписування бази.

## Межі відповідальності (фактичні)

| Компонент | Відповідальність | Відоме змішування |
|---|---|---|
| `DiagnosticsScreen` | лише відображення і передача дій у ViewModel | немає |
| `DiagnosticsViewModel` | стан екрана, виклик HTTP, форматування, запис в історію | виконує роботу трьох шарів |
| `HistoryScreen` / `HistoryViewModel` | список, порожній стан, видалення | до UI потрапляє сутність Room |
| `HistoryRepository` | операції зі сховищем, обрізання довгих текстів | немає |
| `DiagnosticRecordDao` | SQL-запити | немає |
| `RetrofitClient` | створення HTTP-клієнта | BASE_URL захардкоджено |

Змішування у `DiagnosticsViewModel` і використання сутності Room як моделі
екрана є усвідомленим технічним боргом, запланований до розбору в
лабораторній роботі 5.

## Де фізично живуть дані

| Дані | Сховище |
|---|---|
| Історія діагностик | Room, таблиця `diagnostic_records` |
| Автомобілі | Room, таблиця `vehicles` |
| Журнал ТО і ремонтів | Room, таблиця `maintenance_records` (CASCADE від `vehicles`) |
| Активне авто | `SharedPreferences` `automate_garage`, ключ `active_vehicle_id` |


| Дані | Місце | Видалення |
|---|---|---|
| Історія діагностик | `/data/data/com.example.automate/databases/automate.db` | кнопки «Видалити» / «Очистити» в застосунку або видалення даних застосунку в налаштуваннях Android |
| Введений код | пам'ять ViewModel | зникає при закритті застосунку |

## Адресація backend

| Середовище | Base URL |
|---|---|
| Емулятор Android | `http://10.0.2.2:8000/` |
| Фізичний пристрій | `http://<IP хост-машини>:8000/` |
