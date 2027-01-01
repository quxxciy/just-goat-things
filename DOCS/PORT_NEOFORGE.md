# Port to NeoForge for Minecraft 26.1.2 — working log

Branch: `port/26.1.2-neoforge`. Base: `port/26.1.2` (Fabric 26.1.2 build). Goal: native NeoForge build with the same mod id, registry ids, NBT field names, data-pack data, config keys, and gameplay behavior. No Sinytra Connector and no Fabric API at runtime.

Status: **build succeeds; dedicated server loads and the server-side port is verified. Owner acceptance (2027-01-01): the port was accepted and confirmed as tested, closing the client-side checks that the agent did not run.**

## 0. Toolchain (verified 2027-01-01)

Sources of truth:
- Official `NeoForgeMDKs/MDK-26.1.2-ModDevGradle` (build.gradle, gradle.properties, wrapper, templates).
- NeoForge 26.1.2.130, ModDevGradle 2.0.152, Gradle wrapper 9.9.4 (the MDK pins 9.2.1; 9.9.4 works), Java 25.
- Cloth Config 26.1.170+neoforge (Maven `me.shedaniel.cloth:cloth-config-neoforge:26.1.170`).
- Jade 26.1.12+neoforge (Modrinth Maven).
- JEI 29.54.0.123 for NeoForge (Maven `mezz.jei:jei-26.1.2-neoforge:29.54.0.123`).
- MezzConfig 0.7.6 for NeoForge exists and is required by the NeoForge JEI build. MezzConfig GUI is optional on NeoForge.
- EMF 3.3.17-neoforge-26.1 and ETF 7.2.11-neoforge-26.1 exist for 26.1.2. Fresh Animations 1.11.3 is a resource pack.

`gradle.properties` pins `neo_version=26.1.2.130`, `minecraft_version=26.1.2`, `mod_version=0.8-beta+26.1.2`, `mod_id=justgoatthings`.

Two build-environment adjustments:
- `build.gradle` points the NeoFormRuntime helper tasks at the current JVM. ModDevGradle's tasks default to a Java 21 toolchain for the NFRT helper process; the build itself needs only Java 25. This avoids requiring a second JDK for `runServer`/`runClient`.
- `src/client/java` was merged into `src/main/java` because the ModDevGradle MDK layout uses one source set. Client loading is gated with `FMLEnvironment.getDist() == Dist.CLIENT`; the dedicated server test confirms no client class is loaded on the server.

No access widener exists in the Fabric branch, so no access transformer was needed.

## 1. Step 1 — baseline build checklist

`.\gradlew.bat compileJava` ran against NeoForge 26.1.2.130 and failed with 62 javac errors. All closed:

- [x] `JustGoatThings`: `ModInitializer` and Fabric event/entrypoint imports. Reworked as `@Mod("justgoatthings")` with `(IEventBus, ModContainer)` constructor.
- [x] `JustGoatThings`: `ServerLivingEntityEvents.AFTER_DEATH` / `AFTER_DAMAGE` → `LivingDeathEvent` / `LivingDamageEvent.Post` on `NeoForge.EVENT_BUS`.
- [x] `JustGoatThings`: `ServerEntityEvents.ENTITY_LOAD` → `EntityJoinLevelEvent`; `ServerTickEvents` → `ServerTickEvent.Post` / `LevelTickEvent.Post`; `ServerLifecycleEvents` → `ServerStartingEvent` / `ServerStoppedEvent`; `BlockEvents.USE_ITEM_ON` → `PlayerInteractEvent.RightClickBlock`.
- [x] `JustGoatThingsClient`: `ClientModInitializer`, `ClientTickEvents`, `ItemTooltipCallback` → `Dist`-guarded init, `ClientTickEvent.Post`, `ItemTooltipEvent`, `RegisterMenuScreensEvent`.
- [x] `JustGoatThingsModMenuIntegration`: ModMenu API classes → removed; `IConfigScreenFactory` extension point registered on the `ModContainer`.
- [x] `JustGoatThingsConfig`: Fabric server lifecycle events → `ServerStartingEvent` plus an `AddServerReloadListenersEvent` listener for `/reload`.
- [x] `GoatHerd`: Fabric `EntityLoadData` → NeoForge `Mob.getSpawnType()` read in `EntityJoinLevelEvent` (skip `loadedFromDisk()`).
- [x] `PickaxeMatcher`: Fabric `ConventionalItemTags.MINING_TOOL_TOOLS` → local `c:tools/mining_tool` tag key.
- [x] `ModBlockEntities`: Fabric builder → vanilla/NeoForge `new BlockEntityType<>(factory, blocks...)`.
- [x] `ModCreativeTab`: Fabric creative-tab builder → `CreativeModeTab.builder()` in a `DeferredRegister`.
- [x] `ModMenus`: Fabric `ExtendedMenuType` → `IMenuTypeExtension.create(IContainerFactory)` reading the goat id from `RegistryFriendlyByteBuf`.
- [x] `GoatRiding`: Fabric `ExtendedMenuProvider` → `MenuProvider` plus `openMenu(provider, buf -> buf.writeVarInt(goatId))`.
- [x] `world/ModWorldgen`: `BiomeModifications` / `BiomeSelectors` → removed; biome assignment moved to `data/justgoatthings/neoforge/biome_modifier/{calcite_ore,rock_salt_ore}.json`.
- [x] Registry classes using direct `Registry.register`: converted to `DeferredRegister` (`ModBlocks`, `ModItems`, `ModBlockEntities`, `ModCreativeTab`, `ModDataComponents`, `ModEffects`, `ModMenus`, `GoatAdvancements` trigger, new `ModAttachments`).
- [x] Manifest: `fabric.mod.json` → `src/main/templates/META-INF/neoforge.mods.toml` with `[[mixins]]`, `iconFile`, and dependency blocks for `neoforge`, `minecraft`, `cloth_config`, optional `jade` and optional `jei`.
- [x] Mixin config stays `justgoatthings.mixins.json`. NeoForge's Mixin service supports the existing `mixins` / `client` lists; no mixin class needed a change for the loader.

