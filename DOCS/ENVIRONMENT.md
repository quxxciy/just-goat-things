# Just Goat Things — окружение, загрузки и IDE

Проверено: **2026-12-29**. Версии меняются; перед установкой сверяйся со ссылками. Все команды и настройки ниже — для Windows.

> Фактически при подъёме проекта 2026-12-29 шаблон Fabric для 26.3 использовал **Loom 1.20.2** и **Gradle 9.9.4**. Значения Loom 1.17.x / Gradle 9.6.x ниже — исторические ориентиры; актуальные фактические версии и решения — в [TECH_NOTES.md](../TECH_NOTES.md).

## 1. Короткий ответ

- **JDK:** Java 25 (JDK, не JRE). Для 26.3 это обязательно.
- **IDE:** **IntelliJ IDEA** (Community бесплатна и достаточна). Fabric официально рекомендует именно её.
- **Сборка:** Gradle 9.6.x через wrapper, Fabric Loom 1.17.x. Отдельно Gradle ставить не нужно.
- **Minecraft:** 26.3, загрузчик Fabric. Для разработки — 26.3; для ручного теста — Fabric Loader.
- **Fabric API:** `0.170.0+26.3` на момент проверки.
- **Fabric Loader:** `0.20.1` (актуальная stable для 26.3 на момент проверки; на релизе 26.3 была 0.19.5).
- **Язык:** Java. Котлин не нужен.
- **Forge/NeoForge не нужны.**
- **Java 21 не подойдёт** — 26.3 требует Java 25 (class file version 69).

## 2. Что скачать / установить

### Обязательное

| Что | Зачем | Ссылка |
|---|---|---|
| **JDK 25** (Eclipse Temurin 25 LTS или Microsoft Build of OpenJDK 25) | Компиляция и запуск Gradle/Minecraft | <https://adoptium.net/temurin/releases/?version=25> |
| **IntelliJ IDEA Community** (или Ultimate) | IDE, импорт Gradle, запуск `runClient`/`runServer` | <https://www.jetbrains.com/idea/download/> |
| **Git** | Версионирование; клонирование примера, если генератор недоступен | <https://git-scm.com/downloads> |
| **Fabric Template Mod Generator** (веб, не установка) | Сгенерировать проект под 26.3 | <https://fabricmc.net/develop/template/> |
| **Fabric API 0.170.0+26.3** | Зависимость для сборки и ручного теста | <https://github.com/FabricMC/fabric-api/releases> (найти 26.3) |
| **Cloth Config API 26.3.161+fabric** | AutoConfig и экран настроек; обязателен в игре и на сервере | <https://modrinth.com/mod/cloth-config/versions> |

### Для ручного теста вне IDE

| Что | Зачем | Ссылка |
|---|---|---|
| **Minecraft Launcher + установленная 26.3** | Запустить собранный мод в обычном клиенте | <https://www.minecraft.net/download> |
| **Fabric Loader installer** | Поставить Fabric на 26.3 | <https://fabricmc.net/use/installer/> |
| **Fabric API 0.170.0+26.3** | Без API большинство Fabric-модов не работает | <https://github.com/FabricMC/fabric-api/releases> или <https://modrinth.com/mod/fabric-api> |
| **Cloth Config API 26.3.161+fabric** | AutoConfig и экран настроек мода; обязателен | <https://modrinth.com/mod/cloth-config/versions> |
| **Mod Menu 21.0.3+** (клиент) | Кнопка открытия экрана настроек; опционален для механик | <https://modrinth.com/mod/modmenu/versions> |

> Для разработки Minecraft Launcher не обязателен: `runClient` из Gradle поднимает dev-клиент. Но для проверки собранного jar в обычной игре лаунчер и Fabric Loader нужны.

### Опционально

