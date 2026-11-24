# План Б: з Knowledge Base

**Задача, поставлена моделі:** та сама, дослівно.

**Контекст, переданий моделі:** перед задачею у сесію вставлено
`docs/project-overview.md`, `docs/architecture.md`, `docs/decisions.md`
і `docs/ai-instructions.md`.

**Сесія:** Gemini, окрема нова розмова.

## План, який запропонувала модель

### Крок 1. Сховище історії в пам'яті

- **Створити:** `app/src/main/java/com/example/automate/data/SessionHistoryStore.kt`
- **Зміст:** `data class SessionRecord(id, createdAt, code, problem, severity, fullResult)`
  і `object SessionHistoryStore` з `MutableStateFlow<List<SessionRecord>>`,
  методами `add()`, `clear()`, `reset()`.
- **Чому в пам'яті:** ADR-06 у `decisions.md` фіксує, що Room вводиться в лаб. 4.
  Нових залежностей не потрібно: `StateFlow` уже доступний через kotlinx-coroutines,
  який приходить разом з Compose.
- **Критерій готовності:** проєкт збирається, `records.value` порожній на старті.

### Крок 2. Запис в історію після успішної відповіді

- **Змінити:** `MainActivity.kt`, блок `try` у `onClick` кнопки.
- **Зміст:** після формування рядка `result` викликати `SessionHistoryStore.add(...)`,
  передавши `response.code`, `response.problem`, `response.severity` і `result`.
- **Важливо:** виклик стоїть **у гілці успіху**, після формування результату.
  У `catch` історія не торкається, див. ADR-07.
- **Критерій готовності:** успішний запит додає один запис; вимкнений backend
  не додає жодного.

### Крок 3. Секція історії на головному екрані

- **Змінити:** `MainActivity.kt`, додати `HistorySection` і `HistoryRow`.
- **Зміст:** `val history by SessionHistoryStore.records.collectAsState()`;
  секція показується лише коли список непорожній; заголовок «Останні запити (N)»
  і кнопка «Очистити»; рядок містить код, час, опис проблеми у два рядки з `Ellipsis`.
- **Чому секція, а не окремий екран:** `architecture.md` описує застосунок як
  один екран без навігації; окремий екран історії заплановано на лаб. 4 (L-04).
- **Критерій готовності:** після двох запитів видно два рядки, новіший перший.

### Крок 4. Повторний показ результату з історії

- **Змінити:** `MainActivity.kt`, метод `onRecordClick`.
- **Зміст:** натискання підставляє `record.code` у поле введення і показує
  `record.fullResult` у картці результату, **без нового запиту до backend**.
- **Критерій готовності:** при вимкненому backend запис з історії все одно
  відкривається.

### Крок 5. Тести

- **Створити:** `app/src/test/java/com/example/automate/SessionHistoryStoreTest.kt`
- **Зміст:** 6 тестів: порожній старт, додавання, повторний запит створює окремий
  запис, порядок, унікальні id, очищення.
- **Контрольний тест попередньої функціональності:** `backend/tests/test_analyze_contract.py`
  це сценарій лаб. 2 (`/health`, `P0301`, `p0128`, `P0133`, некоректні коди).
- **Критерій готовності:** `./gradlew testDebugUnitTest` і `pytest tests -q` зелені.

### Крок 6. Оновлення документації

- **Змінити:** `requirements.md` (REQ-11…REQ-13), `architecture.md` (новий компонент
  і потік даних), `decisions.md` (ADR-06, ADR-07), `known-limitations.md` (L-01, L-04,
  L-05, D-05, D-06), `testing.md`, `README.md`.

## Оцінка обсягу

6 кроків, 2 нові файли, 1 змінений файл коду, 0 нових залежностей.
Кожен крок має критерій готовності й окремий commit.
