# Производство игровых трейлеров — структурная модель и автоматизация

Практическая работа: разработка структурной модели организации производственного
процесса создания игровых трейлеров (IDEF0, ветка A0, 5 этапов A1–A5) и её
программная реализация на двух языках:

- **Java (ООП)** — доменное ядро: сущности, инварианты, политики, state machine этапов.
- **Python (процедурная автоматизация)** — валидация входных пакетов, расчёт покрытия
  сцен, проверка платформенных спецификаций, quality gates, оркестрация вызовов Java.

Цель работы — формализовать этапы, роли, входные/выходные данные, зависимости и
критерии качества, а на их основе повысить предсказуемость и воспроизводимость
процесса для студий без собственной развитой продакшен-инфраструктуры.

Автор работы: Герасимович Ольга Сергеевна, группа ИКБО-24-24, МИРЭА.

---

## Содержание

1. [Структура репозитория](#структура-репозитория)
2. [Требования](#требования)
3. [Сборка Java-ядра](#сборка-java-ядра)
4. [Запуск CLI](#запуск-cli)
5. [Python-слой](#python-слой)
6. [Тесты](#тесты)
7. [Контракт Python ↔ Java](#контракт-python--java)
8. [Модель процесса (IDEF0)](#модель-процесса-idef0)
9. [Ограничения и дальнейшее развитие](#ограничения-и-дальнейшее-развитие)
10. [Лицензия и авторство](#лицензия-и-авторство)

---

## Структура репозитория

```
trailer_automation/
├── README.md
├── java/                                  # ООП-ядро
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/trailer/core/
│       │   ├── domain/                    # сущности, value objects, enum'ы
│       │   ├── policy/                    # политики: эмбарго, спеки, quality gates
│       │   ├── state/                     # state machine этапов A1–A5
│       │   ├── service/                   # TrailerService (фасад)
│       │   ├── repository/                # Repository<T>, InMemoryRepository
│       │   ├── api/                       # DTO (records) для Python-контракта
│       │   └── cli/                       # Main — CLI-точка входа
│       └── test/java/com/trailer/core/    # JUnit 5
│           ├── domain/
│           ├── policy/
│           └── state/
├── python/                                # процедурный слой
│   ├── trailer_automation/
│   │   ├── models.py                      # dataclasses (зеркало домена)
│   │   ├── brief_validator.py             # Алгоритм 1
│   │   ├── embargo_checker.py             # Алгоритм 2
│   │   ├── coverage_calc.py               # Алгоритм 3
│   │   ├── platform_spec.py               # Алгоритм 5
│   │   ├── quality_gates.py               # Алгоритм 6
│   │   ├── java_bridge.py                 # мост Python → Java (CLI + REST)
│   │   └── orchestrator.py                # связка этапов
│   └── tests/                             # pytest
├── integration/
│   └── test_a1_to_a5.py                   # сквозной тест Python ↔ Java
└── docs/                                  # IDEF0, диаграммы, отчёт
```

**Ключевая идея раскладки:** `java/` и `python/` — симметричные подпроекты со
своими системами сборки; их связывает DTO-контракт и один мост
(`python/trailer_automation/java_bridge.py`). Это позволяет независимо собирать,
тестировать и версионировать оба слоя.

---

## Требования

| Компонент | Версия | Назначение |
|---|---|---|
| JDK | 17+ | Java-ядро (records требуют ≥ 16) |
| Maven | 3.8+ | сборка Java |
| Python | 3.10+ | процедурный слой |
| pytest | 7+ | тесты Python |
| requests | опционально | REST-режим моста |

Проверка:

```bash
java -version      # должно быть 17.x
mvn -version       # Java version: 17.x
python3 --version  # 3.10+
pytest --version
```

> Если `mvn -version` показывает JDK ниже 17 — установите JDK 17 и задайте
> `JAVA_HOME` (см. раздел «Сборка Java-ядра»).

---

## Сборка Java-ядра

```bash
cd java
mvn clean test        # компиляция + 58 JUnit-тестов
mvn package           # сборка executable-jar
```

Артефакт: `java/target/trailer-core.jar` (fat-jar, `Main-Class` =
`com.trailer.core.cli.Main`).

### Если Maven ругается на версию JDK

```
Fatal error compiling: error: release version 17 not supported
```

Установите JDK 17 и переключите:

```bash
# Ubuntu/Debian (WSL)
sudo apt install -y openjdk-17-jdk
sudo update-alternatives --config java
sudo update-alternatives --config javac

export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH
mvn -version
```

---

## Запуск CLI

```bash
cd java
java -jar target/trailer-core.jar --help
```

### Команды

| Команда | Назначение |
|---|---|
| `demo` | Полный сценарий A1→A5 на in-memory данных |
| `embargo-check --input <file>` | Применить `DefaultEmbargoPolicy` |
| `platform-check --input <file>` | Применить `DefaultPlatformSpecPolicy` |
| `transition --input <file>` | Применить `StageStateMachine.transition` |

### Пример: `demo`

```bash
java -jar target/trailer-core.jar demo
```

Ожидаемый вывод (сокращённо):

```
=== Demo: A1 -> A5 ===
  A1 -> A2 allowed=true reasons=[]
  A2 -> A3 allowed=true reasons=[]
  A3 -> A4 allowed=true reasons=[]
  A4 -> A5 allowed=true reasons=[]
  delivery[steam] valid=true errors=[]
  delivery[youtube] valid=true errors=[]
  embargo allowed=true reasons=[]
--- Transition history ---
  A1 -> A2 [APPROVE] by producer (PRODUCER)
  A2 -> A3 [APPROVE] by director (DIRECTOR)
  A3 -> A4 [APPROVE] by editor (EDITOR)
  A4 -> A5 [APPROVE] by marketing (MARKETER)
Current stage: A5
Project status: ON_REVIEW
```

### Пример: `embargo-check`

`embargo.json`:

```json
{
  "assetIds": ["asset-1", "asset-2"],
  "platform": "youtube",
  "date": "2026-12-24T00:00:00Z"
}
```

```bash
java -jar target/trailer-core.jar embargo-check --input embargo.json
# {"allowed":true,"reasons":[]}
```

### Пример: `platform-check`

`platform.json`:

```json
{
  "projectId": "p1",
  "versionId": "v1",
  "kind": "FINAL",
  "specs": {
    "width": 1920, "height": 1080, "fps": 60,
    "codec": "h264", "bitrate": 8000,
    "duration": 60.0, "file_size": 50
  },
  "platformSpec": {
    "platform": "youtube",
    "maxDuration": 120.0,
    "resolution": {"width": 1920, "height": 1080},
    "aspectRatio": "16:9",
    "fps": 60,
    "codec": "h264",
    "maxBitrate": 10000,
    "maxFileSize": 200
  }
}
```

```bash
java -jar target/trailer-core.jar platform-check --input platform.json
# {"allowed":true,"reasons":[]}
```

### Пример: `transition`

`transition.json`:

```json
{
  "currentStage": "A1",
  "toStage": "A2",
  "actorId": "producer-1",
  "actorRole": "PRODUCER",
  "comment": "brief approved"
}
```

```bash
java -jar target/trailer-core.jar transition --input transition.json
# {"allowed":false,"reasons":["Brief is missing"],"newStage":"A1"}
```

> CLI-режим `transition` создаёт пустой проект — поэтому A1→A2 падает на
> `exitCriteria` (`Brief is missing`). Это демонстрация отказа, а не баг.
> Успешный переход A1→A5 показывает команда `demo`.

---

## Python-слой

### Установка зависимостей

```bash
cd python
pip install pytest requests   # requests — только для REST-режима
```

Пакет `trailer_automation` импортируется через `sys.path` (см.
`python/tests/conftest.py`), установка через `pip install -e .` не обязательна.

### Модули

| Модуль | Назначение | Соответствие IDEF0 |
|---|---|---|
| `models.py` | dataclasses — зеркало домена | — |
| `brief_validator.py` | валидация брифа и входного пакета | A1 |
| `embargo_checker.py` | проверка эмбарго/NDA | A1, A5 |
| `coverage_calc.py` | расчёт покрытия сцен черновиком | A3 |
| `platform_spec.py` | проверка платформенных спецификаций | A5 |
| `quality_gates.py` | оценка качества на контрольных точках | A4 |
| `java_bridge.py` | мост к Java-ядру (CLI / REST) | сквозной |
| `orchestrator.py` | связка этапов | сквозной |

### Использование `JavaBridge`

```python
from trailer_automation.java_bridge import make_bridge

bridge = make_bridge(mode="cli")   # или mode="rest", rest_base_url="http://localhost:8080"

# 1. Эмбарго
res = bridge.embargo_check(["asset-1"], "youtube", "2026-12-24T00:00:00Z")
# {"allowed": True, "reasons": []}

# 2. Платформенные спецификации
res = bridge.platform_check(version_dict, platform_spec_dict)

# 3. Переход этапа
res = bridge.transition("A1", "A2", "producer-1", "PRODUCER", "brief approved")

# 4. Полный demo
print(bridge.demo())
```

`JavaBridge` ищет jar по пути `java/target/trailer-core.jar` относительно корня
репозитория; путь можно переопределить через `BridgeConfig.jar_path` или
`make_bridge(jar_path=...)`.

---

## Тесты

### Java (JUnit 5)

```bash
cd java
mvn -q clean test
```

Ожидаемо: `Tests run: 58, Failures: 0, Errors: 0, Skipped: 0`.

Покрытие:
- `domain/` — инварианты `TrailerProject`, полиморфная `isReadyForUse` для
  `GameplayAsset`/`VfxAsset`/`SfxAsset`, активность `ContentRestriction`;
- `policy/` — `DefaultEmbargoPolicy`, `DefaultPlatformSpecPolicy`,
  `DefaultQualityGatePolicy`;
- `state/` — `StageStateMachine` (последовательность, роль, exit/entry,
  идемпотентность, REJECT, дубли), `StageA1..A5Handler`.

### Python (pytest)

```bash
cd python
pytest -v
```

Ожидаемо: `38 passed, 1 skipped` (skip — `test_contracts_are_valid_json`, если
директория `contracts/` ещё не создана).

Покрытие:
- `test_brief_validator.py` — 6 сценариев валидации;
- `test_embargo_checker.py` — 6 сценариев эмбарго;
- `test_coverage_calc.py` — 4 сценария покрытия;
- `test_platform_spec.py` — 8 сценариев;
- `test_quality_gates.py` — 7 сценариев;
- `test_java_bridge.py` — 8 сценариев моста.

### Интеграция Python ↔ Java

```bash
cd python
pytest -v ../integration/test_a1_to_a5.py
```

Требует собранный `java/target/trailer-core.jar`. Сквозной сценарий:
`demo` (A1→A5), эмбарго, платформенные спецификации, переходы. REST-тесты
автоматически пропускаются, если сервис не запущен.

---

## Контракт Python ↔ Java

Граница проведена по **данным** (DTO), а не по логике. Java-сторона — records в
`com.trailer.core.api`, Python-сторона — словари, сериализуемые в JSON.

| Команда CLI | DTO (Java) | Назначение |
|---|---|---|
| `embargo-check` | `EmbargoCheckRequest` / `EmbargoCheckResponse` | проверка эмбарго |
| `platform-check` | `DeliveryBuildResponse`-совместимый | проверка спецификаций |
| `transition` | `TransitionRequest` | переход этапа |

Формат JSON-запросов — см. примеры в разделе «Запуск CLI». Схемы
(`contracts/*.schema.json`) — задел на формальную валидацию контракта.

**Режимы моста:**

| Режим | Как работает | Когда использовать |
|---|---|---|
| `cli` (по умолчанию) | `java -jar trailer-core.jar <cmd> --input <json>` | учебный проект, CI без сервера |
| `rest` | HTTP к Spring Boot сервису | продакшен, несколько клиентов |

REST-режим требует реализации `TrailerController` (см. «Дальнейшее развитие»);
сейчас `rest`-тесты пропускаются.

---

## Модель процесса (IDEF0)

Ветка A0 «Производство игровых трейлеров» — 5 блоков:

| Блок | Название | Вход | Выход |
|---|---|---|---|
| A1 | Сформировать концепцию и сценарий | Бриф, Ассеты игры | Сценарий |
| A2 | Подготовить материал | Сценарий, Ассеты, Музыка/SFX | Запись геймплея, Прочие материалы |
| A3 | Смонтировать и собрать черновик | Материалы, Скрипты | Черновик трейлера |
| A4 | Доработать и финализировать | Черновик | Финальная версия, Отчёт о работах |
| A5 | Опубликовать и измерить эффективность | Финальная версия, Отчёт | Готовый трейлер, Материалы для публикации, Отчёт о KPI |

Управление: методология работы, стандарты качества, план релизов.
Механизмы: продюсер, режиссёр, маркетолог, монтажёр, VFX-художник,
звукорежиссёр, ПО, инфраструктура.

Соответствие коду:
- `StageA1Handler … StageA5Handler` — критерии входа/выхода этапов;
- `StageStateMachine` — переходы A1→A5 с проверкой exit/entry criteria;
- `RoleMatrix` — кто имеет право инициировать переход;
- `DefaultEmbargoPolicy`, `DefaultPlatformSpecPolicy`,
  `DefaultQualityGatePolicy` — политики этапов A1/A4/A5.

---

## Ограничения и дальнейшее развитие

### Известные ограничения

1. **In-memory репозитории.** `InMemoryRepository<T>`,
   `InMemoryStageTransitionRepository` — данные не сохраняются между запусками.
   Заменяются на JPA-репозитории без изменения домена (инверсия зависимостей).
2. **REST-режим не реализован на Java-стороне.** `TrailerController` и
   Spring Boot-зависимости отсутствуют; `java_bridge.py` в режиме `rest`
   рассчитан на будущий сервис. Основной режим — CLI.
3. **CLI `transition` работает на пустом проекте.** Успешный переход A1→A5
   демонстрируется командой `demo`; для CLI-переходов с реальными данными нужен
   `--project-file` или REST-хранилище.
4. **Направление сравнения в критериях качества** зашито в
   `DefaultQualityGatePolicy` (`duration`/`file_size` — «не больше», остальные —
   «не меньше»). В продакшене выносится в поле `direction` у `QualityCriterion`.
5. **Нет CI и lock-файлов зависимостей.** Сборка воспроизводима по версиям в
   `pom.xml`, но автоматическая проверка на каждом коммите не настроена.
6. **`contracts/` не создан.** JSON Schema для DTO — задел; тест
   `test_contracts_are_valid_json` пропускается.
7. **Кейс (Задача 7)** — синтетический `demo` в коде, а не воспроизводимый
   `fixtures/case.json`.

### Дальнейшее развитие

- **CI** (`.github/workflows/ci.yml`): `mvn test` + `pytest` + integration.
- **JSON Schema** в `contracts/` и валидация контрактов в CI.
- **`TrailerController`** + Spring Boot для REST-режима.
- **JPA-репозитории** вместо in-memory.
- **`Direction`** в `QualityCriterion` (AT_LEAST / AT_MOST).
- **`picocli`** для CLI вместо монолитного `Main`.
- **Кейс** `fixtures/case.json` + прогон с метриками (время этапов, число
  отказов, покрытие).
- **Маршруты по типам трейлеров** (`TrailerType` → последовательность этапов):
  например, `TEASER` может не требовать A2.
- **Логирование** (`slf4j` + `logback` в Java, `logging` в Python) вместо
  `System.out`.
- **Метрики покрытия** (`pytest --cov`, `mvn jacoco:report`).

---

## Лицензия и авторство

Учебный проект. Автор — Герасимович Ольга Сергеевна, группа ИКБО-24-24, МИРЭА. Свободное использование в
образовательных целях.