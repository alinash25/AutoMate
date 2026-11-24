"""Прогін контрольного набору прикладів через запущений backend.

Запуск (backend має бути піднятий):

    python scripts/evaluate.py                       # усі приклади
    python scripts/evaluate.py --url http://localhost:8000
    python scripts/evaluate.py --repeat 3            # по 3 прогони на приклад

Скрипт друкує таблицю у Markdown; її можна вставити у docs/evaluation.md
або у звіт. Фактичні результати бере з реального сервера: нічого не вигадує.
"""

from __future__ import annotations

import argparse
import json
import time
import urllib.error
import urllib.request

# Контрольний набір: 6 типових, 2 граничних, 2 некоректних приклади
# + 5 прикладів попередньої функції (регресія).
CASES: list[dict] = [
    # --- типові ---
    {"id": "A-01", "kind": "типовий", "code": "P0301", "vehicle": {}},
    {"id": "A-02", "kind": "типовий", "code": "P0300", "vehicle": {}},
    {"id": "A-03", "kind": "типовий", "code": "P0171",
     "vehicle": {"brand": "Skoda", "model": "Octavia", "year": 2014}},
    {"id": "A-04", "kind": "типовий", "code": "P0420",
     "vehicle": {"brand": "Toyota", "model": "Corolla", "year": 2008}},
    {"id": "A-05", "kind": "типовий", "code": "P0128", "vehicle": {}},
    {"id": "A-06", "kind": "типовий", "code": "P0455",
     "vehicle": {"brand": "Volkswagen", "model": "Passat", "year": 2011}},
    # --- граничні ---
    {"id": "A-07", "kind": "граничний", "code": "U0100", "vehicle": {}},
    {"id": "A-08", "kind": "граничний", "code": "P0133",
     "vehicle": {"brand": "Renault", "model": "Megane", "year": 2006}},
    # --- некоректні (не входять до метрики правильності) ---
    {"id": "A-09", "kind": "некоректний", "code": "X1234", "vehicle": {}},
    {"id": "A-10", "kind": "некоректний", "code": "", "vehicle": {}},
    # --- регресія попередньої функції (довідник) ---
    {"id": "R-01", "kind": "регресія", "code": "P0301", "vehicle": {}},
    {"id": "R-02", "kind": "регресія", "code": "p0128", "vehicle": {}},
    {"id": "R-03", "kind": "регресія", "code": "P0455", "vehicle": {}},
    {"id": "R-04", "kind": "регресія", "code": "P0350", "vehicle": {}},
    {"id": "R-05", "kind": "регресія", "code": "B1234", "vehicle": {}},
]


def call(url: str, code: str, vehicle: dict, timeout: float) -> tuple[int, dict, float]:
    payload = json.dumps({"code": code, **vehicle}).encode("utf-8")
    request = urllib.request.Request(
        f"{url.rstrip('/')}/analyze",
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    started = time.perf_counter()
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            body = json.loads(response.read().decode("utf-8"))
            status = response.status
    except urllib.error.HTTPError as error:
        body = json.loads(error.read().decode("utf-8") or "{}")
        status = error.code
    except Exception as error:  # noqa: BLE001
        body = {"detail": f"{type(error).__name__}: {error}"}
        status = 0
    elapsed = time.perf_counter() - started
    return status, body, elapsed


def short(body: dict, status: int) -> str:
    if status == 200:
        severity = body.get("severity", "?")
        source = body.get("source", "?")
        problem = (body.get("problem") or "").replace("|", "/")
        if len(problem) > 70:
            problem = problem[:67] + "..."
        return f"{problem} (severity={severity}, source={source})"
    return f"HTTP {status}: {body.get('detail', '')}"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://localhost:8000")
    parser.add_argument("--repeat", type=int, default=1,
                        help="скільки разів прогнати кожен приклад (для генеративної моделі 2-3)")
    parser.add_argument("--timeout", type=float, default=30.0)
    args = parser.parse_args()

    try:
        with urllib.request.urlopen(f"{args.url.rstrip('/')}/health", timeout=5) as response:
            health = json.loads(response.read().decode("utf-8"))
        print(f"Провайдер: {health.get('provider')}\n")
    except Exception as error:  # noqa: BLE001
        print(f"Backend недоступний за адресою {args.url}: {error}")
        return

    print("| № | Тип | Вхід | Фактичний результат | Час, с |")
    print("|---|---|---|---|---|")

    for case in CASES:
        vehicle_text = " ".join(str(v) for v in case["vehicle"].values()) or "ні"
        for attempt in range(1, args.repeat + 1):
            status, body, elapsed = call(args.url, case["code"], case["vehicle"], args.timeout)
            case_id = case["id"] if args.repeat == 1 else f"{case['id']}.{attempt}"
            code_text = case["code"] or "(порожньо)"
            print(
                f"| {case_id} | {case['kind']} | `{code_text}`, {vehicle_text} "
                f"| {short(body, status)} | {elapsed:.2f} |"
            )


if __name__ == "__main__":
    main()
