# Инструкция для ИИ-агента: модель козы и Fresh Animations / EMF

> **Это служебная инструкция для ИИ-агента, а не для владельца.** Владелец её не читает и не обязан понимать. Задача документа — чтобы новый агент не заставлял владельца заново объяснять, как устроена совместимость модели козы с Fresh Animations и EMF.
>
> Модель **игрока** и Fresh Animations Player Extension описаны отдельно: [FA_PLAYER_COMPAT_AI.md](FA_PLAYER_COMPAT_AI.md).
>
> Читать перед любым изменением клиентской модели козы, рендер-слоёв, скрытия/замены частей, свежей анимации, ботинок, колпачков, шерсти и всего, что касается Fresh Animations/EMF.

## 0. Главное в пяти строках

1. **Fresh Animations (FA)** — CEM-ресурспак (`.jem`/`.jpm`), который обычно загружается модом **EMF**; EMF подменяет ванильную модель козы.
2. EMF добавляет префикс **`EMF_`** к именам импортированных частей. Ванильные имена-заглушки могут остаться, но у них часто **нет геометрии**.
3. **Нельзя** рисовать новую геометрию по статичным ванильным pivot’ам и координатам: у FA другая цепочка пивотов и другие имена. Это ломается визуально.
4. **Нельзя добавлять зависимость от EMF** в `build.gradle` или использовать EMF-классы. Работаем только через публичные классы Minecraft и живую модель рендерера.
5. Если нужно повесить что-то на часть модели — берём **живую позу и реальные границы куба** этой части. Если нужно скрыть существующую часть — ищем её по нормализованному имени и переключаем `visible`.

## 1. Что было выяснено на практике

Проверялось на Minecraft 26.3, EMF 3.3.17 и Fresh Animations 1.11.3.

### 1.1. Имена и геометрия FA

- Ванильные `left_horn` / `right_horn` у FA могут быть **пустыми заглушками** без кубов.
- Реальные рога FA лежат примерно так:

  ```text
  /body/EMF_body/EMF_head2/EMF_left_horn2
  /body/EMF_body/EMF_head2/EMF_right_horn2
  ```

- Шерсть FA лежит так:

  ```text
  /body/EMF_body/EMF_coat
  ```

- Ноги FA используют `leg1`…`leg4`; реальная геометрия лежит в дочерних `leg1_2`…`leg4_2`, а EMF добавляет префикс (**например, `EMF_leg1_2`**).
- Ванильные имена рогов (`left_horn`, `right_horn`) и ног (`left_hind_leg`, `right_hind_leg`, `left_front_leg`, `right_front_leg`) сохраняются в ванильной модели, но у FA геометрия может быть в других частях.
- FA 1.10+ выносит анимации в отдельный part-model-файл (`.jpm`); в 1.11.3 это `goat_animations.jpm`.
- **Имена частей могут меняться между версиями FA.** Не угадывать: смотреть фактическое дерево модели.

### 1.2. Что умеет `ModelPart.visit`

`root.visit(poseStack, (pose, name, cubeIndex, cube) -> { ... })`:

- обходит реальные кубы модели, включая кубы, созданные EMF;
- `name` — полный путь частей через `/`, например `/body/EMF_body/EMF_head2/EMF_left_horn2`;
- `pose` — накопленная `PoseStack.Pose` с учётом всех предков и самой части;
- `cube` — `ModelPart.Cube` с публичными полями:
  - `minX`, `minY`, `minZ`;
  - `maxX`, `maxY`, `maxZ`.

Важно: части без кубов посетителем не дают событий. Если ванильная заглушка пустая, её никто не увидит — нужно искать часть, у которой реально есть кубы.

### 1.3. Порядок анимаций EMF

В EMF 3.3.17 анимации вызываются после `EntityModel.setupAnim` и до `submit`/рендер-слоёв. Поэтому в `RenderLayer.submit` модель уже содержит анимированные позы частей. Это проверено по миксинам EMF, но может измениться в другой версии EMF — при поломке сначала проверять фактическое дерево и порядок.

## 2. Два рабочих паттерна

### 2.1. Рендер-слой, привязанный к части (колпачки, ботинки)

Использовать, когда нужно дорисовать **свою геометрию** поверх/вокруг части модели.

Алгоритм:

1. В `RenderLayer.submit` получить живую модель:
   ```java
   ModelPart root = this.getParentModel().root();
   ```
2. Обойти её через `root.visit` и найти нужные кубы по нормализованному имени части.
3. Для каждого нужного куба сохранить:
   - `pose.copy()` — чтобы потом рисовать в этой позе;
   - границы `cube.minX/minY/minZ/maxX/maxY/maxZ` — чтобы строить геометрию по фактическому размеру.
