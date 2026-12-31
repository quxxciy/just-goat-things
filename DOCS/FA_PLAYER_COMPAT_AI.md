# Инструкция для ИИ-агента: игрок и Fresh Animations Player Extension / EMF

> **Это служебная инструкция для ИИ-агента, а не для владельца.** Владелец её не читает и не обязан понимать. Задача документа — чтобы новый агент не заставлял владельца заново объяснять, как устроена совместимость клиентской модели игрока с Fresh Animations Player Extension и EMF.
>
> Читать перед любым изменением модели игрока, слоёв на `AvatarRenderer`/`PlayerModel`, предметов на голове игрока и всего, что касается Fresh Animations Player Extension.
>
> Документ про козу и её части — отдельный: [FA_COMPAT_AI.md](FA_COMPAT_AI.md).

## 0. Главное в семи строках

1. **Fresh Animations Player Extension** — CEM-ресурспак для игрока (`player.jem` / `player_slim.jem` и `a_player_*.jpm`), который загружается модом **EMF**.
2. EMF подменяет модель игрока: подменённая модель — `PlayerModel` (в 26.3 рендер игрока — `AvatarRenderer` / `AvatarRenderState`), а не `PlayerRenderer`.
3. **Ванильный куб головы с FA пустой**: у части `/head` кубов нет, реальный куб лежит в дочерней `/head/EMF_head`. Ищите кубы через `root.visit`, а не через `head.getChild(...)` и не по статичным координатам.
4. **Границы куба (`ModelPart.Cube.min*/max*`) — в пикселях модели, а `PoseStack.translate` — в блоках.** Любой сдвиг из границ куба делите на 16. Без этого ваниль работает, а FA ломается.
5. В 26.3 рендер модели отложенный: `submitModel` сохраняет модель и позу, а `setupAnim` и `renderToBuffer` вызываются позже. Слой на момент `submit` видит позу после `setupAnim` и EMF-анимации; EMF дополнительно сохраняет `EMFBipedPose` и переприменяет её при повторном `setupAnim`.
6. Нельзя добавлять зависимость от EMF и импортировать `traben.entity_model_features.*`. Работаем только через публичные классы Minecraft и живую модель рендерера.
7. Если что-то визуально «уехало» только с FA — сначала проверяйте единицы сдвига, выбор куба и позу на `submit`/`render`, а не переписывайте матчинг имён.

## 1. Что выяснено на практике

Проверялось на Minecraft 26.3, EMF 3.3.17, Fresh Animations Player Extension 1.1.

### 1.1. Структура FA Player

В паке FA Player 1.1 (`FA+Player-v1.1.zip`) лежат:

```text
assets/minecraft/emf/cem/player.jem
assets/minecraft/emf/cem/player_slim.jem
assets/minecraft/emf/cem/a_player_idle.jpm
assets/minecraft/emf/cem/a_player_movement.jpm
assets/minecraft/emf/cem/a_player_equipment.jpm
assets/minecraft/emf/cem/a_player_firstperson.jpm
assets/minecraft/emf/cem/a_player_variables.jpm
assets/minecraft/emf/cem/player_cape.jem
```

- Анимации вынесены в `.jpm`; `player.jem` ссылается на них через `model`.
- `player_face.jpm` в проверенной версии 1.1 в паке отсутствует, но `player.jem` на него ссылается. Не стройте логику на существовании `player_face`.
- `player_slim.jem` — то же самое для тонких рук; голова устроена одинаково.

### 1.2. Части и имена

В `player.jem` голова задана примерно так:

```json
{
  "part": "head",
  "id": "head",
  "invertAxis": "xy",
  "translate": [0, -24, 0],
  "boxes": [
    { "coordinates": [-4, 24, -4, 8, 8, 8], "textureOffset": [0, 0] }
  ]
}
```

После `invertAxis: "xy"` и загрузки EMF в рантайме это выглядит так:

- ванильная часть `/head` остаётся, но её кубы очищены;
- реальный куб головы: `/head/EMF_head`, границы `(-4,-32,-4)..(4,-24,4)`, сама часть `EMF_head` имеет `y = +24`;
- в итоге визуально голова занимает канонический ванильный куб `(-4,-8,-4)..(4,0,4)` относительно ванильной части `head`;
- `/head/hat/EMF_headwear` — второй слой скина (бывший `headwear`, в ванили 26.3 это `hat`); у него те же границы 8×8×8, но это **не** голова;
- `EMF_` добавляется EMF к именам импортированных частей;
- `headwear` в карте `EMFModelMappings` для игрока отображается на ванильный `hat`, поэтому путь получается `/head/hat/EMF_headwear`;
- модель игрока может содержать и другие части: `body`, `left_arm`, `right_arm`, `left_leg`, `right_leg`, `jacket`, `left_sleeve`, `right_sleeve`, `left_pants`, `right_pants`, `cloak`, `ear`.

Важно: `ModelPart.visit` отдаёт **реальные кубы**, включая кубы EMF. Части без кубов событий не дают. Если ванильная заглушка `/head` пустая, посетитель её просто не увидит.