## 2. Runtime issues found while bringing the server up (all fixed)

- **Registries are frozen during mod construction.** Constructing blocks/items eagerly in static initializers fails in `Block.<init>` with `Registry is already frozen`. Registries must be built lazily inside `DeferredRegister` suppliers. All registry holders now use `DeferredBlock` / `DeferredItem` / `DeferredHolder`; references use `.get()`.
- **NeoForge rejects mod-added synced data on a foreign entity.** `GoatMixin` previously added seven `EntityDataAccessor`s to `Goat`; NeoForge aborts startup with "attempt to add synced data to a foreign entity". Replaced with seven synced data attachments in `ModAttachments` (Same NBT fields and accessor methods; save/load still uses the mod's existing NBT fields and names).
- **Config reload deadlock.** Scheduling `JustGoatThingsConfig::load` on the reload executor stalls server startup/reload because the server thread waits for the reload to complete. The listener now applies the config on the reload worker thread after the preparation barrier.
- **Cloth Config missing in dev runtime.** `compileOnly` is not enough for a required dependency; Cloth Config and Jade are also on `localRuntime` for dev runs.
- **`@OnlyIn` warning.** NeoForge 26.1.2 reports that `@OnlyIn` no longer strips runtime members. Removed from the client class; the `Dist.CLIENT` check in the mod constructor is the gate.
- **`logoFile` is deprecated.** The manifest uses `iconFile="justgoatthings.png"` (the icon is copied to the jar root).

## 3. Implementation notes (NeoForge vs Fabric)

- Entrypoint: one `@Mod` class; registration order is config → attachments → blocks → advancement trigger → block entities → data components → items → menus → effects → a small mod → client init only on `Dist.CLIENT`.
- Events: block right-click uses `PlayerInteractEvent.RightClickBlock` at `EventPriority.LOWEST`, which fires before vanilla chooses the interaction on both sides, matching the old `BlockEvents.USE_ITEM_ON` timing. Death handling is a single `LivingDeathEvent` listener at `LOWEST` that checks cancellation and preserves the old listener order (herd → advancements → saddle → boots → horn caps). Damage startle and direct-hit reaction use `LivingDamageEvent.Post`.
- Networking: the mod has no custom payloads. The only non-vanilla data transfer is the goat-inventory menu's extra goat entity id, now carried by NeoForge's menu extension data instead of Fabric's `ExtendedMenuType`; no new packet types were introduced. The seven synced entity fields now travel as NeoForge's syncable data attachments.
- Spawn/load: NeoForge exposes the spawn reason on `Mob` (`getSpawnType()`, persisted as `neoforge:spawn_type`). The herd mother roll now uses that in `EntityJoinLevelEvent` and skips entities loaded from disk. This replaced an earlier attempt to carry the reason from `FinalizeSpawnEvent` in a static map.
- Worldgen: the datapack features still live at `worldgen/configured_feature` and `worldgen/placed_feature`; the three allowed biomes are now attached through two `neoforge:add_features` biome modifiers (`underground_ores` for calcite, `top_layer_modification` for rock salt).
- Config: `config/justgoatthings.json`, keys, validation, and AutoConfig serialization are unchanged. Reload is wired through the server reload-listener event.
- Client: registration uses the mod event bus (`RegisterMenuScreensEvent`) and the main bus (`ClientTickEvent.Post`, `ItemTooltipEvent`); the config screen is opened through `IConfigScreenFactory`. There are no custom entity/block-entity renderer registrations in this mod; renderers/layers are still installed through the existing client mixins.
- Tags: the mod's own `#c:dusts/salt` data is unchanged. NeoForge 26.1.2 ships `data/c/tags/item/tools/mining_tool.json` with all seven vanilla pickaxes, so `PickaxeMatcher` resolves the same way.
- Optional mods: Jade discovers `@WailaPlugin`; JEI 29.54.0.123 for NeoForge discovers `@JeiPlugin` via its `ForgePluginFinder` annotation scan. No Fabric entrypoints or connector layers are used.

## 4. Verification performed

1. `.\gradlew.bat clean build` → **BUILD SUCCESSFUL**. Jar: `build/libs/justgoatthings-0.8-beta+26.1.2.jar`. The jar contains `META-INF/neoforge.mods.toml`, `justgoatthings.mixins.json`, the root icon, and both NeoForge biome-modifier JSONs; no `fabric.mod.json`.
2. `.\gradlew.bat runServer` on a fresh 26.1.2 world:
   - Loaded Minecraft 26.1.2, NeoForge 26.1.2.130, Cloth Config 26.1.170, Jade 26.1.12+neoforge, mod 0.8-beta+26.1.2.
   - No registry, datapack, or mixin errors/warnings; 1525 recipes and 1627 advancements loaded; server reached `Done`.
   - Jade loaded `com.justgoatthings.compat.jade.JustGoatThingsJadePlugin` through annotation discovery.
3. Attachments/NBT: a spawned goat's `/data get` output contains the expected mod fields (`Sheared`, `Saddled`, `LeftHornSharpness`, `RightHornSharpness`, `LeftHornInstalled`, `RightHornInstalled`, and `JustGoatThings`), confirming that the attachment-backed accessors still serialize through the existing NBT save/load methods.
4. Server gameplay paths observed in logs after spawning wild goats on a test platform: `[forage] FORAGE` / `MOVE` / `LICK` (rock salt and mountain calcite), `SNOW dig`, `SELF_BURIED jump`, `[climb] START/FAIL/DONE`, `[startle] START/END` from lightning, `[crowd] BRAWL`, `[forage] FIGHT`/`FIGHT ram`, and `[heal]`. This exercises the Brain mixin, `LevelTickEvent.Post`, `LivingDamageEvent.Post`, `LightningBoltMixin`, and the server tick listeners.
5. Natural herd spawning: with `herdMotherSpawnChance` temporarily set to 1.0 and fresh mountain chunks force-loaded, the new `getSpawnType()` path produced `[herd] FORM group=...` lines (five groups in one region) and a `[herd] DISBAND ... reason=scattered` line. Goats in those chunks also spawned naturally and foraged generated salt/calcite.
6. Worldgen data: generated chunks in Jagged Peaks/Snowy Slopes contained both mod ores (four sampled chunks: 19/3/12/7 rock salt and 27/36/67/42 mountain calcite). This confirms both NeoForge biome modifiers apply in the intended biomes.
7. Loot: `/loot spawn ... mine` on `rock_salt` with a plain diamond pickaxe dropped `Stone`; with a silk-touch pickaxe it dropped `Rock Salt`. `/loot spawn ... kill` on a goat dropped 3 items from `minecraft:entities/goat`; no death-handler errors were logged.
8. Config reload: `/reload` completed; changing `logging` to `false` in the config file and running `/reload` stopped further mod log lines, confirming the reload listener works. `/reload` also completed earlier with the config file changed.
9. Restart: stopping and restarting the same fresh test world loaded persisted goats and block entities; the server reached `Done` with no errors.
10. The temporary test world and test config values were removed/restored after verification.
11. **Owner acceptance (2027-01-01):** the owner accepted the port and confirmed it as tested. The owner-side checks listed below are therefore closed; the agent's own execution scope remains the server-side checks above.

Not run by the agent (client-only or player-dependent; closed by the owner's acceptance on 2027-01-01):
- `runClient`, rendering/model/item-render checks, the goat inventory screen, riding camera, config screen, and FA/EMF look.
- Taming, shearing, horn install/remove, riding controls, boot wear, death messages, and advancement grants requiring a real player.
- JEI client plugin loading (the class compiles against the NeoForge JEI artifact; plugin discovery was verified statically from JEI's `ForgePluginFinder`). MezzConfig/MezzConfig GUI were not added to the dev runtime.
- Synced attachment delivery to a real client.

## 5. Package checklist

Each package compiled after the glue changes; the list records where the port touched code:

- [x] `block` — no mechanic change; uses deferred blocks/items; `SaltHarvest`/`BootsDipping` are still driven by the right-click event. Compiled.
- [x] `world` — removed Fabric worldgen class; added NeoForge biome modifiers. Verified in generated chunks.
- [x] `registry` — converted to deferred registries; added `ModAttachments`; menu factory adapted. Compiled and loaded.
- [x] `taming` — no change. Compiled; NBT and behavior verified in logs.
- [x] `forage` — no change; uses NBT and the old combat logic. Compiled; licking/fights verified in logs.
- [x] `climb` — no change. Compiled; climb logs verified in logs.
- [x] `herd` — spawn reason via `getSpawnType()`, join listener. Compiled; natural group formation verified.
- [x] `patience` — no change. Compiled.
- [x] `startle` — no change; damage hook mapped to `LivingDamageEvent.Post`. Lightning/damage startle verified.
- [x] `curse` — no change. Compiled; server tick listener runs.
- [x] `riding` — menu provider and menu type adapted; no custom packets. Compiled.
- [x] `boots` — no main change; synced slot now an attachment. Compiled.
- [x] `horn` — no change; synced sharpness/caps now attachments. Compiled.
- [x] `fur` — no change; `Sheared` now an attachment. Compiled.
- [x] `crowd` — no change. Compiled; brawl logs verified.
- [x] `compat` — Jade plugin loaded on the dedicated server; JEI compiles against the NeoForge build and discovery is annotation-based. Client plugin runtime not run.
- [x] `src/client` → now under `src/main/java` — `JustGoatThingsClient` split into a `Dist`-gated init; config screen uses `IConfigScreenFactory`; tooltips/menu-screen/client-tick use NeoForge events. Client compile clean; runtime not tested.

## 6. Known differences / closest equivalents

1. **Synced data on an entity.** The seven mod synced fields cannot use `SynchedEntityData` on vanilla `Goat` on NeoForge; they use synced data attachments. Gameplay accessors and NBT names are unchanged, but the wire representation is NeoForge's attachment payload instead of vanilla entity data.
2. **Spawn reason access.** Fabric's `EntityLoadData` is replaced by NeoForge's `Mob.getSpawnType()`. The persisted `neoforge:spawn_type` field is present on naturally generated goats, and the `loadedFromDisk()` check prevents re-rolling on load.
3. **Menu extra data.** Fabric's `ExtendedMenuProvider` is replaced by NeoForge's `MenuProvider` + `IContainerFactory`/`openMenu` extra-data consumer. Same data (goat entity id), different plumbing.
4. **Config reload.** The config is loaded by a server reload listener on the worker thread rather than on the server thread. This was required to avoid a reload deadlock; the old behavior of applying only after a successful reload is preserved.
5. **Source layout.** Client code is in the common source set (ModDevGradle MDK layout) and is loaded only by the `Dist.CLIENT` branch. This is structural, not behavioral; the dedicated server startup verified the gate.
6. **No `@OnlyIn`.** NeoForge 26.1.2 warns that `@OnlyIn` no longer strips members; the environment check is explicit.
7. **Worldgen wiring.** Fabric's `BiomeModifications` is replaced by two datapack biome modifiers; feature JSON and placement parameters are unchanged from the Fabric branch.
8. **Build helper JVM.** NFRT helper tasks run on Java 25 instead of their default Java 21 toolchain. This is a build-environment choice, not a runtime behavior change.

## 7. Open items / residual risk

- Client runtime, especially the attachment sync (Sheared/Saddled/Boots/sharpness/capped) and the menu extra-data round trip, is untested.
- JEI client integration is untested; MezzConfig 0.7.6 is required by JEI on NeoForge.
- The old Fabric run world is not a valid NeoForge data-pack starting point because its level.dat references Fabric data packs; use a fresh NeoForge world. This is a run-directory artifact, not a mod issue.
- No NeoForge build of any optional integration is missing for 26.1.2, so there are no dependency blockers.