4. Собрать модель-наложение **из границ**, а не из захардкоженных ванильных координат.
5. Нарисовать её с захваченной позой:
   ```java
   PoseStack overlayPose = new PoseStack();
   overlayPose.last().set(capturedPose);
   collector.order(1).submitModel(
       overlayModel, state, overlayPose, renderType, lightCoords,
       LivingEntityRenderer.getOverlayCoords(state, 0.0F),
       -1, null, state.outlineColor
   );
   ```
6. Кэшировать собранную модель по набору границ. `LayerDefinition.bakeRoot()` на каждый кадр — дорого.
7. Оставить старую статичную модель только как **fallback**, если живые части/кубы не найдены. Не использовать fallback как основной путь.
8. Никаких импортов EMF.

Готовые примеры в проекте:

- [GoatHornCapsLayer.java](../src/client/java/com/justgoatthings/horn/client/GoatHornCapsLayer.java) — живые позы и границы рогов, кэш по `Bounds`.
- [GoatHornCapsHornModel.java](../src/client/java/com/justgoatthings/horn/client/GoatHornCapsHornModel.java) — геометрия колпачка из границ куба.
- [GoatFurBootsLayer.java](../src/client/java/com/justgoatthings/boots/client/GoatFurBootsLayer.java) — до четырёх живых ног, поиск ванильных и FA-имён.
- [GoatFurBootsCuffModel.java](../src/client/java/com/justgoatthings/boots/client/GoatFurBootsCuffModel.java) — манжета по нижней части ноги.

### 2.2. Скрытие существующей части (`visible`)

Использовать, когда нужно спрятать шерсть/деталь, а не дорисовать что-то своё.

1. Для прямого доступа к приватному `children` использовать существующий [ModelPartAccessor.java](../src/client/java/com/justgoatthings/mixin/client/ModelPartAccessor.java):
   ```java
   @Accessor("children")
   Map<String, ModelPart> jgt$getChildren();
   ```
   Не дублировать accessor, если он уже есть.
2. Искать рекурсивно по всему поддереву, нормализуя **каждое** имя:
   ```java
   String normalized = key.startsWith("EMF_") ? key.substring(4) : key;
   ```
3. Найденную часть переключать в `setupAnim`, рядом с уже существующими переключениями:
   ```java
   ModelPart coat = findChildByNormalizedName(this.body, "coat");
   if (coat != null) {
       coat.visible = !sheared;
   }
   ```
4. Не искать только прямым `body.getChild("coat")`: у FA путь вложенный (`body/EMF_body/EMF_coat`).
5. Если после этого часть «моргает» обратно видимой — это может быть перезапись `visible` анимацией EMF. **Не угадывать обход.** Зафиксировать наблюдение и вынести владельцу на разбор порядка выполнения.

Реальный пример — [GoatModelMixin.java](../src/client/java/com/justgoatthings/mixin/client/GoatModelMixin.java): `body_fur` и `EMF_coat` скрываются по `Sheared`.

## 3. Нормализация имён — обязательная часть

Нельзя матчить полный путь через `endsWith`/`startsWith` без нормализации. Правильный порядок:

```java
String last = lastSegment(name);
String normalized = stripEmfPrefix(last);
```

Где:

```java
private static String lastSegment(String path) {
    int idx = path.lastIndexOf('/');
    return idx >= 0 ? path.substring(idx + 1) : path;
}

private static String stripEmfPrefix(String segment) {
    return segment.startsWith("EMF_") ? segment.substring(4) : segment;
}
```

Для рогов допустимо `normalized.startsWith("left_horn")` / `startsWith("right_horn")`, чтобы покрыть и `left_horn`, и `left_horn2`. Для ног:

- ванильные: `left_hind_leg`, `right_hind_leg`, `left_front_leg`, `right_front_leg`;
- FA: `leg1`…`leg4` и `leg1_2`…`leg4_2`; можно проверять `leg` + цифра.

Не матчить `EMF_left_horn2` через `startsWith("left_horn")`: сначала снять `EMF_`.

## 4. Как узнать фактическое дерево, если имена неизвестны

1. Временно добавить в `root.visit` безусловный лог **каждого** `name`:
   ```java
   JustGoatThings.LOGGER.info("[jgt-debug] visited model part: {}", name);
   ```