### 1.3. Позы и анимации

- FA Player анимирует **ванильные** части: `head`, `body`, `root`, руки, ноги. Кастомная часть `EMF_head` — дочерняя к ванильной `head`; она получает `+24` как базовый `translate`, а анимации `head.*` применяются к родительской `head` и наследуются.
- EMF применяет анимации до слоёв: в `LivingEntityRenderer.submit` после `setupAnim` срабатывает EMF-хук, который вызывает `root.animate()` и сохраняет `EMFBipedPose` в рендер-состоянии.
- В 26.3 `EntityRenderer` работает через отложенные submit-ноды: `submitModel(...)` только сохраняет модель, состояние и копию позы. Реальный `setupAnim` и `renderToBuffer` происходят позже, в `ModelFeatureRenderer.prepareModel`.
- При повторном `setupAnim` перед рендером моделей EMF-хук в `PlayerModel.setupAnim` переприменяет сохранённый `EMFBipedPose`. В диагностике поза головы на слое и финальная поза игрока после `renderToBuffer` совпадали.
- Не считайте, что это гарантировано навсегда: в другой версии EMF/26.x порядок может измениться. Если поза на слое расходится с рендером, снимайте оба значения (см. раздел 4).

### 1.4. Порядок и пассы

- Модель игрока использует `RenderTypes.entityTranslucent` (например, `PlayerModel` создаётся с `RenderTypes::entityTranslucent`), поэтому её submit попадает в полупрозрачный проход.
- Наши декоративные рога отправляются через `RenderTypes.entityCutout` и `order(1)`, то есть в непрозрачный проход. В диагностике рога подготавливались **раньше** финального рендера модели игрока: в `setupAnim` рогов модель игрока ещё могла быть в нулевой позе. Это нормально для отложенного рендера и не означает, что поза слоя неверна.
- Не делайте вывод о позе по тому, что видно из `setupAnim` другого сабмита; сравнивайте позу на слое и после рендера модели игрока.

## 2. Рабочий паттерн: своя геометрия на голове игрока

Готовый пример — [PlayerGoatHornsLayer.java](../src/client/java/com/justgoatthings/horn/client/PlayerGoatHornsLayer.java), [PlayerGoatHornsModel.java](../src/client/java/com/justgoatthings/horn/client/PlayerGoatHornsModel.java), [AvatarRendererMixin.java](../src/client/java/com/justgoatthings/mixin/client/AvatarRendererMixin.java).

Алгоритм:

1. Слой должен быть `RenderLayer<AvatarRenderState, PlayerModel>` и добавляться в конструктор `AvatarRenderer` (в 26.3 это `AvatarRenderer`, не `PlayerRenderer`).
2. Включать слой по флагу в `AvatarRenderState`, который заполняется в `extractRenderState` из реального слота головы сущности:
   ```java
   PlayerGoatHornsItem.isWearing(entity.getItemBySlot(EquipmentSlot.HEAD))
   ```
   Не проверяйте `state.headEquipment`: без equipment-asset ванильный `HumanoidArmorLayer` это поле не заполняет, и слой не будет рисоваться.
3. В `RenderLayer.submit` обойти живую модель:
   ```java
   root.visit(poseStack, (pose, name, cubeIndex, cube) -> { ... });
   ```
4. Нормализовать имя части:
   ```java
   String last = lastSegment(name);
   String normalized = last.startsWith("EMF_") ? last.substring(4) : last;
   if (!normalized.equals("head")) return;
   ```
   Для головы подходит именно `equals("head")`. `headwear`/`hat`/`head2` не должны попадать в кандидаты.
5. Среди кандидатов брать куб объёмом 512 (8×8×8), иначе самый крупный. Это отсекает face/overlay-кубы.
6. Сохранить `pose.copy()` и границы `cube.min*`/`cube.max*`.
7. Модель строить в **каноническом пространстве головы** (куб `(-4,-8,-4)..(4,0,4)`), затем сместить её на разницу между каноническим и живым кубом:
   ```java
   PoseStack hornsPose = new PoseStack();
   hornsPose.last().set(head.pose());
   // ВАЖНО: границы куба — в пикселях модели, PoseStack.translate — в блоках.
   hornsPose.translate(
       (head.minX() + 4.0F) / 16.0F,
       (head.minY() + 8.0F) / 16.0F,
       (head.minZ() + 4.0F) / 16.0F
   );
   ```
   `translate` должен идти **после** `set(pose)`: это локальный сдвиг относительно позы части.
8. Отправить модель:
   ```java
   submitNodeCollector.order(1).submitModel(
       model,
       state,
       hornsPose,
       RenderTypes.entityCutout(TEXTURE),
       lightCoords,
       LivingEntityRenderer.getOverlayCoords(state, 0.0F),
       -1,
       null,
       state.outlineColor
   );
   ```
9. Если куб головы не найден — просто не рисовать (для декоративных рогов fallback не нужен). Для козы fallback описан в [FA_COMPAT_AI.md](FA_COMPAT_AI.md).

