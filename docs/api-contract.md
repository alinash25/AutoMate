# Контракт API

Base URL локального запуску: `http://localhost:8000`
(з емулятора це `http://10.0.2.2:8000`).

Усі запити й відповіді мають тип `application/json`, кодування UTF-8.

## `GET /health`

Перевірка доступності сервісу. Параметрів немає.

**200 OK**

```json
{ "status": "ok", "message": "AutoMate backend is running", "provider": "local" }
```

Поле `provider` показує активну реалізацію джерела розборів (`local` або
`mock`), і це дає змогу з одного запиту переконатися, що сервер запущено у
потрібному режимі.

Мобільний застосунок цей endpoint поки не викликає: він використовується для
ручної перевірки, що backend піднявся.

## `POST /analyze`

### Запит

| Поле | Тип | Обов'язкове | Опис |
|---|---|---|---|
| `code` | string | так | OBD-II код, формат `[PCBU]NNNN`, регістр не важливий |
| `brand` | string | ні | Марка автомобіля; у поточній версії не впливає на результат |
| `model` | string | ні | Модель автомобіля; не впливає на результат |
| `year` | integer | ні | Рік випуску; не впливає на результат |

```json
{ "code": "P0301", "brand": "Skoda", "model": "Octavia", "year": 2014 }
```

### Успішна відповідь (200)

| Поле | Тип | Опис |
|---|---|---|
| `code` | string | Нормалізований код (верхній регістр, без пробілів) |
| `problem` | string | Опис несправності одним реченням |
| `possible_causes` | string[] | Можливі причини, від найімовірнішої |
| `severity` | string | `low` \| `medium` \| `high` \| `unknown` |
| `recommendations` | string[] | Що робити водієві |
| `needs_service` | boolean | Чи потрібен візит до автосервісу |
| `source` | string | Джерело розбору: `knowledge_base`, `code_structure`, `ai_model`, `mock` |
| `request_id` | string \| null | Ідентифікатор запиту для звірки з логами |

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
  "needs_service": true
}
```

### Помилки

| HTTP | Коли виникає | Тіло |
|---|---|---|
| 422 | `code` не відповідає шаблону `[PCBU]NNNN` або поле відсутнє | `{"detail": "Некоректний формат OBD-II коду"}` |
| 404 | формат коду коректний, але підсистему визначити неможливо | `{"detail": "Для цього коду поки немає пояснення"}` |

Тіло помилки містить лише текст для користувача. Stack trace і внутрішні
повідомлення у відповідь не потрапляють.

### Приклад некоректного запиту

```bash
curl -X POST http://localhost:8000/analyze \
  -H "Content-Type: application/json" \
  -d '{"code":"X1234"}'
# 422 {"detail":"Некоректний формат OBD-II коду"}
```

## Узгодженість з мобільним клієнтом

| Поле відповіді | Поле в `AnalyzeResponseDto` (Kotlin) | Поле в `Diagnosis` (domain) |
|---|---|---|
| `code` | `code: String?` | `code: String` |
| `problem` | `problem: String?` | `problem: String` |
| `possible_causes` | `possible_causes: List<String>?` | `possibleCauses: List<String>` |
| `severity` | `severity: String?` | `severity: Severity` (enum) |
| `recommendations` | `recommendations: List<String>?` | `recommendations: List<String>` |
| `needs_service` | `needs_service: Boolean?` | `needsService: Boolean` |
| `source` | `source: String?` | `source: DiagnosisSource` (enum) |
| `request_id` | `request_id: String?` | `requestId: String?` |

Імена полів у DTO збігаються з JSON дослівно (snake_case), тому анотації
`@SerializedName` не потрібні. Усі поля DTO nullable: неповна відповідь
перетворюється на категорію `DiagnosticError.InvalidResponse`, а не на падіння
застосунку. Доменна модель `Diagnosis` від формату JSON не залежить, тому
перейменування поля на backend зачіпає лише `DiagnosisMapper`.

### Відповідність HTTP-статусу і категорії помилки на клієнті

| HTTP / виключення | `DiagnosticError` | Кнопка «Повторити» |
|---|---|---|
| 422 | `InvalidCode` | ні |
| 404 | `UnknownCode` → стан `NoResult`, а не помилка | ні |
| 503, 504, 5xx | `ServiceUnavailable` | так |
| `SocketTimeoutException` | `Timeout` | так |
| `UnknownHostException`, `ConnectException`, `IOException` | `NoConnection` | так |
| помилка розбору JSON | `InvalidResponse` | так |
| решта | `Unknown` | так |
| порожнє поле (без запиту) | `EmptyCode` | ні |

## Історія змін контракту

| Коли | Зміна | Сумісність |
|---|---|---|
| лаб. 2 | початковий контракт `/health`, `/analyze` | немає |
| лаб. 5 | додано `provider` у `/health` | сумісна: клієнт endpoint не викликає |
| лаб. 5 | додано `request_id` у тіло `/analyze` і заголовок `X-Request-ID` | сумісна: Gson ігнорує невідомі поля, DTO оновлено одночасно |
| лаб. 5 | додано статуси 503, 504, 500 з тим самим форматом тіла | сумісна: клієнт мапить 5xx у `ServiceUnavailable` |
| лаб. 6 | додано `source` у тіло `/analyze` | сумісна: невідоме значення мапиться у `DiagnosisSource.UNKNOWN` |
| лаб. 6 | `brand`, `model`, `year` тепер впливають на результат | контракт не змінився, змінилась поведінка |

Додавання `request_id` (лаб. 5) і `source` (лаб. 6) двічі ламало тест
`test_known_code_returns_full_contract`, який перевіряє точний набір полів
відповіді. Це і є призначення такого тесту: зміну контракту видно відразу,
а не після скарги користувача. Обидва рази тест оновлювався свідомо, разом з
DTO на клієнті й цим файлом.
