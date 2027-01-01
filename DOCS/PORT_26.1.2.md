# Port to Minecraft 26.1.2 — working log

Branch: `port/26.1.2`. Base: `main` (MC 26.3, mod 0.8-beta). Goal: downport with identical behavior and config; only API/data-schema differences are allowed. All game mechanics and config fields are preserved.

Status: **build succeeds and the server-side port is verified.** Client sources compile against 26.1.2, but the client was not launched by the agent (project rule: client gameplay checks are the owner's job).

## 0. Result

- `.\gradlew.bat clean build` succeeds; `justgoatthings-0.8-beta+26.1.2.jar` is built (also a sources jar).
- `runServer` on a fresh 26.1.2 world loads the mod, all datapacks and 1627 advancements with no errors; 6 biome modifications are applied to 3 biomes.
- The same 26.1.2 test world loads again after a server restart (0.9 s), so persisted block entities / entities survive a restart.
- No mixin application warnings or errors are logged at startup or during the tested gameplay.
- All original main-source compile errors were fixed; no mechanic was dropped.
- Optional dependencies have 26.1.2 builds: Cloth Config, Mod Menu, Jade, JEI, EMF/ETF and Fresh Animations. JEI 29.54.0.123 itself requires MezzConfig + MezzConfig GUI (see section 6).

## 1. Toolchain (verified 2027-01-01)

Sources of truth:
- Official `fabric-example-mod` branch `26.1.2` (`build.gradle`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`).
- Fabric blog "Fabric for Minecraft 26.1" (2026-03-14): at release time Loom 1.15 / Gradle 9.4.0, Java 25 minimum, latest stable Loader 0.18.4. These are historical minimums, not the current template pins.
- Fabric meta `loader/26.1.2`: latest stable Loader 0.20.1.
- Fabric API Maven metadata: latest `+26.1.2` build is `0.155.5+26.1.2`; the 26.1.2 example-mod branch pins the same.
- Modrinth API filtered by `game_versions=["26.1.2"]` and `loaders=["fabric"]`:
  - Cloth Config `26.1.170+fabric` (latest).
  - Mod Menu `18.0.2` (latest stable; `18.1.0-beta.2` is a beta).
  - Jade `26.1.11+fabric` (latest).
  - JEI `29.54.0.123` (latest release for Fabric 26.1.2).
  - EMF `3.3.17-fabric-26.1`, ETF `7.2.11-fabric-26.1`; Fresh Animations `1.11.3` (all list 26.1.2).
  - JEI's required libraries for 26.1.2: MezzConfig `0.7.6`, MezzConfig GUI `mc26.1.2-0.8.1`.

Pinned in `gradle.properties`:
- `minecraft_version=26.1.2`
- `loader_version=0.20.1` (minimum declared by the official 26.1.2 example mod; latest stable in Fabric meta)
- `loom_version=1.20.2` (stable; the current official 26.1.2 example branch uses `1.20-SNAPSHOT`; the 2026-03 blog's Loom 1.15 is a historical minimum)
- Gradle wrapper stays `9.9.4` (the official 26.1.2 example branch uses 9.9.4; 26.1 requires Gradle 9.4.0+)
- Java 25 (`options.release = 25`; the official example itself uses Java 25)
- `fabric_api_version=0.155.5+26.1.2`
- `cloth_config_version=26.1.170`
- `modmenu_version=18.0.2`
- `jade_version=26.1.11+fabric`
- `jei_version=29.54.0.123`
- Mod version `0.8-beta+26.1.2` (the jar is distinguishable from the 26.3 build; code/config are unchanged).

`fabric.mod.json` was updated to `minecraft ~26.1.2`, `cloth-config >=26.1.170`, `modmenu >=18.0.2`, and still requires `fabricloader >=0.20.1` and Java 25.

## 2. Step 1 — baseline build (no code changes)

`.\gradlew.bat build` failed in main sources with 23 javac errors (client compile not reached). Checklist, all closed:

- [x] `advancement/GoatActionTrigger`: `net.minecraft.advancements.triggers` does not exist in 26.1.2; `SimpleCriterionTrigger` is in `net.minecraft.advancements.criterion`. Import changed.
- [x] `advancement/GoatActionTrigger`: `SimpleCriterionTrigger.SimpleInstance.player()` returns `Optional<ContextAwarePredicate>` in 26.1.2, not `Optional<Holder<LootItemCondition>>`. Return type changed.
- [x] `advancement/GoatAdvancements`: the `Registry.register(BuiltInRegistries.TRIGGER_TYPES, ...)` error was a cascade of the unresolved trigger class; no code change was needed after fixing the trigger.
- [x] `block/SaltHarvest`, `horn/GoatHorns`: `net.minecraft.util.Prediction` does not exist; `Player.drop(ItemStack, boolean, Prediction)` became `Player.drop(ItemStack, boolean)`. Predictive drop context does not exist in 26.1.2; server-side drop behavior is the same (see section 4).
- [x] `curse/GoatCurse`, `herd/GoatHerd`: `EntityTypes` → `EntityType` (singular). The `getEntities(EntityType.ITEM, ...)` lambda now has the typed `ItemEntity` argument.
- [x] `block/DepletedCalciteBlock`, `block/GoatWhetstoneBlock`, `block/RockSaltBlock`: `BaseEntityBlock.codec()` is abstract in 26.1.2 (it does not exist in 26.3). Added a `simpleCodec(...)` implementation to each block.
- [x] `forage/GoatForage`, `riding/GoatRiding`: `LivingEntity.knockback` takes 3 arguments in 26.1.2; the 26.3 overload with `DamageSource, float` (and its 6-argument form) does not exist. Switched to the 3-argument form (section 4).
- [x] `riding/GoatRiding`: `SoundEvents.HORSE_SADDLE` is a `Holder.Reference<SoundEvent>` in 26.1.2, while the 26.3 `Level.playSound` call accepted a holder. Used `SoundEvents.HORSE_SADDLE.value()`.
- [x] `taming/WildGoatLeash`: `Player.syncVelocity` does not exist in 26.1.2; the same flag is called `Entity.hurtMarked` (section 4).

Client compile was also run: 8 errors, all fixed (section 3.4).

## 3. Step 2/3 — API decisions (before chasing smaller errors)

- **Brain/Activity instead of GoalSelector:** 26.1.2 already has Brain-based goats (`GoatAi.getActivities/updateActivity`, `ActivityData`, `Goat.dropHorn`, `Goat.handleEntityEvent` 58/59, `getMaxHeadYRot/setYHeadRot`). The AI layer remains custom Brain activities; only API-name fixes were needed. No GoalSelector rewrite.
- **Save format:** 26.1.2 has `ValueInput`/`ValueOutput` and `Entity`/`BlockEntity` save methods already use them. The mod's `JustGoatThings`, `JustGoatPatience`, `JustGoatForaging`, `SaddleItem`, `Saddled`, `BootsItem`, `HornCapsItem`, `Sheared`, `LeftHornSharpness`/`RightHornSharpness`, `LeftHornInstalled`/`RightHornInstalled` fields are unchanged.
- **Armor:** `ArmorItem` is absent in 26.1.2 too. `Item.Properties.humanoidArmor(...)`, `ArmorMaterial`, `ArmorType`, `EquipmentAssets` and equipment assets exist and compile; the existing boot implementation is kept. The `#minecraft:foot_armor` tag, equipment JSON and item condition JSON schema all exist in 26.1.2.

## 4. Java changes (all in `src/main` unless noted)

- `advancement/GoatActionTrigger.java` — criterion import and `player()` type (section 2).
- `block/DepletedCalciteBlock.java`, `block/GoatWhetstoneBlock.java`, `block/RockSaltBlock.java` — `codec()` overrides with `simpleCodec(...)`; no gameplay change. The blocks are still registered exactly as before.
- `block/SaltHarvest.java`, `horn/GoatHorns.java` — `player.drop(stack, false)` (26.1.2 API).
- `curse/GoatCurse.java`, `herd/GoatHerd.java` — `EntityType` name; `EntityType.GOAT.spawn(...)` still works.
- `forage/GoatForage.java`, `riding/GoatRiding.java` — 3-argument `knockback`. In 26.3 the extra `DamageSource`/`float` arguments of `LivingEntity.knockback` are not read by the base implementation (`knockback(double,double,double,DamageSource,float)` delegates to the 6-argument method, which performs the same base knockback and does not use the source/damage). The 26.1.2 3-argument method is the equivalent call.
- `riding/GoatRiding.java` — `.value()` on the `HORSE_SADDLE` holder.
- `taming/WildGoatLeash.java` — `player.hurtMarked = true` (26.1.2 name of 26.3's `Player.syncVelocity`; `ServerEntity` sends `ClientboundSetEntityMotionPacket` for this flag in both versions).
- `src/client/.../GoatFurBootsLayer.java`, `GoatHornCapsLayer.java`, `PlayerGoatHornsLayer.java` — added the extra trailing `null` (`ModelFeatureRenderer.CrumblingOverlay`) required by the 26.1.2 `OrderedSubmitNodeCollector.submitModel` overload with a `TextureAtlasSprite` parameter.
- `src/client/.../GoatClimbRendererMixin.java` — `PoseStack.rotateDegrees(Axis, float)` is 26.3-only; replaced with `PoseStack.mulPose(Axis.rotationDegrees(...))`. The rotation is identical.

No other main or client Java changes were needed.

## 5. Data-pack and resource conversion (26.3 JSON → 26.1.2 JSON)

26.1.2 uses older data schemas in several places. These were format-only conversions; the values and recipes/behaviors are unchanged.

- **Configured features.** 26.3 stores them in `data/<ns>/worldgen/feature/*.json` with the config fields at the top level. 26.1.2 uses `data/<ns>/worldgen/configured_feature/*.json` with `{"type": ..., "config": {...}}`. Both `calcite_ore.json` and `rock_salt_ore.json` were moved and wrapped. Block states in the ore target list are the old `{"Name": "..."}` form in 26.1.2 (26.3 uses a plain string).
- **Placed feature.** 26.3's `minecraft:offset` placement modifier does not exist in 26.1.2. `rock_salt_ore` now uses `minecraft:random_offset` with fixed `xz_spread: 0` and `y_spread: -1`, which is the same `(0,-1,0)` offset. `calcite_ore` needed no change.
- **Loot tables.** 26.1.2 uses `functions` (with `"function"`) instead of 26.3's `modifier` (with `"type"`), and `conditions` arrays with `"condition"` instead of singular `condition`/`type` objects. The entity table's predicate keys are the flat 26.1.2 names (`flags`, `equipment`, `minecraft:enchantments`) rather than `minecraft:flags`/`minecraft:equipment`. `minecraft:tool/can_silk_touch` does not exist in 26.1.2, so the rock-salt table uses the vanilla `match_tool` + `minecraft:silk_touch` enchantment predicate. All five loot JSONs were converted.
- **Advancements.** In 26.1.2 `conditions.player` is an array of `{"condition": "minecraft:entity_properties", ...}`; predicate keys are flat (`location`, `type_specific`, `flags`, etc.) and player type-specific data is `{"type_specific": {"type": "minecraft:player", ...}}`. `root.json` and `spyglass_at_goat.json` were converted. The custom-trigger advancements already used the same `{"action": ...}` shape and needed no change. The root background keeps the 26.1.2 sprite-id form (`minecraft:block/calcite`).
- **Verified unchanged in 26.1.2:** recipes (`id`, string keys/ingredients), tags (`tags/block`/`tags/item` paths), item definitions (`assets/<ns>/items/*.json`, `minecraft:model`, `minecraft:condition` with `property: minecraft:has_component`), equipment assets (`assets/<ns>/equipment/*.json` with `humanoid` layers), blockstates, and item/block models.

The server loaded all converted data on startup; see section 7 for the individual checks. `TECH_NOTES.md` section 6 describes the 26.3 layout (`worldgen/feature`); that note is 26.3-specific and is superseded for 26.1.2 by this section.

## 6. Dependencies and optional integrations

- Fabric Loader `0.20.1`; Fabric API `0.155.5+26.1.2`; Cloth Config `26.1.170`.
- Mod Menu `18.0.2` compiles; it bundles its Text Placeholder API dependency.
- Jade `26.1.11+fabric` compiles against the unchanged Jade integration.
- JEI `29.54.0.123` compiles against the JEI plugin. Its own `fabric.mod.json` requires `mezz_config >=0.6.10 <1.0.0` and `mezz_config_gui >=0.8.1 <0.9`; the 26.1.2 builds are MezzConfig `0.7.6` and MezzConfig GUI `mc26.1.2-0.8.1`. This is JEI's dependency, not a new mod dependency; it is documented in the README. If you prefer no extra runtime libraries, JEI before 29.54.0.116 (for example `29.47.0.110`) did not require standalone MezzConfig — note this as a possible future pin change.
- Fresh Animations `1.11.3`, EMF `3.3.17-fabric-26.1`, ETF `7.2.11-fabric-26.1` are the 26.1.2 releases. The mod does not compile against EMF/FA; it reads live renderer model parts and strips the `EMF_` prefix, so no API pin is required. Client/FA testing was not run.

No optional integration lacks a 26.1.2 build, so no blocker of the "no build for this version" kind exists. JEI's extra libraries are the only dependency caveat.

## 7. Verification performed

Commands and results:

1. `.\gradlew.bat clean build` → **BUILD SUCCESSFUL**. Jar: `build/libs/justgoatthings-0.8-beta+26.1.2.jar`.
2. `.\gradlew.bat runServer` on a new 26.1.2 test world (config logging enabled only for the test, then restored):
   - Loaded Minecraft 26.1.2, Fabric Loader 0.20.1, Fabric API 0.155.5+26.1.2, Cloth Config 26.1.170, mod 0.8-beta+26.1.2.
   - No registry/datapack errors; `Loaded 1627 advancements`; `Applied 6 biome modifications to 3 of 65 new biomes`; server started.
   - The same world was stopped and started again successfully (`Done (0.934s)`), which exercises loading persisted entity/block-entity data.
   - No mixin warnings/errors appeared.
3. Worldgen feature data: `/place feature justgoatthings:calcite_ore` on a 16×16 stone platform reported `Placed`; the rock-salt feature was placed on a separate platform and a subsequent `/fill ... replace justgoatthings:rock_salt` reported `Successfully filled 4 block(s)` (the configured vein size is 4). This validates the converted configured/placed feature JSON and registries; an in-world biome scan was not automated.
4. Goat loot: killing a normal goat produced `minecraft:mutton` and (on one roll) `justgoatthings:cursed_goat_horn`; killing one that was on fire produced `minecraft:cooked_mutton` and `justgoatthings:goat_fur`. This exercises the converted entity loot table and the 26.1.2 `furnace_smelt`/predicate schema.
5. Block loot: `/loot spawn ... mine` on `rock_salt` with a plain diamond pickaxe dropped `minecraft:stone`; with a silk-touch pickaxe it dropped `rock_salt` with `minecraft:block_state {stage:"2", taming_used:"true"}`, validating the converted block loot table and `copy_state`.
6. Brain/Activity runtime: a wild goat spawned on the test platform next to a `rock_salt` block selected the custom forage activity and logged `[forage] FORAGE`, `[forage] MOVE start`, then `[forage] LICK rock_salt ... stage=4->3`, `3->2`, `2->1`, stopping at the configured minimum stage. This shows the `GoatAi` activity-data mixin, custom activity registration, navigation and lick logic work on 26.1.2.
7. Startle paths (server mixins): lightning bolts near goats produced `[startle] START ... source=lightning`; a TNT explosion produced `source=explosion` START lines; snowballs hitting a goat produced a `source=snowball` roll. This exercises `LightningBoltMixin`, `ServerExplosionMixin` and `SnowballMixin` on 26.1.2.
8. The dev config was restored to its pre-test state after testing; the test world folder was removed.

Not run (client-only or player-dependent; per project rule these are the owner's checks):
- `runClient`, rendering/model/item render checks, the goat inventory screen, riding camera, config screen, FA/EMF look, JEI/Jade client tooltips, and optional-mod runtime loading.
- Taming, shearing, horn install/removal, riding, boot wear, death messages and advancement granting need a real player and were not simulated with a fake player. Their Java code compiles against 26.1.2 and the custom trigger/advancements loaded without errors.

## 8. Package checklist

The main source set was compiled after each batch of fixes and then as a whole; once it compiled cleanly, no package required further changes. The entries record the changes that belong to each package (not separate Gradle invocations per package):

- [x] `block` — 3× `codec()` overrides; `SaltHarvest` drop call; block loot JSON conversion. Compiled.
- [x] `world` — no Java change; feature JSON path/schema and placement offset conversion. Compiled; feature placement verified.
- [x] `registry` — no change. Compiled.
- [x] `taming` — `WildGoatLeash` uses `hurtMarked`; no other change. Compiled.
- [x] `forage` — 3-argument knockback. Compiled.
- [x] `climb` — no change. Compiled.
- [x] `herd` — `EntityType.GOAT`. Compiled.
- [x] `patience` — no change. Compiled.
- [x] `startle` — no Java change; startle paths verified. Compiled.
- [x] `curse` — `EntityType.ITEM` + typed predicate. Compiled.
- [x] `riding` — `HORSE_SADDLE.value()`, 3-argument knockback. Compiled.
- [x] `boots` — no main change; client layer build call adapted. Compiled.
- [x] `horn` — `drop(stack, false)`; client layers adapted. Compiled.
- [x] `fur` — no change. Compiled.
- [x] `crowd` — no change. Compiled.
- [x] `compat` — no change; compiles against Jade 26.1.11 and JEI 29.54.0.123. Compiled.
- [x] `src/client` — `submitModel` overlay argument, `PoseStack` rotation API; client compile clean. Runtime not tested.

## 9. Known differences / closest equivalents

1. **Drop prediction.** 26.1.2 has no `Prediction`; `player.drop(stack, false)` drops the item like the 26.3 server-side `Prediction.PREDICTED` call. Item drop behavior for the salt/horn give-or-drop helpers is unchanged.
2. **Knockback.** The 26.3 `knockback(strength,x,z,DamageSource,float)` overload is not present in 26.1.2; the base implementation ignores the extra arguments, so the 3-argument call is equivalent for the custom fight/ride ram.
3. **Velocity sync flag.** `syncVelocity` (26.3) is `hurtMarked` (26.1.2); both drive the same `ServerEntity` velocity packet.
4. **Block codec.** 26.1.2 requires `BaseEntityBlock.codec()`; 26.3 does not. The implemented codec is the vanilla-style `simpleCodec` and does not alter block behavior or state.
5. **Worldgen offset.** `minecraft:offset` → `minecraft:random_offset` with fixed values; same placement.
6. **Vanilla behavior differences not compensated (they are not mod mechanics).**
   - `Goat.getDefaultDimensions` in 26.1.2 has no separate baby dimensions/attachments/eye-height data that 26.3 added; the mod's climbing-dimension mixin scales whatever base dimensions the version provides.
   - `GoatAi` IDLE memory conditions differ: 26.1.2 uses `RAM_TARGET ABSENT` + `LONG_JUMP_MID_JUMP ABSENT`; 26.3 uses `RAM_COOLDOWN_TICKS PRESENT` + `LONG_JUMP_COOLDOWN_TICKS PRESENT`. The mod's `updateActivity` ordering (startle, riding, fight, leash, hunt, taming, follow, wander with ram/forage/herd/long-jump/idle) is preserved identically. The difference is in vanilla activity gating only; no mod transition was removed. If exact 26.3 vanilla idle gating is required, it would need an explicit extra mixin change to the IDLE conditions.
   - 26.1.2's `Goat.getBreedOffspring` uses `EntityType.GOAT.create(...)`; our `GoatMixin` only delegates and applies ownership/state after the call, so this is unaffected.
7. **Data formats** (section 5) are older in 26.1.2; gameplay values are preserved.
8. **Client** still needs a real client/FA/EMF/JEI/Jade pass; the compile-time and source-level checks in this log are the extent of agent verification.
