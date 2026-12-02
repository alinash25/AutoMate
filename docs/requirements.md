# Вимоги

## Реалізовані вимоги

| ID | Вимога | Де реалізовано |
|---|---|---|
| REQ-01 | Користувач вводить OBD-II код у текстове поле | `MainActivity.kt`, `OutlinedTextField` |
| REQ-02 | Введення автоматично переводиться у верхній регістр | `MainActivity.kt`, `onValueChange` |
| REQ-03 | Порожній код не надсилається на backend | `MainActivity.kt`, перевірка `code.isBlank()` |
| REQ-04 | Застосунок показує стани: початковий, завантаження, успіх, помилка | `MainActivity.kt` |
| REQ-05 | Повторний запит можливий без перезапуску застосунку | `MainActivity.kt`, скидання `result`/`error` |
| REQ-06 | Backend перевіряє формат коду за шаблоном `[PCBU]NNNN` | `main.py`, `OBD_CODE_PATTERN` |
| REQ-07 | Backend повертає стабільну структуру відповіді | `main.py`, `AnalyzeResponse` |
| REQ-08 | Відомі коди розбираються за довідником | `ai_service.py`, `KNOWN_ERRORS` |
| REQ-09 | Невідомі коди розбираються евристично за структурою коду | `ai_service.py`, `_analyze_by_structure` |
| REQ-10 | Доступність сервісу перевіряється окремим endpoint | `main.py`, `GET /health` |
| REQ-11 | Успішний результат зберігається у локальній базі на пристрої | `data/HistoryRepository.kt`, `data/local/` |
| REQ-12 | Записи доступні після повного закриття і повторного запуску | Room, `automate.db` |
| REQ-13 | Історію можна очистити однією дією з підтвердженням | `HistoryScreen.kt`, діалог «Очистити історію?» |
| REQ-14 | Окремий екран історії зі списком у зворотному хронологічному порядку | `ui/HistoryScreen.kt`, `ORDER BY created_at DESC` |
| REQ-15 | Порожня історія показує зрозуміле повідомлення, а не порожній екран | `HistoryScreen.kt`, `EmptyHistoryMessage` |
| REQ-16 | Екран деталей показує вхідні дані та повний результат запису | `ui/RecordDetailScreen.kt` |
| REQ-17 | Один запис можна видалити з підтвердженням дії | `HistoryScreen.kt`, `AlertDialog` |
| REQ-18 | Повторний запит створює новий запис, а не змінює попередній | `@Insert` без `OnConflictStrategy.REPLACE`, autoGenerate id |
| REQ-19 | Помилка backend не створює запис в історії | `DiagnosticsViewModel`, збереження лише у гілці успіху |
| REQ-20 | Збережений результат явно позначений як історичний | `RecordDetailScreen`, «Збережений результат від …» |
| REQ-21 | Довгі результати обрізаються з позначкою про скорочення | `HistoryRepository.truncateDetails()` |
| REQ-22 | Стан екрана діагностики має чотири визначені стани | `DiagnosticsUiState`: Idle, Loading, Success, Error |
| REQ-23 | Повтор запиту є окремою дією, яка не стирає введений код | `DiagnosticsViewModel.retry()` |
| REQ-24 | Технічні помилки перетворюються на визначені категорії | `DiagnosticError` (8 категорій), `ErrorMapper` |
| REQ-25 | Повторне натискання під час запиту не дублює виклик | `DiagnosticsViewModel.submit()`, перевірка `isLoading` |
| REQ-26 | Джерело розборів підміняється без зміни UI | `DiagnosticsRepository` + `AppContainer.USE_FAKE_DIAGNOSTICS` |
| REQ-27 | Сценарій перевіряється без мережі й без backend | `FakeDiagnosticsRepository`, `MockDiagnosticsProvider` |
| REQ-28 | Backend обмежує час очікування джерела розборів | `DiagnosticsService`, `asyncio.wait_for` |
| REQ-29 | Доменні помилки backend мапляться на HTTP-статуси централізовано | `app/api/error_handlers.py` |
| REQ-30 | Кожен запит має наскрізний `request_id` у відповіді та логах | `RequestIdMiddleware` |
| REQ-31 | Активний провайдер видно з `GET /health` | `HealthResponse.provider` |
| REQ-32 | Розбір коду виконує зовнішня модель Gemini | `providers/gemini/provider.py` |
| REQ-33 | У модель передається лише код і контекст автомобіля | `providers/gemini/prompt.py` |
| REQ-34 | Відповідь моделі приходить структурованим JSON за схемою | `RESPONSE_SCHEMA`, `response_mime_type` |
| REQ-35 | Відповідь моделі перевіряється перед показом | `providers/gemini/parser.py` |
| REQ-36 | Непридатна відповідь не показується як результат | `parse_diagnosis` → `None` |
| REQ-37 | При недоступності моделі відповідь дає довідник | `FallbackDiagnosticsProvider` |
| REQ-38 | Помилка налаштування вимикає модель без повторних спроб | `FallbackDiagnosticsProvider._primary_disabled` |
| REQ-39 | Користувач бачить джерело розбору | `DiagnosisSource`, `sourceLabel()` |
| REQ-40 | Виклик моделі обмежений таймаутом | `asyncio.wait_for` |
| REQ-41 | Ключ моделі лише в середовищі | `AUTOMATE_GEMINI_API_KEY`, `.gitignore` |
| REQ-42 | Окремий стан «немає придатного результату» | `DiagnosticsUiState.NoResult` |
| REQ-43 | Дані автомобіля не стираються при помилці й повторі | `DiagnosticsScreenState`, `lastRequest` |
| REQ-44 | Контрольний набір прикладів відтворюється однією командою | `backend/scripts/evaluate.py` |
| REQ-45 | Контекст автомобіля зберігається разом з результатом в історії | колонка `vehicle`, `RoomDiagnosticHistoryWriter.formatVehicle()` |
| REQ-46 | Зміна схеми бази не втрачає історію користувача | `AutoMateDatabase.MIGRATION_1_2` |
| REQ-47 | Список і екран деталей показують, для якого автомобіля був запит | `ui/HistoryScreen.kt`, `ui/RecordDetailScreen.kt` |
| REQ-48 | Дефекти ведуться у трекері з серйозністю і способом повторної перевірки | `docs/issues.md`, GitHub Issues |

