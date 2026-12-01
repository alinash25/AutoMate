# Архітектура

Документ описує фактичну структуру коду після лабораторної роботи 3,
а не концепцію з лабораторної роботи 1.

## Компоненти

```
┌─────────────────────────── Android (Kotlin, Compose) ──────────────────────────┐
│                                                                                │
│  MainActivity.kt                                                               │
│    AutoMateScreen()        - поле введення, кнопка, стани UI, картка результату │
│    HistorySection()        - секція «Останні запити»                           │
│    HistoryRow()            - рядок історії                                     │
│                                                                                │
│  VehicleSection.kt                                                             │
│    VehicleSection()        - блок «Мій автомобіль»: підпис або форма           │
│                                                                                │
│  data/SessionHistoryStore.kt                                                   │
│    object SessionHistoryStore - історія в пам'яті, StateFlow<List<SessionRecord>> │
│  data/VehicleStore.kt                                                          │
│    VehicleInfo, VehicleRules - модель авто і перевірка форми                   │
│    object VehicleStore      - поточне авто, StateFlow<VehicleInfo?>            │
│                                                                                │
│  network/ApiService.kt                                                         │
│    AnalyzeRequest / AnalyzeResponse - моделі JSON                              │
│    ApiService               - інтерфейс Retrofit                               │
│    RetrofitClient           - object з BASE_URL і лінивою ініціалізацією        │
│                                                                                │
│  ui/theme/                  - тема Material 3                                  │
└────────────────────────────────────┬───────────────────────────────────────────┘
                                     │ HTTP POST /analyze (JSON)
                                     ▼
┌──────────────────────────── Backend (Python, FastAPI) ─────────────────────────┐
│  main.py                                                                       │
│    app = FastAPI(...)                                                          │
│    GET  /health             - перевірка доступності                            │
│    POST /analyze            - валідація коду + виклик компонента               │
│    AnalyzeRequest / AnalyzeResponse - моделі Pydantic                          │
│                                                                                │
│  ai_service.py                                                                 │
│    analyze_error(code)      - довідник, далі евристика                         │
│    KNOWN_ERRORS             - 6 описаних кодів                                 │
│    _analyze_by_structure()  - розбір за літерою підсистеми та групою           │
└────────────────────────────────────────────────────────────────────────────────┘
```

## Потік даних

1. `AutoMateScreen` зберігає введений код у локальному стані (`remember`).
2. Натискання кнопки запускає корутину в `rememberCoroutineScope()`.
3. Корутина викликає `RetrofitClient.api.analyze(AnalyzeRequest(code, brand, model, year))`;
   марка, модель і рік беруться з `VehicleStore`, якщо користувач зберіг авто.
4. Retrofit серіалізує запит у JSON, Gson розбирає відповідь у `AnalyzeResponse`.
5. `AutoMateScreen` формує з `AnalyzeResponse` один рядок `result` для показу.
6. Той самий рядок разом з кодом, описом і серйозністю передається у
   `SessionHistoryStore.add(...)`.
7. `SessionHistoryStore` публікує новий список через `StateFlow`; секція історії
   перемальовується автоматично завдяки `collectAsState()`.

## Межі відповідальності (фактичні)

| Компонент | Відповідальність | Відоме змішування |
|---|---|---|
| `AutoMateScreen` | UI, стан екрана, виклик API, форматування результату | виконує роботу трьох шарів одночасно |
| `SessionHistoryStore` | зберігання історії в пам'яті | немає |
| `RetrofitClient` | створення HTTP-клієнта | BASE_URL захардкоджено в коді |
| `main.py` | HTTP-шар, валідація | містить і моделі, і логіку обробки помилок |
| `ai_service.py` | інтелектуальна обробка коду | немає |

Змішування відповідальності в `AutoMateScreen` і `main.py` є усвідомленим технічним
боргом MVP; він розбирається в лабораторній роботі 5.

## Адресація backend

| Середовище | Base URL |
|---|---|
| Емулятор Android | `http://10.0.2.2:8000/` |
| Фізичний пристрій | `http://<IP хост-машини>:8000/` |

`10.0.2.2` це адреса, за якою емулятор бачить `localhost` хост-машини.
Для HTTP без TLS у манифесті встановлено `android:usesCleartextTraffic="true"`.