2. Собрать `.\gradlew.bat build --console=plain`.
3. Владелец запускает игру с нужным ресурспаком; искать в `latest.log` строки `[jgt-debug] visited model part:`.
4. После диагностики **удалить лог**: он вызывается на каждый куб каждый кадр и спамит консоль.
5. Ничего не менять в логике матчинга во время диагностики.

Логгер проекта: `JustGoatThings.LOGGER` (SLF4J, имя `justgoatthings`). Формат строки в `latest.log` обычно содержит `(justgoatthings) [jgt-debug] visited model part: ...`.

Альтернативно можно смотреть `goat.jem` в zip Fresh Animations, но **имена в рантайме будут с префиксом `EMF_`**, а дерево — с переименованными/добавленными EMF частями. Источник истины — `ModelPart.visit`.

## 4.1. Единицы измерения при сдвиге по границам куба

**Важно:** `ModelPart.Cube.minX/minY/minZ/maxX/maxY/maxZ` заданы в **пикселях модели**, а `PoseStack.translate(x, y, z)` принимает **блоки** (1 блок = 16 пикселей). Если по границам куба строится сдвиг для `PoseStack`, его нужно делить на 16:

```java
hornsPose.translate(
    (head.minX() + 4.0F) / 16.0F,
    (head.minY() + 8.0F) / 16.0F,
    (head.minZ() + 4.0F) / 16.0F
);
```

Без этого ванильный случай (сдвиг 0) работает, а FA/EMF с другим положением куба ломается: рога `goat_horns` с FA Player Extension улетали примерно на 24 блока от головы. Симптом «рога внутри головы / их почти не видно, но они двигаются с головой» — верный признак ошибки в единицах или в выборе куба.



- Геометрия части статична; меняется только поза. Поэтому модель-наложение можно собрать один раз и переиспользовать.
- Для модели, зависящей от границ, ключ кэша — immutable `record` с шестью float (`Bounds`).
- Кэш: `ConcurrentHashMap<Bounds, Model>`; `computeIfAbsent` с `LayerDefinition.bakeRoot()`.
- При смене ресурспака с другими размерами появляется новый ключ и новая модель. Старые записи можно не удалять: они больше не используются.
- Не пересобирать `LayerDefinition`/`ModelPart` каждый кадр.
- Для сущностей с несколькими одинаковыми элементами (ноги) ограничивать количество (например, `MAX_LEGS = 4`) и дедуплицировать по пути части.

## 6. Чего не делать

- Не добавлять EMF в зависимости и не импортировать `traben.entity_model_features.*` в основной код.
- Не рисовать новую геометрию с ванильными pivot’ами/координатами «на глаз» под FA.
- Не использовать `getChild("...")` без `hasChild`/accessor для необязательных частей.
- Не матчить только `endsWith` по полному пути: `EMF_left_horn2` не заканчивается на `left_horn`.
- Не пытаться «починить» EMF-гонку `visible` догадками; сообщить владельцу.
- Не возвращать Legacy-режим остриженной козы и поле `shearedGoatRenderMode`: они удалены решением владельца. (`TECH_NOTES` 71 — исторический раздел, актуальное состояние — 76.)
- Не запускать `runClient`/`runServer` без прямой просьбы владельца. Визуальную проверку делает владелец.
- Не оставлять диагностические логи в коде после сессии.

## 7. Чек-лист перед завершением изменения

- [ ] Понял, это overlay поверх части или скрытие существующей части.
- [ ] Проверил живое дерево модели, а не угадал имена.
- [ ] Нормализация `EMF_` применяется к каждому уровню.
- [ ] Для overlay используются живые `pose` и границы `ModelPart.Cube`.
- [ ] Модель кэшируется по границам, не собирается каждый кадр.
- [ ] Есть fallback, но он не основной путь.
- [ ] Нет новых зависимостей от EMF.
- [ ] `.\gradlew.bat build --console=plain` проходит.
- [ ] Jar скопирован в PrismLauncher-инстанс.
- [ ] README и TECH_NOTES обновлены, если поведение изменилось.
- [ ] Владелец предупреждён, что визуальная проверка (ваниль + FA/EMF) за ним.

## 8. Текущие канонические файлы

- Рога/колпачки: `GoatHornCapsLayer`, `GoatHornCapsHornModel`, `GoatHornCapsModel` (fallback).
- Ботинки: `GoatFurBootsLayer`, `GoatFurBootsCuffModel`, `GoatFurBootsModel` (fallback).
- Стрижка/шерсть: `GoatModelMixin`, `ModelPartAccessor`.
- Регистрация слоёв: `GoatRendererMixin`.
- История решений: `TECH_NOTES.md`, разделы 64.7, 74, 75, 76.