| Что | Зачем | Ссылка |
|---|---|---|
| **Minecraft Development plugin** для IntelliJ | Подсветка `fabric.mod.json`, миксинов, доступа к Minecraft-классам | <https://plugins.jetbrains.com/plugin/8327-minecraft-development> |
| **Blockbench** | Текстуры/модели блоков и предметов, если понадобятся | <https://www.blockbench.net/> |
| **Aseprite / Piskel** | Пиксель-арт для соли/солёной пшеницы | <https://www.aseprite.org/> / <https://www.piskelapp.com/> |
| **GitHub Desktop** | Если Git через консоль неудобен | <https://desktop.github.com/> |
| **Fabric 26.3 blog** | Изменения API/сборки для 26.3 | <https://fabricmc.net/2026/09/15/263.html> |
| **Fabric docs 26.3** | Актуальная документация; старые примеры 1.21 не подходят | <https://docs.fabricmc.net/26.3/develop/getting-started/setting-up> |

## 3. Чего НЕ надо

- **Не устанавливать Gradle вручную** — в проекте будет wrapper; он скачает 9.6.x сам.
- **Не ставить Fabric Loom вручную** — это Gradle-плагин в проекте.
- **Не скачивать Fabric API отдельно для компиляции**, если он уже подключён как зависимость; отдельный jar нужен для ручного теста и для проверки версии.
- **Не использовать JDK 21 / Java 8 / JRE**.
- **Не использовать Forge/NeoForge-шаблоны и туториалы**.
- **Не ставить Python/Node.js** — они для этого проекта не нужны.
- **Не брать примеры кода от 1.21** без сверки: в 26.3 переехали configured features, изменились многие API, Java 25.

## 4. Выбор IDE

### IntelliJ IDEA (рекомендуется)

Почему:

- Fabric в документации 26.3 рекомендует IntelliJ IDEA (VS Code — как альтернатива).
- Нормальный импорт Gradle/Loom, запуск `runClient`/`runServer` из IDE.
- Есть Minecraft Development plugin.
- Community бесплатна для Java; Ultimate нужна только для дополнительных функций (Spring/DB/веб — здесь не нужны).

### VS Code

Fabric поддерживает VS Code, но для Fabric-мода это менее удобно: больше ручной настройки Gradle/Loom и отладки. Если уже есть VS Code и не хочется ставить IDEA — можно, но для этого проекта рекомендация — IntelliJ IDEA.

## 5. Версии на 2026-12-29

| Компонент | Версия | Где смотреть |
|---|---|---|
| Minecraft | 26.3 | профиль в лаунчере / шаблон |
| Java | 25 | Fabric docs 26.3 |
| Fabric Loader | 0.20.1 (stable) | <https://meta.fabricmc.net/v2/versions/loader/26.3> |
| Fabric API | 0.170.0+26.3 | <https://github.com/FabricMC/fabric-api/releases> |
| Cloth Config API | 26.3.161+fabric | <https://modrinth.com/mod/cloth-config/versions> |
| Mod Menu | 21.0.3 (клиент, опционален) | <https://modrinth.com/mod/modmenu/versions> |
| Fabric Loom | 1.17.x | шаблон / <https://fabricmc.net/2026/09/15/263.html> |
| Gradle | 9.6.x (wrapper) | шаблон |
| IDE | IntelliJ IDEA (Community) | <https://www.jetbrains.com/idea/download/> |

На момент релиза 26.3 Fabric писал про Loader 0.19.5, но сейчас stable в meta — 0.20.1. Для проекта ориентироваться на **актуальную stable-версию 26.3** и на шаблон, который сам подставит совместимые версии. Не пинить старый Loader только из-за сентябрьского блога.

## 6. Порядок настройки

1. Установить **JDK 25** (Temurin 25 LTS — предлагаемый вариант). Проверить:
   ```powershell
   java -version
   ```
   Должно быть `25.x`. Если открывается Java 21/17 — поправить `JAVA_HOME` и PATH.
2. Установить **IntelliJ IDEA Community**.
3. Установить **Git** (и, при желании, GitHub Desktop).
4. Сгенерировать проект:
   - открыть <https://fabricmc.net/develop/template/>;
   - поля:
     - Mod Name: `Just Goat Things`
     - Mod ID: `justgoatthings`
     - Package: `com.justgoatthings` (можно поменять до генерации; потом сложнее)
     - Minecraft Version: `26.3`
     - Loader: Fabric
     - Language: Java
     - Advanced Options: включить Data Generation (пригодится для тегов/рецептов/фич);
   - нажать Generate и скачать zip.
