# Just Goat Things — NeoForge technical notes

Branch: `port/26.1.2-neoforge` (native NeoForge port of the `port/26.1.2` Fabric build). The port log, checklist, and verification details are in [DOCS/PORT_NEOFORGE.md](DOCS/PORT_NEOFORGE.md). Mechanic design and NBT/config behavior remain those of the Fabric 26.1.2 build.

## Build requirements

- Minecraft **26.1.2**
- NeoForge **26.1.2.130**
- ModDevGradle **2.0.152**
- Gradle wrapper **9.9.4**
- Java **25** for compilation and for the game process
- Required runtime mod: **Cloth Config 26.1.170+neoforge** (AutoConfig is included)
- Optional runtime mods: Jade 26.1.12+neoforge; JEI 29.54.0.123 for NeoForge (JEI requires MezzConfig 0.7.6 for NeoForge; MezzConfig GUI is optional on this loader)
- Client-only FA integration test mods: Fresh Animations 1.11.3, EMF 3.3.17-neoforge-26.1, ETF 7.2.11-neoforge-26.1

NeoFormRuntime's Gradle helper tasks default to a Java 21 toolchain. `build.gradle` overrides `javaExecutable` for `NeoFormRuntimeTask` to the JVM running Gradle, so `runServer` and `runClient` work with Java 25 alone. Compilation itself targets Java 25.

## Places where the NeoForge implementation genuinely differs

1. **Client-only state on vanilla goats uses data attachments.** NeoForge 26.1.2 rejects `SynchedEntityData.defineId(Goat.class, ...)` from another mod's mixin. The seven values that used to be synced entity data (`Sheared`, `Saddled`, `RideRamTicks`, `BootsItem`, left/right horn sharpness, `HornCapped`) are now syncable data attachments in `ModAttachments`. Mod accessor methods, NBT names, and the existing `GoatShearing` / `GoatRiding` / `GoatBoots` / `GoatHorns` / `GoatHornCaps` save/load code are unchanged; persistence still uses those NBT fields, not attachment serialization.
2. **Natural herd spawn checks NeoForge's spawn reason.** `GoatHerd` uses `Mob.getSpawnType()` (persisted by NeoForge as `neoforge:spawn_type`) in `EntityJoinLevelEvent` instead of Fabric's `EntityLoadData`. Entities with `loadedFromDisk() == true` are skipped so the roll is still one-time.
3. **Goat inventory menu uses NeoForge's menu extension data.** `MenuType` is built with `IMenuTypeExtension.create` and opened with `openMenu(provider, buffer -> buffer.writeVarInt(goatId))`. The mod still sends no custom packets; this is the only non-vanilla transfer besides synced attachments.
4. **Config reload is a server reload listener.** `AddServerReloadListenersEvent` adds a listener that calls `JustGoatThingsConfig.load()` after the preparation barrier. Loading on the reload executor and on the server thread deadlocks; the listener therefore loads on the reload worker thread. Config keys, file name, validation, and the `config/justgoatthings.json` format are unchanged.
5. **Worldgen biome assignment is data-driven.** The two features are still `justgoatthings:calcite_ore` and `justgoatthings:rock_salt_ore` with the same configured/placed JSON and parameters. They are added to Frozen Peaks, Jagged Peaks, and Snowy Slopes by `data/justgoatthings/neoforge/biome_modifier/*.json` (`neoforge:add_features`) instead of Fabric's `BiomeModifications`.
6. **Client setup uses a `Dist` guard.** Client registration (config screen factory, menu screens, tooltips, client tick, client config GUI providers) is initialized only when `FMLEnvironment.getDist() == Dist.CLIENT`. `@OnlyIn` was removed because NeoForge 26.1.2 warns that its runtime-stripping behavior no longer exists. The client classes are compiled in the common source set for ModDevGradle; the dedicated server starts without touching them.
7. **Config screen entry point.** Fabric's Mod Menu integration is gone; the screen is registered through NeoForge's `IConfigScreenFactory` extension point on the mod container and is opened from the mod list's config button.
8. **Event/registration glue.** Fabric entrypoints, `BlockEvents`, `ServerEntityEvents`, `ServerLivingEntityEvents`, `ServerTickEvents`, `ServerLifecycleEvents`, `FabricBlockEntityTypeBuilder`, `FabricCreativeModeTab`, `ExtendedMenuType`, `ExtendedMenuProvider`, and `ConventionalItemTags` were replaced with the corresponding NeoForge/vanilla APIs. Details are in the port log.

## What is deliberately unchanged

- Mod id, package, registry ids, item/block/entity/effect/menu ids.
- NBT field names and layouts; block state properties; item data components (`justgoatthings:dipped`, `justgoatthings:boots_id`).
- Config file name, keys, defaults, validation, and client-side behavior.
- Recipes, tags, loot tables, advancements, models, textures, localizations.
- Mechanics logic in `taming`, `forage`, `climb`, `herd`, `patience`, `startle`, `curse`, `riding`, `boots`, `horn`, `fur`, and `crowd`; only their loader glue and the client/state sync representation changed.

## Verification scope

Dedicated server loading, a fresh world, natural herd formation, forage/lick, startle, climb, crowd fights, config reload, restart persistence, generated ores, block/entity loot, and Jade plugin loading were verified; see the port log for commands and observations. Client rendering, the inventory screen, riding controls, the config screen, JEI, and synced attachment delivery to a real client were not launched by the agent; the owner accepted the port and confirmed these client/runtime checks on 2027-01-01.