## 3. Нормализация имён

Правило то же, что и для козы: нормализуйте **каждый** сегмент, а не только полный путь.

```java
private static String lastSegment(String path) {
    int index = path.lastIndexOf('/');
    return index >= 0 ? path.substring(index + 1) : path;
}

private static String stripEmfPrefix(String segment) {
    return segment.startsWith("EMF_") ? segment.substring(4) : segment;
}
```

Для головы игрока:

- матчить `normalized.equals("head")`;
- не матчить `headwear`, `hat`, `head2`, `EMF_headwear`;
- `EMF_headwear` — второй слой, а не голова;
- не полагаться на `endsWith("head")`: `EMF_headwear` — это не голова, а `EMF_`-префикс нужно снимать с каждого сегмента; после нормализации сравнивайте `normalized.equals("head")`.

## 4. Диагностика

Если визуал ломается только с FA Player:

1. Временно добавить в `root.visit` лог каждого куба:
   ```java
   JustGoatThings.LOGGER.info(
       "[jgt-debug] part={} cube={} bounds=({},{},{})..({},{},{}) poseT=({},{},{})",
       name, cubeIndex,
       cube.minX, cube.minY, cube.minZ, cube.maxX, cube.maxY, cube.maxZ,
       translation.x, translation.y, translation.z
   );
   ```
   Логировать лучше по одному разу на уникальный путь/границы, иначе консоль заспамится.
2. Проверить, что реально выбирается `/head/EMF_head` с границами `(-4,-32,-4)..(4,-24,4)`, а не `/head/hat/EMF_headwear`.
3. Проверить позу на слое и финальную позу игрока. Для этого можно временно повесить mixin на `Model.renderToBuffer` (RETURN) и сравнить поля `root`, `body`, `head`, `EMF_head`, `EMF_headwear` через `ModelPartAccessor`. Временный mixin удалить после диагностики.
4. Помнить: `poseT`/мировые координаты зависят от внешней позы (масштаб GUI, позиция сущности), поэтому абсолютные числа из разных контекстов сравнивать нельзя. Сравнивайте относительные поля частей и границы.
5. После диагностики **обязательно убрать** логи и временные миксины.

Пример из реальной сессии: слой получал правильный куб и правильную FA-позу, но horns `translate` получал `-24` вместо `-1.5`; в логе `hornsT - headT` отличался примерно в 16 раз. Это и был баг единиц.

## 5. Чего не делать

- Не импортировать EMF-классы и не добавлять EMF в зависимости.
- Не рисовать рога/шляпы по статичным ванильным координатам головы в обход живой позы.
- Не искать голову только через `root.getChild("head")`: у FA сам `head` пустой, а геометрия — в `EMF_head`.
- Не матчить `headwear` как `head`.
- Не проверять `state.headEquipment` для предметов без equipment-asset.
- Не передавать пиксели модели в `PoseStack.translate` без деления на 16.
- Не утверждать, что поза слоя «не успевает» за моделью, без сравнения с финальной позой: в 26.3 EMF переприменяет `EMFBipedPose`, и в проверенной версии позы совпадали.
- Не оставлять диагностические логи и debug-миксины в коде после сессии.
- Не запускать `runClient` без прямой просьбы владельца. Визуальную проверку делает владелец.

## 6. Чек-лист перед завершением изменения

- [ ] Понял, это отдельная геометрия поверх головы или скрытие/замена части.
- [ ] Проверил живое дерево `PlayerModel`, а не угадал имена частей.
- [ ] Нормализация `EMF_` применена к последнему сегменту пути.
- [ ] Выбран именно куб головы (8×8×8), а не `headwear`/face/overlay.
- [ ] Для overlay используется живая `pose.copy()` и живые границы куба.
- [ ] Сдвиг из границ куба делится на 16 (единицы `PoseStack.translate`).
- [ ] Флаг отображения берётся из реального слота головы, а не из `headEquipment`.
- [ ] Нет новых зависимостей от EMF.
- [ ] `.\gradlew.bat build --console=plain` проходит.
- [ ] Jar скопирован в PrismLauncher-инстанс.
- [ ] Временная диагностика удалена.
- [ ] README/TECH_NOTES обновлены, если поведение менялось.
- [ ] Владелец предупреждён, что визуальная проверка (ваниль + FA Player Extension) остаётся за ним.

## 7. Текущие канонические файлы

- Рога игрока: `PlayerGoatHornsLayer`, `PlayerGoatHornsModel`, `PlayerGoatHornsRenderState`.
- Метка «надето» на игроке: `PlayerGoatHornsRenderState`, `AvatarRenderStateMixin`, `AvatarRendererMixin`.
- Предмет: `PlayerGoatHornsItem`.
- История решения и баг единиц: `TECH_NOTES.md`, разделы 79 и 81.
- Общая инструкция по FA/EMF для козы: [FA_COMPAT_AI.md](FA_COMPAT_AI.md).