5. Распаковать zip. Внутри будет папка проекта; **её содержимое** скопировать в корень репозитория `H:\repos\Java\Fabric\26.3\Just Goat Things\` рядом с `README.md`, `SPEC.md`, `ROADMAP.md`, `ENVIRONMENT.md`. Не удалять эти документы.
6. Открыть корень проекта в IntelliJ IDEA.
7. Дождаться импорта Gradle. Если появится предложение «Import Gradle Project» — согласиться.
8. Настроить JDK:
   - `File → Project Structure → Project → SDK` = JDK 25;
   - `Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JVM` = JDK 25;
   - при необходимости `File → Invalidate Caches` и перезапуск.
9. Проверить сборку и запуск:
   ```powershell
   .\gradlew.bat build
   .\gradlew.bat runClient
   ```
   Для сервера — `.\gradlew.bat runServer`.
10. Проверить, что в `gradle.properties`/`build.gradle`:
    - Minecraft 26.3;
    - Fabric Loader совместим с 26.3 (например, 0.20.1);
    - Fabric API `0.170.0+26.3`;
    - Loom 1.17.x, Gradle wrapper 9.6.x;
    - mod id `justgoatthings`.
11. Добавить/проверить зависимость Fabric API. Если шаблон её не подключил — добавить в `build.gradle` (например, `modImplementation "net.fabricmc.fabric-api:fabric-api:0.170.0+26.3"`), но версию брать из актуального релиза.
12. Для ручного теста: собрать `.\gradlew.bat build`, взять jar из `build/libs`, установить Fabric Loader 0.20.1 для 26.3, положить jar мода и Fabric API в `mods`.
13. Открыть отдельный новый мир для проверки worldgen (старые чанки не получат новые жилы).

## 7. Важные предупреждения

- **Путь с пробелами.** Текущий путь `H:\repos\Java\Fabric\26.3\Just Goat Things` содержит пробелы; Fabric docs рекомендуют пути без пробелов и не в OneDrive. Обычно Loom это переваривает, но если Gradle/скрипты начнут ломаться — перенести проект в `C:\Projects\JustGoatThings` (с сохранением `.md`).
- **Java 25 обязательна.** Ошибка `UnsupportedClassVersionError ... class file version 69` означает, что запущена Java 21 или ниже.
- **Не использовать старые туториалы.** В 26.3 другой API worldgen, удалены/изменены несколько Fabric API, собственные фичи и код нужно писать по актуальной документации.
- **Minecraft Development plugin** может не успевать за 26.3; он удобен, но не обязателен и не должен быть единственным источником истины по API.
- **Не коммитить** `run/`, `build/`, `.gradle/`, локальные миры и jar-ы модов (добавить в `.gitignore`).
- **Автор** — `quxxciy`. **Лицензия** — MIT (`LICENSE`).

## 8. Полезные ссылки

- Fabric Docs 26.3, настройка: <https://docs.fabricmc.net/26.3/develop/getting-started/setting-up>
- Fabric Docs 26.3, создание проекта: <https://docs.fabricmc.net/26.3/develop/getting-started/creating-a-project>
- Fabric Template Mod Generator: <https://fabricmc.net/develop/template/>
- Fabric for Minecraft 26.3: <https://fabricmc.net/2026/09/15/263.html>
- Fabric API releases: <https://github.com/FabricMC/fabric-api/releases>
- Fabric API на Modrinth: <https://modrinth.com/mod/fabric-api>
- Fabric Loader versions for 26.3: <https://meta.fabricmc.net/v2/versions/loader/26.3>
- Fabric Loader installer: <https://fabricmc.net/use/installer/>
- Minecraft Launcher: <https://www.minecraft.net/download>
- JDK 25 (Temurin): <https://adoptium.net/temurin/releases/?version=25>
- IntelliJ IDEA: <https://www.jetbrains.com/idea/download/>
- Minecraft Development plugin: <https://plugins.jetbrains.com/plugin/8327-minecraft-development>
- Blockbench: <https://www.blockbench.net/>
- Git: <https://git-scm.com/downloads>