## Критерії готовності реалізованих вимог

- Backend запускається командою з README і відповідає на `GET /health`.
- Для кода `P0301` застосунок показує непорожній опис проблеми та щонайменше одну причину.
- Для кода `X1234` backend повертає 422, застосунок показує повідомлення, а не падає.
- Після двох різних запитів історія містить два записи, новіший першим.
- Після `adb shell am force-stop com.example.automate` і повторного запуску
  записи залишаються на місці.
- При вимкненому backend запит завершується помилкою, а `COUNT(*)` таблиці
  `diagnostic_records` не змінюється.
- Видалений запис не повертається після перезапуску застосунку.
- Додані в гараж два авто лишаються після перезапуску; активне позначене і те саме.
- Після видалення авто його записи ТО зникають, записи іншого авто лишаються.
- Запис ТО з датою в майбутньому або без пробігу не зберігається, під полем видно причину.

## Контекст авто для AI (лаб. 6, ADR-K4)

| ID | Вимога | Де реалізовано |
|---|---|---|
| REQ-K6-1 | Поля контексту заповнюються з активного авто гаража | `DiagnosticsViewModel.prefillFrom()` |
| REQ-K6-2 | Ручна зміна полів діє для поточного запиту, а підпис показує, що контекст змінено | `DiagnosticsScreenState.usesActiveVehicle` |
| REQ-K6-3 | Перемикання авто в гаражі підставляє дані нового авто | `VehiclePrefillTest` |
| REQ-K6-4 | У промпт ідуть лише код, марка, модель, рік; пробіг, номер, VIN ні | `test_prompt_contains_only_code_and_vehicle` |

## Незавершені функції

| Функція | Стан | Планується |
|---|---|---|
| Офлайн-запити зі статусом «очікує» | не реалізовано (підвищений рівень лаб. 4, не обирався) | за потреби |
| Адреса backend через конфігурацію, а не константу в коді | не реалізовано (`AppContainer.BASE_URL`) | лаб. 7 |
| Заповнена таблиця «Після» в `evaluation.md` | потребує особистого ключа Gemini | при запуску з ключем |
| Рефакторинг екранів історії за тією ж схемою | не виконувався: лаб. 5 охоплює один сценарій | за потреби |
| Instrumented-тести UI (Compose) | не реалізовано | лаб. 7 |

## Що змінилось у гаражі та журналі ТО в лаб. 5

Поведінка для користувача та сама (REQ-22..30 виконуються як у лаб. 4), змінилась
будова: доменні моделі замість сутностей Room на екранах, інтерфейси
репозиторіїв, constructor injection з `AppContainer` і нових JVM-тестів
(ADR-K3).
