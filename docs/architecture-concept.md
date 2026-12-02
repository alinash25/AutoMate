# Архітектура після доробки (лабораторні роботи 3-7)

Документ описує структуру коду після розвитку MVP до повної концепції з
лабораторної роботи 1. Попередній стан описано в `architecture.md` (лаб. 2–6);
цей файл додає чотири нові функціональні модулі й нижню навігацію.

Backend і AI-компонент **не змінювались**: уся робота цієї ітерації
відбувається в мобільному застосунку, що відповідає рамкам завдання
(«нова велика функція не вимагається; розвиток у межах наявного проєкту»).

## Карта застосунку

```
AutoMateApp (нижня навігація, 5 розділів)
├── Діагностика   feature/diagnostics/   — наявний сценарій OBD-II + AI
├── Гараж         feature/garage/        — НОВЕ: автомобілі користувача
├── Обслуговування feature/maintenance/  — НОВЕ: роботи ТО і нагадування
├── Витрати       feature/expenses/      — НОВЕ: витрати і витрата пального
└── Допомога      feature/assistance/    — НОВЕ: сервіси й екстрені номери
```

## Пошарова структура нових модулів

Кожен модуль повторює перевірену в лаб. 5 схему `presentation / domain / data`:

```
feature/<module>/
├── domain/
│   ├── model/      — чисті моделі (Vehicle, MaintenanceRecord, Expense, …)
│   └── usecase/    — бізнес-логіка без Android (розрахунки, валідація)
├── data/
│   ├── <Module>Repository.kt   — міст між Room і доменом, маппінг сутностей
│   └── (для гаража) ActiveVehicleStore — вибір активного авто в SharedPreferences
└── presentation/
    ├── <Module>ViewModel.kt    — стан екрана, StateFlow
    ├── <Module>Screen.kt       — список і аналітика
    └── <Module>FormScreen.kt   — форма додавання
```

Жоден `domain` не імпортує Room, Retrofit чи Compose — перевіряється тим, що
юніт-тести use case виконуються на JVM без емулятора.

## Дані (Room, схема версії 2)

```
vehicles (1) ──< maintenance_records   (CASCADE)
vehicles (1) ──< expenses              (CASCADE)
vehicles (1) ──? diagnostic_records.vehicle_id  (SET NULL вручну при видаленні)
assistance_contacts  (незалежна таблиця власних сервісів)
```

- `maintenance_records` і `expenses` видаляються каскадом разом з авто:
  вони не мають сенсу без нього.
- `diagnostic_records` при видаленні авто **не видаляються**, лише втрачають
  `vehicle_id`: факт діагностики лишається в історії (ADR-35).
- Міграція 1→2 додає таблиці `expenses`, `assistance_contacts` і колонки
  `vehicle`, `vehicle_id` в історії, не чіпаючи наявні записи. Перевіряється `MigrationTest`.

## Ключові доменні рішення

| Логіка | Файл | Суть |
|---|---|---|
| Витрата пального | `CalculateFuelConsumptionUseCase` | метод повних заправок (full-to-full): літри другої заправки × 100 / Δкм між двома повними баками |
| Нагадування ТО | `ComputeServiceRemindersUseCase` | статус за найгіршим з обмежень (пробіг і час); «немає даних» для роботи без історії |
| Зведення витрат | `SummarizeExpensesUseCase` | сума за період, частки категорій, вартість км |
| Валідація авто | `validateVehicleInput` | межі року, пробігу, обʼєму бака; у домені, щоб ділитися між формою і тестами |

## Інтеграція гаража з діагностикою

`DiagnosticsViewModel` отримав дві **необовʼязкові** залежності
(`VehicleRepository?`, `ActiveVehicleStore?`). Коли в гаражі вибране авто, його
марка, модель і рік автоматично підставляються в запит до AI. Значення за
замовчуванням `null` зберігають старий конструктор, тому 65 наявних юніт-тестів
діагностики лишаються без змін.

## Нижня навігація і ViewModel

`AutoMateApp` тримає `Scaffold` з `NavigationBar`. Форма й список кожної фічі
ділять один `ViewModel`: форма дістає той самий екземпляр через backstack entry
кореневого екрана вкладки, тому стан форми переживає поворот екрана. Нижня
панель ховається на екранах форм і деталей.

## Межі й сумісність

- Динамічний колір Android 12+ вимкнено свідомо: колір несе зміст
  (severity, статус ТО), і кольори шпалер зламали б сигнал (ADR-32).
- DI лишається ручним через `AppContainer`, без Hilt (узгоджено в лаб. 5).
- Збірка з каталогу з не-ASCII шляхом виконується через `scripts/build.sh`
  (ASCII-копія під `$TMPDIR`), бо AGP блокує кириличні шляхи (ADR-31).

## Репозиторії за інтерфейсами (збережено з лаб. 5)

`VehicleRepository`, `ActiveVehicleStore`, `MaintenanceRepository` і
`ExpenseRepository` лежать у `domain/repository` кожного модуля як інтерфейси;
реалізації над Room і SharedPreferences (`RoomVehicleRepository`,
`SharedPrefsActiveVehicleStore`, `RoomMaintenanceRepository`,
`RoomExpenseRepository`) створює лише `AppContainer`. Тому `GarageViewModel` і
логіку гаража перевіряють JVM-тести на fake DAO (`RoomVehicleRepositoryTest`,
`GarageViewModelTest`). Довідник допомоги лишився конкретним класом: його
логіка (нормалізація номера, вбудований перелік) статична і не має зовнішньої
залежності, яку варто підміняти.
