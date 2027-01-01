# Just Goat Things

A mod for Minecraft Java Edition **26.1.2** on **NeoForge**. Mod ID: `justgoatthings`; package: `com.justgoatthings`. Version: **0.8.1-beta+26.1.2**.

## About

Just Goat Things turns vanilla goats into mountain animals: they search for and lick salt and mountain calcite, climb walls, fight over veins, live in herds, and are tamed through a salt ritual. A tamed goat becomes a full-fledged pet: it follows the player, pushes them, breeds, and can be ridden, shorn, fitted with horns, sharpened, and dressed in boots and horn caps. The mod also includes a cursed horn, startle behavior, wild goat patience, decorative goat horns for the player, and optional Jade/JEI integrations.

## Getting started

1. In the mountains (Frozen Peaks, Jagged Peaks, Snowy Slopes), find mountain calcite and harvest salt: right-click mountain calcite with any pickaxe to get `salt_dust`.
2. Craft `salted_wheat` (wheat + salt) and a block of rock salt, `rock_salt` (4 salt + 4 stone). The salt block is the main taming tool.
3. Approach a wild goat while sneaking with salt or a salt block in your hand. Once it becomes interested, place the salt block. After two licks, the goat becomes tamed.
4. From there you can feed it salted wheat, shear it, fit horns, saddle it, and lead it around. Pet states and behavior are described below.

## Requirements and building

- Minecraft Java Edition **26.1.2**, NeoForge **26.1.2.130+**, Java **25**.
- Required dependencies: **Cloth Config API 26.1.170+neoforge** (includes AutoConfig).
- Optional: **Jade 26.1.12+neoforge** (tooltips) and **JEI 29.54.0.123** (recipes). The NeoForge build of JEI 29.54.0.123 declares a required dependency on **MezzConfig 0.7.6** for NeoForge; **MezzConfig GUI** is optional on this loader.
- For the Fresh Animations/EMF integration: **Fresh Animations 1.11.3**, **Entity Model Features (EMF) 3.3.17-neoforge-26.1** and **Entity Texture Features (ETF) 7.2.11-neoforge-26.1**.
- Build with the Gradle wrapper. On Windows use `gradlew.bat`; on Linux/macOS use `./gradlew`.

```powershell
.\gradlew.bat build
.\gradlew.bat runServer
.\gradlew.bat runClient
```

The built jar is `build/libs/justgoatthings-0.8.1-beta+26.1.2.jar`. Sources: `build/libs/justgoatthings-0.8.1-beta+26.1.2-sources.jar`; do not put the sources jar in the `mods` folder. To play in your own instance, put the mod jar and the required dependencies in `mods`.

Jade and JEI are soft dependencies: the mod works without them, and integration classes are loaded only when the corresponding mods are present. The settings screen is provided through NeoForge's mod list (Cloth Config's config button); mechanics work without opening it.

## Game mechanics

### Items and recipes

| Item | Recipe | Purpose |
|---|---|---|
| `justgoatthings:salt_dust` | harvested with a pickaxe from mountain calcite/`rock_salt` | salt; part of `#c:dusts/salt` |
| `justgoatthings:salted_wheat` | 1 wheat + 1 salt (from `#c:dusts/salt`) → 1 | feed for tamed goats only |
| `justgoatthings:salted_bread` | 3 `salted_wheat` in a row → 1 | player food; right-clicking a wild or your own goat kills it, while a tamed goat owned by someone else is provoked into ramming |
| `justgoatthings:rock_salt` (block item) | 4 salt + 4 stone → 1 | rock salt block |
| `justgoatthings:goat_fur` | drop from a killed goat (0–2, increased by Looting) or shearing with shears (1–3) | goat fur for the saddle |
| `justgoatthings:goat_saddle` | 4 `goat_fur` + 4 salt + 1 goat horn in the center (checkerboard) | saddle for a tamed adult goat |
| `justgoatthings:goat_horn_caps` | 3×3: `lime_dye` on top, `slime_ball` in the center, 3 `goat_fur` on the bottom; stack size 1, not Damageable | horn caps: a slot on a tamed goat, right-click on a wild goat, reduces ram damage to zero |
| `justgoatthings:goat_horns` | 2 `minecraft:goat_horn` in the two side slots (`H H`); stack size 1 | decorative player horns: head slot, 3D model; wild goats are more patient, a herd mother is less patient |
| `justgoatthings:goat_fur_boots` | 2×2 of 4 `goat_fur` (like leather boots) | foot armor; dipping in powder snow enables fall-damage absorption and frostbite |
| `justgoatthings:salt_on_a_stick` | fishing rod + salt (`#c:dusts/salt`) diagonally, like a carrot on a stick | steering a saddled goat; uses durability on a ram |
| `justgoatthings:horn_shears` | 2 `minecraft:goat_horn` diagonally; durability 12 | cutting a horn off your own tamed goat |
| `justgoatthings:goat_whetstone` (block) | 3×3: `stick`, `iron_ingot`, `stick` / `#minecraft:planks`, `goat_fur`, `#minecraft:planks` / `goat_fur`, `stick`, `goat_fur` | gradual sharpening of a removed horn (6–10% per right-click); durability 16, 3 wear stages; breaks without dropping |
| `justgoatthings:cursed_goat_horn` | 75% from a killed goat (not affected by Looting); not added to the creative tab | curse: makes goats more aggressive; tooltip “Remember what you did.” |

- Wheat is completely disabled for goats: it does not tempt them, breed them, speed up growth, or stop a ram.
- `salted_wheat` is not a temptation: goats do not follow it, and it does not start taming interest.
- `salt_dust` and the `rock_salt` item in the player's hand participate in the sneaking interest trigger.
- Every item has an item definition at `assets/justgoatthings/items/<id>.json` (usually type `minecraft:model`) that references `assets/justgoatthings/models/item/<id>.json`. Without this file the item renders as a missing texture, even if the model and PNG exist. This applies to all items: `salt_dust`, `salted_wheat`, `salted_bread`, `rock_salt`, `mountain_calcite`, `depleted_calcite`, `goat_fur`, `goat_saddle`, `goat_horn_caps`, `goat_horns`, `goat_fur_boots`, `salt_on_a_stick`, `cursed_goat_horn`. The `goat_fur_boots` item definition is conditional (`minecraft:condition` on the `justgoatthings:dipped` component) and selects the regular or dipped model. `goat_horns` has a 3D item model: parent `minecraft:block/block` with its own `elements`, not `item/generated`.

### Goat fur, shearing, and the cursed horn

- `goat_fur` drops from a killed goat in amounts of 0–2, like leather from a cow; Looting adds 0–1 per level. The drop is defined by the loot table `minecraft:entities/goat` in the mod's resources.
- A killed goat also drops `minecraft:mutton` (raw mutton) in amounts of **1–2**, like a vanilla sheep; Looting adds 0–1 per level. If the goat dies in fire or from a weapon with Fire Aspect / enchantments in `#minecraft:smelts_loot`, it drops `minecraft:cooked_mutton` (vanilla sheep behavior). The drop pool is copied from the vanilla `sheep.json` table and lives in the same `minecraft:entities/goat` file.
- **Mutton check:** kill a goat (wild or tamed) and confirm that 1–2 `minecraft:mutton` drop (killing it with fire gives `minecraft:cooked_mutton`); repeat with a sword enchanted with Looting I–III and compare the amount range with a sheep. The `goat_fur` drop and the 75% `cursed_goat_horn` drop remain unchanged.
- A goat (wild or tamed) can be sheared with regular shears, like a sheep. Only an adult goat that has not been sheared yet can be sheared; a repeated right-click before the fur regrows does nothing and does not consume shears. Shearing gives 1–3 `goat_fur`, plays the shearing sound, fires the `SHEAR` event, and costs 1 durability.
- The “sheared” state is a boolean flag `Sheared` in the goat's `SynchedEntityData`, like `SHEARED` on a sheep. It syncs from server to client and is saved in the goat's NBT.
- An unsheared goat is **completely vanilla**: standard geometry and texture `goat.png`, no extra layers, proportions, or color changes. A mixin only splits the vanilla `body` into the body and a child part `body_fur`, but the fur is visible on an unsheared goat, so the silhouette matches vanilla. The vanilla white fur is not recolored.
- A sheared adult goat hides the outer fur layer: `GoatModelMixin` sets `body.getChild("body_fur").visible = false`; the body geometry, head, horns, legs, and beard stay vanilla. The texture is the normal `goat.png`/`goat_baby.png`. When the fur regrows, `body_fur` visibility is turned back on; it is recalculated every frame in `setupAnim`, so no reset is needed.
- **Fresh Animations/EMF:** additionally, the `body` subtree is searched recursively for a part named `coat`, normalizing the `EMF_` prefix in names. In FA it is located at `body/EMF_body/EMF_coat`; when `Sheared` is true its `visible` is set to `false`, and back to `true` when the fur regrows. Finding and toggling `coat` happen in the same `setupAnim`.
- Kits are not sheared by this mod: `BabyGoatModel` keeps its own `body` geometry and does not create `body_fur`, so the kit's visuals do not change.
- Fur regrows from salt, not on a timer: every successful lick of salt or mountain calcite (the goat does not distinguish them) has a `furRegrowLickChance` chance (default 0.15) to clear the `Sheared` flag. The event is written to the log as `[fur] REGROW`.
- Shearing a **wild** adult goat is an offense: it uses the same “ram and flee” reaction as a direct player hit (`HIT OFFENDED start` → `HIT strike start`). Shearing a tamed goat does not trigger a ram.
- `salt_on_a_stick` is a separate item (recipe “fishing rod + salt”, durability 25, like a carrot on a stick). It can be held in either hand; it steers a saddled goat, while right-clicking with it in the main hand starts a ram and costs 1 durability.
- `cursed_goat_horn` (“Horn of a Slain Goat”) drops from a killed goat with a 75% chance; Looting does not affect it. Tooltip: “Remember what you did.” It is intentionally not added to the mod's creative tab.
- Horn curse: the owner is stored in the stack's NBT (`CursedOwner`). As long as the player has a horn with their UUID in their inventory (including the offhand), or a loaded `ItemEntity` with such a horn and their UUID exists in the world, the player is cursed. Dropping the horn is not enough; picking it up by another player overwrites the owner and transfers the curse instead of copying it. A horn in a chest/container is not scanned, so the curse does not apply there; destroying the horn (for example, in lava) also removes it. Multiple copies have the same effect.
- A cursed player displays the “Mountain Outcast” effect (`justgoatthings:mountain_outcast`). It is refreshed by a periodic check every `curseCheckIntervalTicks` ticks, not by a separate counter on the player. While the effect (or the curse itself) is active, the player is considered an outcast: “sneak + salt” does not protect them (goats ignore the gesture and continue hunting/ramming), and taming is impossible — interest does not start, an already started `taming1`/`taming2` session fails with offense and a ram, and placing salt as an outcast does not start licking. Already tamed goats remain tamed; after the effect is removed, both rules work normally again.
- While the curse is active, wild adult goats (except a herd mother) enter a separate hunting state (`justgoatthings:outcast_hunt`): they abandon foraging, herd, climbing, waiting, and taming; search for the cursed player in **their own biome** within `cursedHuntRadius` and move toward them at `cursedHuntSpeed`. When they close to `cursedRamRadius`, a regular fight with a run-up starts through the shared combat system; after the fight, hunting continues as long as the player and goat remain in the same biome. If the player leaves the biome (or the goat crosses the border), the target is cleared, the goat returns to normal activities, and does not try to find them. Tamed goats, kids, and herd mothers do not participate in the hunt.
- Goats can still fight each other: combat has priority over hunting, and normal random/herd fights are still checked. The old chance trigger `cursedRamChance` per patience check (`patienceCheckIntervalTicks`) within `cursedRamRadius` remains as an additional trigger and also checks that the goat and player are in the same biome. “Sneak + salt” protects a regular player but not an outcast: with the “Mountain Outcast” effect active, goats ignore the gesture (see above).
- A herd mother completely ignores a cursed player: they are not selected as a target for patience/“Alert” or for horn aggression, and her kits under her care do not receive that reaction from her. Other herd members (wild adults) get angry as usual.
- Logs: `[curse] active players=...`, `[curse] STRIKE goat=... player=...`.

### Goat death messages

- If the final blow to a player was dealt by a goat (a ram, including while riding), the vanilla message is replaced with “[nick] was goated.” / “[ник] получил по рогам.”.
- If, at the moment of death, the player is a “Mountain Outcast” (the curse/effect `justgoatthings:mountain_outcast` is active) and the goat is in the same biome, the message is “[nick] felt the wrath of the mountains.” / “[ник] столкнулся с кармой гор.”.
- The replacement looks at the final damage source specifically: death from falling after a ram, or from another source, keeps the vanilla message.
- **How to test:** in survival, stand next to a goat and run `/damage @s 20 minecraft:mob_attack by @e[type=minecraft:goat,limit=1]` — chat should show “... was goated.”. For the second variant, take `justgoatthings:cursed_goat_horn`, wait for the “Mountain Outcast” effect, and repeat the command while standing in the same biome as the goat: the message should be “... felt the wrath of the mountains.”. Test both client languages.

### Riding a goat and the saddle

- `justgoatthings:goat_saddle` is the saddle. Recipe: 4 `goat_fur` in the corners, 4 salt in the edges, 1 goat horn in the center (checkerboard `FSF / SHS / FSF`). The saddle stacks to 1.
- The saddle is equipped by right-clicking a **tamed adult** goat owned by the player. Someone else's goat, a kit, and an already saddled goat do not accept the saddle. When a goat dies, the saddle drops as an item.
- **Goat inventory:** the saddle is now stored as an item in a separate slot, not just as a boolean flag. The screen opens with **Shift+right-click with an empty hand** on a tamed adult goat owned by the player, or with **E while riding**. On the left is the goat model, on the right the saddle slot and the regular player inventory; it uses the vanilla horse background and the vanilla slot sprite, with no new GUI textures. The saddle can be placed and taken from the slot; removing it clears the saddled flag, dismounts the rider, and stops the current dash and head animation. Old worlds with `Saddled:1b` and no item migrate on load: the saddle item is created automatically. NBT stores `SaddleItem` and the compatible `Saddled` flag.
- Mounting: right-click a saddled goat with an **empty hand** or salt on a stick (not while sneaking). The owner mounts the goat; other players cannot ride it. Dismount with the usual sneak.
- While a rider is on the goat, its own AI (following, pushing, foraging/licking, fighting, climbing, herd, patience, hunting) does not tick. States, owner, herd, and timers are preserved and resume after the player dismounts. Startle dismounts the rider.
- **Controls:** goat movement and turning work only if the rider holds `salt_on_a_stick` in either hand. Without it the goat stands still. W/S move forward/back, A/D strafe; the camera sets the goat's direction. The goat's head does not copy the camera pitch: the body follows the player's yaw, while the head stays level and turns using the vanilla `Goat.getMaxHeadYRot`/`setYHeadRot` limit relative to the body.
- **Space jump:** like a horse/camel. Hold Space to fill the vanilla mount jump bar, release to jump. Strength depends on how long it was held; the maximum is `rideJumpMaxHeight` (default 10.0 blocks). Jumping works with salt on a stick in either hand; there is no jump cooldown.
- **Falling while riding:** while the player is riding the goat, they take no fall damage — neither from a jump nor from an ordinary fall off a mountain. The goat itself falls normally: vanilla damage reduced by 10, or 0 with dipped boots. Dismounting in midair makes the player's subsequent fall vanilla again.
- **Right-click ram:** only with `salt_on_a_stick` in the **main** hand and only if the goat has at least one horn. A hornless goat cannot ram: right-clicking does not spend durability and does not set a cooldown. Right-click starts a short dash forward; the goat rams only the target the player directed it at and collided with; there is no automatic target search by radius. One press — at most one ram. The ram uses the server combat logic: damage `ATTACK_DAMAGE × rideRamDamageMultiplier`, knockback `rideRamKnockback`, horn impact sound. The rider themselves, their tamed goats, spectator/creative players, and passengers of the same goat are not targets. A ram against a player can be blocked by a shield. Retaliatory mob aggression after a ride ram is directed at the rider as the responsible entity, not at the goat.
- If the ram hits a block in `#minecraft:snaps_goat_horn`, one horn is knocked off via vanilla `dropHorn()`: a regular goat horn drops and can later be reattached by right-clicking. The exception is horn caps: while they are worn, the horn is not knocked off; instead green slime particles appear and `[horn] HORN SNAP BLOCKED` is logged; `[ride] HORN SNAP` then records `dropped=false`. Regular knock-off log: `[ride] HORN SNAP`.
- **Ram animation:** at the start of the dash the goat lowers its head the vanilla way (`Goat` event 58); on impact, horn knock-off, end of dash, dismount, and startle the head returns (event 59). The animation flag is cleared along all these paths, so it does not get stuck.
- **Smoothness and camera:** the speed multiplier and forced dash input ramp up and down over `rideRamEaseTicks` (default 1 tick; 0 disables). Thanks to the short ramp and the 2.5 multiplier, the dash really feels like half a second of acceleration rather than ordinary riding. During the dash the client camera briefly lifts by `rideRamCameraLiftDegrees` (default 4.0°) and smoothly returns over `rideRamCameraSmoothTicks` (default 3 ticks). This is only a render shift: `Player.xRot`, controls, and view are unchanged.
- You can ram any number of times per ride. A ram costs 1 durability of the stick; the `rideRamCooldownTicks` cooldown (default 80 ticks = 4 seconds) is vanilla `ItemCooldown` on the stack, so it shows on the stick itself in the slot. The dash lasts `rideRamDurationTicks` (10 ticks = 0.5 seconds), riding speed is `rideSpeedMultiplier` (0.8), and during the dash `rideRamSpeedMultiplier` (2.5) applies additionally.
- The “saddled” state is stored as an item in the goat's slot (NBT `SaddleItem`) and as a synced flag (`Saddled`; old saves with only the flag are supported). The dash countdown is synced; jumping is calculated on the client, like a vanilla mount, and ram damage on the server. The ram cooldown is the player's vanilla `ItemCooldown` and is not written to the goat's NBT.
- Logs: `[ride] SADDLE`, `[ride] MOUNT`, `[ride] INVENTORY open`, `[ride] JUMP`, `[ride] RAM start`, `[ride] RAM hit`, `[ride] HORN SNAP`, `[ride] DEATH saddle dropped`.

### Goat fur boots `goat_fur_boots`

- A single item `justgoatthings:goat_fur_boots`; there is no separate Item for the dipped state. The recipe is like leather boots but made of `goat_fur`: `F F / F F`, 4 items. The mod's creative tab shows only the undipped variant.
- Regular foot armor on the level of leather boots: durability **65** (a constant, not a config option), 1 armor, standard enchantments/repair/trimming. Class `ArmorItem` does not exist in 26.1.2 either, so armor is defined via `Item.Properties.humanoidArmor(...)` with a custom `ArmorMaterial` and equipment asset; the item is in the vanilla `#minecraft:foot_armor` tag. Behaviorally it is vanilla armor.
- The “dipped” state is a boolean data component `justgoatthings:dipped`, which is **absent** on regular boots and `true` on dipped boots. Different components mean dipped and regular stacks do not merge. The item model switches via `minecraft:has_component` on this component.
- **Dipping:** right-click the `minecraft:powder_snow` block with the boots. The block is not replaced, broken, or consumed. A repeated right-click on already dipped boots is a no-op. The method was chosen as block interaction, so there is no bucket recipe.
- For the `DIP` log, a service UUID component `justgoatthings:boots_id` is created alongside `dipped`; it does not affect gameplay logic.
- **On a goat:** the goat inventory screen (Shift+right-click with an empty hand / E while riding) has a second slot, “Boots”. It accepts only **dipped** `goat_fur_boots`; regular boots cannot go into the slot. The restrictions are the same as for the saddle: tamed adult goat owned by the player. Kits do not get the screen/slot. When the goat dies, the boots drop as an item with `Dipped` preserved.
- The slot is stored in the goat's NBT as `BootsItem`. The item is synced to the client as an `ItemStack` in `SynchedEntityData`; there is no separate synced boolean flag, and the presence of boots for rendering is derived from that item.
- **Falling:** dipped boots **fully negate** the goat's damage after the existing vanilla reduction by 10 (final 0), as long as durability lasts. On a player, dipped boots absorb `goatFurBootsAbsorbPercent` (default 0.7) of the full fall damage. Regular boots do not affect falling.
- Durability is spent on actually absorbed damage: `round(absorbedDamage × goatFurBootsDurabilityPerDamage)`. If durability is insufficient, only the remaining absorbed part is absorbed, the boots break with the vanilla break effect, and the unabsorbed remainder passes through in the same fall. Spending goes through vanilla `hurtAndBreak`, so Unbreaking/creative behave as usual. Vanilla armor wear from falling is disabled for dipped boots so durability is not charged twice; regular boots wear from falling like vanilla armor.
- **Frostbite:** while the player wears dipped boots, their freeze counter grows by `frostbittenBootsFreezeTicksPerTick` (default 0.5) per tick — half as fast as real powder snow. In actual snow the vanilla +1 and +0.5 stack. Outside snow the effect is not “eaten” by vanilla −2: the boots keep their own progress. Goats do not have frostbite. `minecraft:freeze_immune_wearables` was not added for the item.
- **Powder snow under a goat:** if a goat wears dipped boots, it does not sink into `minecraft:powder_snow` and stands on its surface, but moves noticeably slower: speed is multiplied by `goatFurBootsPowderSnowSpeedMultiplier` (default 0.5). This does not apply to the player.
- **Visuals:** the item has two models/textures (regular and frosted). The player's armor switches via an `EquipmentLayerRenderer` mixin to a separate equipment asset `goat_fur_boots_dipped` when the stack has `Dipped=true`. On an adult goat, cuffs are rendered with a texture adapted from the dipped boots; rendering is enabled only when dipped boots are present in the synced slot and never for a kit. **Fresh Animations/EMF:** the pose and cube bounds of each of the four legs are taken from the current renderer model; the cuff is built from the actual bounds of the lower leg and drawn in that pose. Both vanilla `*_leg` names and FA `EMF_legN_2` names are supported; the finished model is cached by bounds. If live legs are not found, the previous standalone overlay model is used.
- **JEI:** for a stack with `Dipped=true`, a standard JEI 31.25 info page (`addItemStackInfo`) is registered with the text “Dip the goat fur boots in powder snow.” and a note about right-clicking a block (not Q and not a crafting table). This is a separate card for the dipped variant, with no input→output grid; a separate recipe category is not needed.
- Logs: `[boots] DIP item_uuid=... method=powder_snow_block`, `[boots] EQUIP target=goat|player id=<uuid> dipped=true|false`, `[boots] ABSORB target=goat|player id=<uuid> rawDamage=<d1> afterBase=<d2> absorbed=<d3> final=<d4> durabilityLeft=<n>`, `[boots] BREAK target=goat|player id=<uuid>`.

### Calcite, mountain calcite, and `depleted_calcite`

- Regular `minecraft:calcite` (caves, Stony Peaks, etc.) is not salty: right-clicking it with a pickaxe gives no salt, and goats do not search for or lick it.
- The new block `justgoatthings:mountain_calcite` (“Mountain Calcite”) uses the vanilla calcite texture and generates in Frozen Peaks, Jagged Peaks, and Snowy Slopes via its own ore feature (size 24, count 2). This is salty calcite.
- Right-clicking mountain calcite with **any pickaxe** gives 1 `salt_dust` and replaces the block with the technical `justgoatthings:depleted_calcite`, which has its own slightly darker texture (see below). One mountain calcite block gives the player salt only once.
- Goats lick mountain calcite; each lick has a `calciteDepleteChance` chance (default 0.33) to turn the block into `depleted_calcite`. Once depleted, the block is no longer a goat target.
- `depleted_calcite` is derived from mountain calcite; it is completely non-salty: it gives the player no salt and is not licked by goats (neither after goats nor after a player's pickaxe).
- During precipitation, `depleted_calcite` restores back to `mountain_calcite`: each block randomly picks a delay from `calciteRestoreMinTicks` (default 3600 ticks = 3 minutes) to `calciteRestoreMaxTicks` (4800 ticks = 4 minutes). Progress only advances in rain/snow with open sky above the block; without precipitation the timer freezes but does not reset. The timer is stored in `DepletedCalciteBlockEntity` and survives a restart.
- `depleted_calcite` uses its own texture `textures/block/depleted_calcite.png` — vanilla calcite, slightly darkened and with less white, but the same pattern; `mountain_calcite` and regular `minecraft:calcite` keep the vanilla texture. That makes the depleted block distinguishable without Jade. `depleted_calcite` drops itself; breaking/placing does not turn it into mountain calcite, and the timer starts over at the new location.
- **Texture check:** place `mountain_calcite` and `depleted_calcite` side by side — the depleted one should look slightly darker and less white without changing the pattern; after restoring in rain, the block receives the vanilla mountain calcite texture again.

### Rock salt block `justgoatthings:rock_salt`

- States: stages `4` (full), `3`, `2`, `1`, and `0` (stone state). An additional flag `taming_used`.
- Right-clicking a salt stage with a pickaxe gives 1 `salt_dust` and lowers the stage by 1. Stage `0` gives no salt.
- During normal licking, goats do not lower salt below `forageSaltMinStage` (default 1), so they always leave the player at least one stage.
- Salt is harvested only by right-clicking with a pickaxe; any pickaxe works, level/enchantments do not matter, durability is not spent, and there is no cooldown.
- “Any pickaxe” is determined by `PickaxeMatcher`: the `#minecraft:pickaxes` tag, the conventional `#c:tools/mining_tool`, or a `Tool` component that correctly mines stone. That includes modded pickaxes even if their author did not add them to the vanilla tag.
- Without Silk Touch, the block drops `minecraft:stone` when broken; with Silk Touch, it drops itself with the same stage and `taming_used`.
- `taming_used` is set after a successful taming: one block — one successful taming attempt for one goat. After success, the block remains a salt resource.
- Breaking and placing the block again does not raise the stage and does not give extra salt.

#### Block restoration

- **Precipitation** (rain or snow) restores +1 salt stage once per `rainRestoreIntervalTicks` (default 2400 ticks = 2 minutes), while the stage is below 4.
- After turning into the stone state (`stage=0`), the block restores to the full salt stage after `stoneRestoreDelayTicks` (default 24000 ticks = 1 in-game day). Precipitation is not required.
- **Dripstone:** if water drips onto a `rock_salt` block from a stalactite (the same geometric conditions as vanilla dripstone: water source above, open path down, stalactite height; the vanilla cauldron branch is unchanged and has priority), a 4-step restoration cycle starts. Each step waits a random time from `dripRestoreMinTicks / 4` to `dripRestoreMaxTicks / 4`; the full cycle from stage 0 to 4 takes from `dripRestoreMinTicks` (9600 ticks) to `dripRestoreMaxTicks` (10800 ticks), roughly 8–9 minutes. The cycle starts as soon as water appears above the salt dripping from a stalactite (the block checks geometry once per second), and also at the moment of a successful drip via a mixin; the timer is stored in a block entity and survives a restart. If the stalactite/water is removed or the path is blocked, the cycle is **paused**: progress on the current step is preserved and the stage does not rise; when conditions return, restoration continues from the same point. Only water drips (not lava).
- Restoration paths (precipitation, stone, dripstone) are independent and can run simultaneously; each keeps its own timer. The dripstone cycle advances stage 0→4 by itself, without waiting for further drips.
- Timers are stored in the block entity and are lost when the block is broken; Silk Touch carries the stage, but timers start over at the new location.
- For precipitation restoration, the block needs open sky above it (an open-to-sky block above the salt).

### Jade and JEI integrations (optional)

Jade and JEI are soft dependencies: the mod loads and works without them. Integration classes are not required dependencies: Jade discovers the `@WailaPlugin` class and JEI discovers the `@JeiPlugin` class by annotation scanning, and only when the corresponding mod loads.

**Jade.** Tooltip behavior:

- `rock_salt`: the first line `Salt: N/4` is always shown. If the stage is below 4, a second line `Restoring: N%` is added; at the maximum stage there is no second line.
  - at `stage=0` the percentage is calculated from the `stoneSinceGameTime` timer to `stoneRestoreDelayTicks`;
  - at `stage=1..3` the percentage is calculated from precipitation progress `rainExposureTicks / rainRestoreIntervalTicks`;
  - if the dripstone cycle is active, the percentage is shown from the current dripstone step.
- `mountain_calcite` — `Salt: 1/1`.
- `depleted_calcite` — `Restoring: N%`: precipitation timer progress until it returns to `mountain_calcite`.

The server calculates the percentage and stock and puts them into flat NBT fields `salt`, `maxSalt`, `regenPercent`. The client only reads them and formats localized strings; there are no timer formulas on the client. Localization keys: `tooltip.justgoatthings.salt`, `tooltip.justgoatthings.regen`. The server and client providers are registered on `Block.class` and filter salt blocks; the server-side `shouldRequestData` does not request data for other blocks.

**JEI.** The category `Harvesting Salt with a Pickaxe` (`jei.justgoatthings.salt_harvest`) was added:

- pickaxe catalyst slot — all items found by `PickaxeMatcher` (`#minecraft:pickaxes`, `#c:tools/mining_tool`, or a `Tool` component), including modded pickaxes without the tag; they cycle;
- block slot — `mountain_calcite` and `rock_salt` (recipes are collected by scanning the block registry rather than one hardcoded ID);
- standard JEI arrow;
- result slot — `salt_dust` (1 item);
- right-click icon `assets/justgoatthings/textures/gui/right_click.png` (16×16, a mouse with the right button highlighted), drawn in the category's `draw()`.

All pickaxes found by `PickaxeMatcher` are also registered as catalysts for the category, so it is available via the “+” button on any pickaxe in the inventory, including a modded one without the vanilla tag. `depleted_calcite` is not included in the recipes: it gives no salt. The category uses `RecipeIngredientRole.CRAFTING_STATION` (JEI 31.25 has no `CATALYST` role), the standard arrow widget `addRecipeArrowWidget()`, and JEI's automatic frame; a separate category background is not drawn in the new API. The separate right-click icon is the only new art, and it is a GUI texture, not a block or mob texture.

A category `Shearing a Goat with Shears` (`jei.justgoatthings.goat_shearing`) was also added:

- catalyst — `minecraft:shears`; the category is available via the “+” button on shears;
- input — a goat represented by the `minecraft:goat_spawn_egg` item (JEI 31.25 does not support entity ingredients);
- standard arrow;
- result — `goat_fur` (1 item in the slot; actual shearing gives 1–3);
- the same right-click icon, `right_click.png`.

The category shows the existing shearing mechanic: right-click an adult unsheared goat with shears. No new textures or dependencies.

### Generating `rock_salt` in the world

- Own configured/placed features `justgoatthings:rock_salt_ore` in three biomes: Frozen Peaks, Jagged Peaks, Snowy Slopes.
- Ore `size 4`, `count 6`: small clusters, no large deep veins.
- Generation runs at the `TOP_LAYER_MODIFICATION` step, after `freeze_top_layer`, using `MOTION_BLOCKING`. The top non-empty block is taken; if it is stone, snow, or ice, it is replaced with `rock_salt`. That leaves air above the deposit rather than fresh snow/ice.
- Clusters are small and sit near the surface/on slopes; a goat can reach them.
- Old chunks are not regenerated; new veins appear only in new chunks.
- Parameters are in `src/main/resources/data/justgoatthings/worldgen/configured_feature/rock_salt_ore.json` and `placed_feature/rock_salt_ore.json`; the biome assignment is `data/justgoatthings/neoforge/biome_modifier/rock_salt_ore.json`.

### Taming

Only a **wild** goat can be tamed.

1. A player **sneaking** while holding `salt_dust` (from `#c:dusts/salt`) or the `rock_salt` item approaches a goat within `tamingInterestRadius` (default 8 blocks).
2. The nearest eligible wild goat becomes interested (`taming1`). There is no vanilla tempting with wheat/salt.
3. The player has `tamingWindowTicks` (default 200 ticks = 10 seconds) to place a `rock_salt` block.
4. The block must be placed by **the same player**. The goat switches to `taming2`, approaches the block, and licks it.
5. Each lick lowers the block's stage by 1. After **2 licks**, the goat becomes tamed.
6. The owner is the player who placed the block. The goat becomes persistent (`PersistenceRequired`) and switches to `FOLLOW_DISTANCE`.
7. One block — one successful attempt for one goat. A player can have only one active taming target at a time.
8. If the block turns to stone on the first lick, taming fails. If it turns to stone on the second, taming succeeds. Failed attempts do not set `taming_used`; spent stages are not returned.

Failures (the goat becomes “offended”, rams with a run-up/charge, and runs away):

- the time window expires;
- the player removes the salt before placing the block;
- the player stops sneaking;
- the player has no salt before placing the block;
- the block is broken before the second lick;
- the block turns to stone before the second lick (on the first lick);
- another player places the block;
- the player leaves/dies/stops meeting the conditions.

The retaliatory ram on failure is an exception to the “sneak + salt = zero rams” rule: it starts even while sneaking with salt. After a failure the goat remains wild and does not start a new taming for a while.

The “sneak + salt” rule: all goats within `shiftSaltRamImmunityRadius` (default 16 blocks) do not select such a player as a ram target. Exceptions are the retaliatory ram for a taming failure, sprinting with salt, and a wild goat on a lead. The rule does not apply to a player with the “Mountain Outcast” effect: taming is impossible for them (see the cursed horn section).

**Sprinting with salt.** If a player is sprinting with salt (`salt_dust` or `rock_salt`) in either hand and comes within `sprintSaltTriggerRadius` (default 6 blocks), an eligible adult goat deterministically starts a ram through the shared combat system: run-up, preparation, hit. The check runs once per `sprintSaltCheckIntervalTicks` (5 ticks), and after a ram `sprintSaltCooldownTicks` (600 ticks) applies. It works only on wild goats (including ones tied to a fence); it does not trigger on tamed goats in any state, including `FOLLOW_PUSH`. The sprint trigger is another exception to the “sneak + salt” rule: it starts a ram even if the player is simultaneously protected (in normal play sprint and sneak are incompatible). If no run-up point can be found, the ram aborts like any other ram. Log: `[forage] SPRINT strike start ...`.

### Tamed goats and their states

The state is stored in NBT and persists across relogs:

- **WANDER** — ordinary wandering, vanilla long jumps, ramming, breeding; does not follow the owner, but when farther than `wanderMaxDistance` (60 blocks) returns to them via safe teleport (see “Wander limit” below).
- **FOLLOW_DISTANCE** — follows the owner and stops at roughly `followDistanceStopDistance` (2.5 blocks), without pushing. After `followDurationTicks` (1200 ticks) it returns to `WANDER`. This is the state immediately after taming.
- **FOLLOW_PUSH** — intentionally pushes the owner via `MoveControl`; does not push while tied to a fence. It has no timer and is not cleared by a goat horn. The goat can leave it on its own via the CLIMB_WANDER mood; feeding salted wheat forces it into `WANDER`. In this state normal ramming, long jumps, and breeding are disabled; panic from damage is not suppressed. A chance ram by a fence-tied goat can start a separate fight with a run-up and override pushing for the duration of the fight.
- **CLIMB_WANDER** — wandering with self-directed climbing: the goat behaves like in `WANDER` (foraging for salt/calcite, fighting, vanilla long jumps and ramming), but once per `climbWanderIntervalTicks` (100 ticks), when it has no forage target, it picks a reachable support above itself and builds a climbing route along walls of the tag. The route must contain either a hanging cell or a jump of 2+ blocks — otherwise it is just walking; on natural ledges, jumps between tagged supports also qualify. During the route, activity `justgoatthings:climbing` prevents ramming/long jumps from overriding it. By default the goat can enter this state on its own via a separate random mood from `WANDER`, `FOLLOW_DISTANCE`, or `FOLLOW_PUSH` (see below); manual entry via NBT (`TamedState:3`) and a command also works, and the state survives a restart.

Additionally:

- In `WANDER` and `FOLLOW_DISTANCE` a tamed goat with two horns can butt; with zero or one horn it cannot.
- Using a goat horn in the air calls the nearest tamed goat of that player within `hornCallRadius` (104 blocks), except goats in `FOLLOW_PUSH`, and switches it to `FOLLOW_DISTANCE` with a new timer.
- **Aggression toward a wandering trader:** once per `traderAggroCheckIntervalTicks` (100 ticks), a tamed goat with a `traderAggroChance` chance (0.35) looks within `traderAggroRadius` (16 blocks) for the nearest `WanderingTrader` or `TraderLlama` and starts a fight through the shared combat system (run-up, hit). After the fight, `traderAggroCooldownTicks` (600 ticks) applies. It works in `WANDER`, `CLIMB_WANDER`, and `FOLLOW_DISTANCE` when the goat has a horn; `FOLLOW_PUSH`, fence leashing, breeding, and startle still suppress the fight. Log: `[forage] FIGHT start ... reason="trader"`.
- Random push “mood”: once per `pushMoodCheckIntervalTicks` (200 ticks), a goat has a `pushMoodChance` (0.01) chance to switch into `FOLLOW_PUSH` from any other state. The state persists until the goat changes it via another mood (climbing), feeding, or a command; fence leashing suppresses following and pushing.
- Random climbing “mood”: once per `climbMoodCheckIntervalTicks` (200 ticks), a goat in `WANDER`, `FOLLOW_DISTANCE`, or `FOLLOW_PUSH` has a `climbMoodChance` (0.01) chance to switch into `CLIMB_WANDER`. This check does not run in `CLIMB_WANDER` itself. The push mood is checked first and has priority; only one transition can happen per tick. Entering `CLIMB_WANDER` is permanent, with no timer, until the state changes (push mood, horn/command, manual NBT, etc.). From `FOLLOW_PUSH` this is the normal self-directed exit.
- Teleport to the owner as part of following works only in `FOLLOW_DISTANCE`/`FOLLOW_PUSH` when the distance is greater than `followTeleportDistance` (12 blocks) or when the path is unavailable. Attempt counts, offsets, and intervals are in the config. Separately from following, the return when exceeding `wanderMaxDistance` works in `WANDER`/`CLIMB_WANDER` (see “Wander limit”).
- **Wander limit:** in `WANDER` and `CLIMB_WANDER` a goat does not stay farther than `wanderMaxDistance` (60 blocks) from its owner. Beyond that it returns via the same safe teleport as following; distance is checked every tick, and teleport attempts are no more frequent than `followTeleportIntervalTicks`. The return is suppressed by fence leashing, being a passenger, a spectator owner, and breeding; if the owner is offline or in another dimension, the limit does not apply. Log: `[taming] WANDER limit ...`.
- **Following onto a roof:** if the owner is above the goat, once per `followClimbPlanIntervalTicks` (40 ticks) the goat tries to build a climbing route to a support near the owner (radii `followClimbGoalHorizontalRange`/`followClimbGoalVerticalRange`, attempt count `followClimbGoalAttempts`). This is done both when the ordinary path is unavailable and when the distance exceeds `followTeleportDistance`; the cell the owner stands in is excluded from targets. The route must contain a hanging cell or a jump of 2+ blocks. If a goat in `FOLLOW_PUSH` jumps into a wall, the route is planned from the last stand cell below it, not only from the rare tick on the ground. While the route is active, the goat does not teleport due to an unavailable path, and the unreachable timer resets. If the owner is above and the goat is already farther than `followTeleportDistance`, it gets a `followUnreachableTeleportTicks` pause to try climbing, and only then does the regular distance teleport fire. If there is no climbing route nearby, the old teleport-by-unreachable-path works as before. The previous suppressions (fence, passenger, spectator, breeding) are unchanged. In `FOLLOW_PUSH` the goat also climbs onto the roof and continues pushing the owner after the route. If the owner is 1 block higher (0.5–1.5 blocks in Y) and no more than 2 blocks horizontally, the goat hops onto the step by itself — including in `FOLLOW_PUSH`.
- **Jump to a high owner:** if the owner is above the goat, the ordinary path is unavailable, and no climbing route is found, the goat tries to jump to them with a vanilla long jump (`LongJumpUtil`) if the height difference is no more than `followJumpMaxHeight` (10), horizontal distance is no more than `followJumpMaxHorizontalDistance` (10.0), and there is a landing platform near the owner. Works in `FOLLOW_DISTANCE` and `FOLLOW_PUSH`. If the arc cannot be built from the current point (for example, the goat is under a platform overhang), it picks a reachable ground point 2–4 blocks horizontally from the owner with no platform above it; the goat walks there (`followJumpApproachTicks`, 120 ticks) and then jumps. The arc angle is searched over 65–90° to land on a platform at heights 6–10 blocks. The jump sets velocity/trajectory like vanilla `LongJumpToRandomPos` and is not interrupted by teleport/climbing until landing. After landing, `followJumpCooldownTicks` applies. If the owner is more than 10 blocks above or the jump is impossible, normal behavior remains: climbing/teleport/wandering.
- Teleport does not happen for a passenger (boat/minecart), a fence-tied goat, a dead/spectator owner, another dimension, or during breeding.
- Fence leashing (`LeashFenceKnotEntity`) suppresses following, teleport, and pushing. After unleashing, the state persists.
- A fence-tied tamed goat roams freely within the lead radius: the state persists, but it uses ordinary `WANDER` activities (wandering, long jumps, ramming).
- Such a goat does not select mobs as ram targets, but it can target players. Once per `leashedRamCheckIntervalTicks` (200 ticks) with a `leashedRamChance` (0.4) chance it looks for the nearest player within `leashedRamTriggerRadius` (7.0) (not spectator, not under “sneak + salt”) and on success starts a ram through the shared combat system; this works both in `FOLLOW_PUSH` and while tied to a fence. If a ram at a player starts (chance-based or vanilla), the lead snaps via `dropLeash()`: the lead item drops, log `[leash] BREAK ... reason=leashed_strike|ram_player`. The goat's state persists; after the lead snaps the ram finishes, then the state's action resumes. Ram log: `[forage] LEASHED strike start ...`.
- A lead tied to a player/mob, not a fence, does not suppress following.
- **Wild goat on a lead.** If a player puts a lead on a wild adult goat (holder is a player, not a fence), the goat does not start taming or following. If it is not busy with taming/offense/fighting/climbing/breeding and is not a passenger, the goat is launched upward to `wildLeashJumpHeight` (default 10 blocks), and the player later, after `wildLeashPlayerLaunchDelayTicks` (4 ticks), with multiplier `wildLeashPlayerLaunchMultiplier` (1.0). After `wildLeashLaunchDelayTicks` (10 ticks) the lead snaps (`dropLeash()`, item drops), the goat homes in on the player at `wildLeashAirRamSpeed` (0.8), and rams them in the air through the shared combat system. After the hit (or `wildLeashAirRamTimeoutTicks` timeout) the goat becomes offended and flees via the existing mechanic. Logs: `[leash] WILD launch ...`, `[leash] WILD player launch ...`, `[leash] WILD air ram start ...`, `[leash] BREAK ... reason=wild_leash`, `[forage] FIGHT ram ...`. The lead ram is another exception to the “sneak + salt” rule. A fence-tied wild goat does not start the scenario; if the lead is removed or changes holder before the air ram starts, the scenario aborts. Kits and tamed goats do not participate in the scenario.
- A tamed goat can be milked; there is no separate “sit” mode.
- A kit of a tamed pair is born tamed, with an owner and `PersistenceRequired`.

### Goat startle

When startled, a goat falls onto its side, freezes, and lies still for `startleDurationTicks` (default 60 ticks = 3 s), then gets up and returns to normal activity. This is a separate server transient state (`GoatStartle`, activity `justgoatthings:startled`). The pose is synced via the `Pose.SLIDING` marker; the client renderer rotates the model onto its side. Hitbox is unchanged; no new textures or dependencies.

- **Events** and chance `startleChance` (default 0.7), with a separate roll per event per goat:
  - a snowball hit;
  - lightning striking the goat or a bolt within `startleLightningRadius` (default 6 blocks); one roll per bolt;
  - an explosion within `startleExplosionRadius` (default 32 blocks) of the goat — it does not have to hit the goat; one roll per goat per explosion;
  - a successful air ram by a wild goat on a lead against a player in the `WildGoatLeash` scenario — only after a hit, not after a timeout.
- **Taking damage** — a separate trigger with `startleDamageChance` (default 0.1): damage to a goat **not from a player** and not from already handled events (lightning, explosion, snowball) rolls this chance once per damage event. Damage caused by a player (melee hit or their projectile) does not start a damage startle; a direct melee hit triggers a separate “ram and flee” reaction (see below). Thus one explosion/bolt/snowball does not produce two rolls.
- If a goat is already startled, new events do not start, extend, or reset it. A dead/removed goat does not start a startle.
- During a startle, activity `justgoatthings:startled` takes priority over fighting, taming, `FOLLOW_*`, `CLIMB_WANDER`, foraging, herd, and wild-leash. Movement, ramming, licking, fights, following, pushing, climbing, and the lead scenario stop. `WALK_TARGET`/`LOOK_TARGET`/`PATH`/`RAM_TARGET`, navigation, and `MoveControl` are cleared; interrupted fights, rams, forage targets, climbing routes, and follow-jumps do not resume.
- `TamedState`, taming/offense state, herd, patience, and health are preserved. After getting up, the goat resumes its state behavior: `FOLLOW_PUSH` pushes again, `FOLLOW_DISTANCE` follows again, `WANDER`/`CLIMB_WANDER` resumes normal activity. If a startle triggers in midair, the goat remains lying until it lands (the timer starts at the trigger, but getting up in midair is not allowed).
- `WildGoatLeash` scenario: after a successful hit, a startle roll is made. If it triggers, the goat does not become offended and does not flee; it falls/lies/gets up and returns to normal life; `offendedUntil`, which `performFightRam` might have set due to ignoring protection, is cleared. If the startle does not trigger, the previous behavior applies: offense and flight. An air ram timeout does not trigger a startle.
- If a startle interrupts an active wild-goat-on-a-lead scenario, the lead snaps (`reason=startle`) so the scenario does not immediately restart after getting up.
- Startle is not written to NBT: after a relog the goat simply stands in a normal pose; `TamedState` and other persisted data are untouched.
- Logs: `[startle] START goat=... source=leash|lightning|explosion|snowball|damage duration=... until=...`, `[startle] END goat=... source=... tick=...`, `[startle] SKIP goat=... source=... reason=roll|damage_roll|already_startled|dead_or_removed`.

### Reaction to a direct player hit

- A direct melee hit by a player on a **wild adult** goat does not trigger a damage startle (player damage is excluded from `startleDamageChance`).
- The goat becomes offended: if the player is within `offendedButtRadius`, it rams them through the shared combat system, then flees. The ram ignores “sneak + salt”, like the retaliatory ram for a taming failure. The current fight/climbing route is interrupted, and the block taming session and wild-leash are reset. Logs: `[taming] HIT OFFENDED start ...`, `[forage] HIT strike start ...`.
- The reaction works only for wild adult goats. Tamed goats and kits do not respond to a hit with a ram/flight. Projectiles (arrows, snowballs) do not trigger a damage startle and do not trigger the “ram and flee” reaction either.
- Repeated hits during an already started retaliatory ram do not restart the run-up: the goat continues the fight. After the ram hits, the offense is extended, so the goat still flees. If the goat is already lying in a startle from another event, the reaction does not start.

### Horns

- Right-clicking a goat with 0/1 horn with a **goat horn** installs one horn on the missing side; the item is consumed.
- A second right-click installs the second horn. If the goat already has two horns, the item is not consumed.
- Vanilla horn loss when ramming blocks in `#minecraft:snaps_goat_horn` is preserved.
- A tamed goat **with no horns** cannot butt. A tamed goat with one horn can butt players and mobs again, like a wild one; with two horns too. Vanilla horn knock-off when ramming a block in `#minecraft:snaps_goat_horn` is preserved: after losing a horn, a tamed goat with the remaining horn continues to butt and can knock off the second horn.
- Using a horn in the air calls the goat (see above), while right-clicking a goat with a horn installs a horn.
- **Horn sharpness.** Each horn has its own sharpness from 0 to `hornMaxSharpness` (default 12). The default value for both horns is given by `hornDefaultSharpness` (default 3 — vanilla ram damage 2). It is stored on the goat in `SynchedEntityData` and NBT (`LeftHornSharpness`/`RightHornSharpness`, plus `LeftHornInstalled`/`RightHornInstalled` to distinguish a natural horn from one installed by a player), and on a removed horn in `CUSTOM_DATA` of the `minecraft:goat_horn` item (`HornSharpness`, `HornSide`, `HornGoat`, `HornItemUuid`). Values are stored in hundredths of a point (0..1200 at maximum 12) to support fractional sharpening steps; old saves in whole points migrate by multiplying by 100. Old saves without sharpness fields and a new/vanilla horn without the tag receive this default value, not the maximum. Right-clicking a goat with a missing horn with a horn transfers the item's sharpness to that horn (including on a wild goat; natural horns are unchanged).
- **Horn shears** (`horn_shears`, durability 12). Right-clicking **your own tamed adult** goat with a horn cuts off one horn, gives a horn item with the same sharpness, and costs 1 durability. If there are two horns, the duller one is cut; on a tie, the left one. A kit and a hornless goat are a no-op with no durability cost and no ram. Right-clicking a wild goat or someone else's tamed goat does not cut a horn, does not spend durability, and starts the existing “ram and flee” reaction (`[taming] HIT OFFENDED start` → `[forage] HIT strike start`); for a tamed goat this is the same ram path but without becoming wild.
- **Horn whetstone** (`goat_whetstone`) is a non-full block with its own model and mod textures, no vanilla repair/enchanting GUI. Shape and collision follow the model silhouette, and the block does not block light and interaction like a full cube (`noOcclusion`); you can walk through the empty part of the silhouette. Right-clicking with a removed horn (item `minecraft:goat_horn`) sharpens it by a random `hornSharpenPercentMin`–`hornSharpenPercentMax` percent (default 6–10% of maximum) per right-click, not above 100%; horn durability is not spent. Sharpness is stored in hundredths of a point, so the step is fractional: at maximum 12, one right-click gives roughly 0.72–1.2 points. Old values in whole points are converted to hundredths on load (3 → 300). The whetstone has durability `whetstoneDurability` (default 16); each sharpening has a `whetstoneWearChance` (default 0.5) chance to spend 1 point, even in creative. The remainder is split into 3 equal visual stages (`wear=0/1/2`): intact, chipped, heavily chipped. At 16 these are 16–11, 10–6, and 5–1. At zero the block breaks without dropping, like an anvil. Durability is stored in `GoatWhetstoneBlockEntity` (NBT `Durability`), and the stage is in the blockstate, so it is visible to the client without syncing. An old block without a block entity is treated as full until the first sharpening. Logs: `[horn] WHETSTONE wear durability=<n>/<total> stage=<0|1|2>`, `[horn] WHETSTONE BREAK pos=<x>,<y>,<z>`.
- **Natural horns of a wild goat.** Horns a wild goat spawned with always stay at default sharpness: they do not dull after rams and cannot be sharpened (they cannot be cut with shears on a wild goat). If the player knocks off such a horn and installs a sharpened `minecraft:goat_horn` item on the missing side, the horn receives the item's sharpness, becomes “installed”, and then dulls as usual — this is how a player can deliberately make a wild goat a killer. Taming preserves the current horn sharpness; after taming the goat behaves like a normal tamed goat — its horns dull and can be sharpened via shearing and the whetstone.
- **Sharpness damage.** By default the new formula replaces damage for all rams: `hornFullSharpnessDamage × sharpness / hornMaxSharpness` (at defaults: 2 damage at sharpness 3, 8 at 100%, 0 at 0%). At 0% a ram still pushes and plays sound. This is wired into shared fights (`GoatForage.performFightRam`), ride rams, and vanilla rams (`RamTarget`); dulling is called from the same places. The switch `hornSharpnessDamagesAllRams=false` leaves the new formula only for ride rams and returns regular fights to the old damage.
- **Dulling.** After each successful ram, with a `hornDullChance` (0.9) chance the used horn's sharpness drops by 1. Natural horns of wild goats do not dull; dulling works on a tamed goat and on any horn installed by a player. With two horns, the horn with higher sharpness is used; on a tie, the horn that can dull is preferred, otherwise the left one, so two equal horns of a tamed goat wear out in turn. Damage 0 from zero sharpness does not dull the horn again; if damage is zeroed by horn caps, dulling, on the contrary, continues.
- **GUI and Jade.** In the goat inventory (Shift+right-click with an empty hand / E while riding), two sharpness bars are drawn next to the model — left and right; a missing horn draws no bar. Hovering shows the percentage, the same as in the Jade goat tooltip; formatting is shared (`GoatHorns.sideTooltip`). The bar color changes from green to red. **Jade shows sharpness lines only for tamed goats**; for wild goats horn parameters are not sent or displayed.
- **Logs:** `[horn] SHEAR goat=<uuid> horn=left|right player=<name>`, `[horn] SHEAR DENIED goat=<uuid> player=<name> reason=wild|not_owner`, `[horn] DULL goat=<uuid> horn=left|right sharpness=<n>-><n-1> ram=<type>`, `[horn] SHARPEN source=whetstone itemUuid=... goat=<uuid|null> horn=left|right sharpness=<n>`, `[horn] DAMAGE goat=<uuid> sharpness=<n> effectiveDamage=<d>`.

### Horn caps `goat_horn_caps`

- The item `justgoatthings:goat_horn_caps` is crafted as `- lime_dye - / - slime_ball - / goat_fur goat_fur goat_fur`, stacks to 1, and has no durability (not Damageable). It is in the mod's creative tab, has an item definition and a tooltip.
- **Tamed goat inventory.** In the goat inventory screen (Shift+right-click with an empty hand / E while riding), next to the saddle and boots slots there is a **“Caps”** slot with a vanilla placeholder slot icon. The slot accepts only `goat_horn_caps`, only on a tamed adult goat owned by the player, and only if the goat has at least one horn. A completely hornless goat does not accept the item. The slot is unavailable if the screen of someone else's goat is unavailable; there is no separate path for someone else's goat.
- **Storage.** The item lives in the goat's server slot as a real `ItemStack`; NBT stores it in `HornCapsItem`. On a wild goat this same stack is an internal invisible slot. On taming there is no separate transfer: the same goat starts showing this stack in the “Caps” slot. The `HornCapped` flag is synced via `SynchedEntityData` and is always derived from the item's presence; there is no separate NBT flag.
- **Right-click equipping.** Right-clicking an adult wild goat with a horn with `goat_horn_caps` puts one item into the internal slot and consumes it from the hand. Shift+right-click with caps works on **any** adult goat with a horn: wild or tamed, including someone else's. On a tamed goat it is a normal equip with no offense reaction (log `wild=false`); at the same time it is available through the slot. A regular right-click on a tamed goat with caps in hand does nothing — without Shift the slot/regular interactions remain. Immediately after putting caps on a **wild** goat, it uses the existing offense reaction: `[taming] HIT OFFENDED start ... reason=horn_caps` → `[forage] HIT strike start ... reason=horn_caps`, gets angry, and rams the player (if within `offendedButtRadius`). On a hornless goat, a kit, or an already capped goat, right-click is a no-op and the item is not consumed.
- **Damage.** While the item is in the slot (internal slot on a wild goat), `HornCapped=true` and the final damage of any ram is 0. The zeroing is at the shared `GoatHorns.ramDamage` point **after** sharpness and all multipliers, including the ride `rideRamDamageMultiplier`; knockback, impact sound, and the rest of the reaction remain. Sharpness still dulls and sharpens by normal rules: caps do not freeze the sharpness system. Removing the caps immediately restores damage based on current sharpness.
- **Horn protection from `#snaps_goat_horn`.** While caps are worn, a ram into a block from the tag does not knock off a horn: the shared `Goat.dropHorn()` returns `false` when caps are present and does not touch horns. Instead of a horn dropping, green slime particles (`minecraft:item_slime`) appear above the goat, and `[horn] HORN SNAP BLOCKED ... caps=true` is logged. This works for both vanilla and ride rams: both horn-knock paths go through `dropHorn()`. The caps themselves are not consumed and do not fall off.
- **Dropping from a wild goat.** After each successfully counted ram by a capped wild goat, two chances are rolled independently: normal dulling (`hornDullChance`) and caps dropping (`hornCapsDropChance`, default 0.6, range 0..1). If the second chance triggers, the stored stack is cleared and a real `ItemEntity` drops next to the goat; log `[horn] CAPS DROP goat=<uuid> reason=ram`. On a tamed goat the drop chance does not apply — caps are removed only manually from the slot (or drop when the goat dies, like the saddle and boots).
- **Visuals.** Each existing horn renders a separate translucent green cap layer; a one-horned goat has it on only one horn. The layer uses the synced `HornCapped` and its own texture `textures/entity/goat/goat_horn_caps.png`; it is not drawn on kits. **Fresh Animations/EMF:** the layer takes poses and real cube bounds of live `left_horn`/`right_horn` parts from the current renderer model (vanilla or replaced by EMF) and builds the cap from those bounds with a `+0.25` unit offset per side; therefore caps follow animations and fit the actual horn geometry without using the EMF API. The finished model is cached by the bounds set and is not rebuilt every frame. If such parts/cubes are not present in the model, the previous standalone fallback is used.
- **Jade.** With `HornCapped=true`, the goat tooltip gets the line “Horns capped”. On a tamed goat it appears next to the sharpness lines; on a wild goat sharpness lines are still hidden, but the caps line is shown.
- **Logs:** `[horn] CAPS ON goat=<uuid> player=<name> wild=true|false`, `[horn] CAPS DROP goat=<uuid> reason=ram`, `[horn] CAPS OFF goat=<uuid> player=<name>` (when voluntarily removed from a tamed goat's slot).
- **Additionally:** when a goat dies, caps drop as an item so equipment is not lost. This is not considered a voluntary removal and no `CAPS OFF` is logged.

### Player goat horns `goat_horns`

- `justgoatthings:goat_horns` is a decorative head item: recipe `H H` from two `minecraft:goat_horn`, stack size 1, equipped into the head slot by right-clicking. It is not armor: it has no equipment asset, and armor/protection do not change.
- In the inventory it displays a 3D model (a pair of horns from the source model) with texture `textures/item/goat_horns.png`; on the head it uses the same texture from `textures/entity/goat_horns.png`. The side group `bone` from Blockbench is not brought into the mod.
- **Patience.** While the item is in the head slot of the tracked player, ordinary wild goats accumulate patience more slowly (`goatHornsPatienceMultiplier`, default 0.5 — twice as long), while a herd mother accumulates it faster (`goatHornsMotherPatienceMultiplier`, default 2.0 — twice as fast). The deadline and “Alert” threshold do not change; only the accumulation speed changes. The “sneak + salt” rule still freezes the counter. If the horns are removed, the speed returns to normal.
- **Model and FA.** The horns are a standalone player layer, not part of `player.jem`. The layer takes the live pose and cube bounds of the head from the current model (`EMF_head` with Fresh Animations), so it follows FA Player Extension animations and does not require EMF. Cube bounds in the model are in pixels (1/16 of a block), while `PoseStack.translate` works in blocks, so the cube offset is converted by dividing by 16. Without this conversion, with FA Player Extension the horns flew roughly 24 blocks from the head and looked absent/hidden in the head. The reference head from Blockbench is not brought into the mod.
- **Check:** craft it, equip it with right-click/the head slot, see the 3D icon and horns on the head in third person; test in vanilla and with FA Player Extension; compare time to “Alert”/ram with and without horns on a regular goat and on a herd mother; test removing the horns.

### Salted wheat and breeding

- `salted_wheat` works only on tamed goats:
  - puts an adult goat into love mode;
  - speeds up a kit's growth;
  - always heals any tamed goat (including one already in love, or an adult that currently cannot breed) by `healAmount` (default 1 HP = half a heart) if it is hurt. If an adult goat cannot breed but is hurt, salted wheat is spent on healing.
- Works for any player, not just the owner.
- **Right-click never mounts.** Salted wheat handling comes before the mount branch. If wheat is in the interaction hand, feeding uses it; if the interaction hand is empty, the player is not sneaking, and wheat is in the offhand, feeding takes it from there. When there is nothing to feed (full health, not in love, not in `FOLLOW_PUSH`), the interaction is still consumed and does not fall through to mounting, even on a saddled goat. An empty hand and salt on a stick still mount.
- Does not work on wild goats and is not consumed.
- In `FOLLOW_PUSH` breeding does not start (the goat is busy pushing).
- Feeding salted wheat to an adult tamed goat in `FOLLOW_PUSH` forces it out of pushing into `WANDER` and clears follow tracking/movement. This works at full health and during the love cooldown: the item is consumed and the eating sound plays. If the goat can fall in love, it gets `InLove` and is healed; if hurt, it is healed; if both, both effects are preserved. Log: `[taming] FEED leave push ...`. Re-entering `FOLLOW_PUSH` on the same tick is prevented: the next push-mood check is no earlier than `pushMoodCheckIntervalTicks`. For kits the behavior is unchanged (only growth/healing).
- Tamed goats breed with each other; wild goats do not breed at all in this mod.
- A kit inherits the owner of the parent that created it; with different owners, the one who finished breeding first.
- `salted_wheat` is not a temptation, does not stop a ram, and does not start interest.

### Salted bread

- Recipe: 3 `justgoatthings:salted_wheat` in a horizontal row → 1 `justgoatthings:salted_bread` (like regular bread, but with salted wheat instead of wheat).
- Player food: 6 hunger and saturation 7.2 (vanilla bread is 5 and 6), so slightly more filling. Eaten only when hunger is not full, like regular bread.
- When eaten by a player, applies **Hunger I for 10 seconds** (200 ticks).
- Right-clicking a **wild goat** (adult or kit) or **your own tamed goat** with salted bread instantly kills it (like a cookie on a parrot). The item is consumed; it is not feed, does not heal, and does not start taming.
- **You cannot poison someone else's tamed goat.** If a player right-clicks a tamed goat owned by someone else with salted bread, the goat does not die and instead gets the same “offense → ram → flee” reaction as a direct hit (`HIT OFFENDED start ... reason=salted_bread`); the bread is **not consumed**. If the target is a kit of someone else's goat, there is no ram (as with a normal hit on a kit), but the bread is also not consumed and the goat does not die.
- **Check:** player A tames a goat; player B (not the owner) right-clicks that goat with salted bread — the goat is alive, the bread remains in the hand, the goat becomes offended and tries to ram (log `reason=salted_bread`). Then with the same bread: owner A kills their goat, and any player kills a wild goat — in those cases the item is consumed and the goat dies.

### Searching for and licking salt/mountain calcite

- Searching is a **primary activity** of a wild goat: it spends most of its time looking for salt/calcite, while ordinary vanilla wandering and long jumps are rare breaks.
- Search cycle: `forageSeekDurationTicks` (600 ticks) of active searching and `forageRelaxDurationTicks` (100 ticks) of rest; phases for different goats are offset by entity id. In the active phase without a target, the goat slowly looks around and makes short search moves instead of just standing idle.
- Goats search for `justgoatthings:mountain_calcite` and `justgoatthings:rock_salt` (for the latter, `stage > forageSaltMinStage`, default `stage > 1`). Regular `minecraft:calcite` and `depleted_calcite` are not targets.
- The target is also searched in wall-enclosed spots: if it can be reached from an adjacent cell (a support or a hanging cell next to a tag wall), it is considered reachable. A goat hangs on the wall cell, licks it, and after the visit is released and falls.
- Searching is not every tick: once per `forageSearchIntervalTicks` (80 ticks), radius `forageSearchRadius` (10 blocks), vertical radius 4. The nearest eligible block is chosen; unreachable/exhausted targets are temporarily excluded.
- They search and lick: wild goats (if not being tamed) and tamed goats in `WANDER`/`CLIMB_WANDER`.
- In `FOLLOW_DISTANCE` and `FOLLOW_PUSH`, searching does not start and the target is cleared.
- A block with an active taming session (`TamingSession`) is not consumed by normal licking.
- A block under snow/snow layers is considered reachable, but snow is removed **only from under the goat itself**: it must stand on the snow above the block, then digs snow one block at a time under itself with interval `forageSnowDigIntervalTicks` (10 ticks), looking down at the target. Snow is not removed at a distance. Snow depth is limited by `forageMaxSnowDepth` (4). The goat does not remove ice.
- Before digging snow under itself and before licking from above, the goat **centers on the block** (tolerance `forageCenterTolerance`, speed `forageCenterSpeed`): standing on the border of two blocks, it does not dig or lick until it first moves to the center. This eliminates “digging between blocks” and licking from the edge.
- If the goat dug snow under itself and remains in a pit after the visit (depth >= `forageSelfBuriedJumpMinDepth`, default 1), with `forageSelfBuriedJumpChance` (0.6) it enables the vanilla `LONG_JUMP` activity for 200 ticks: the goat chooses a target outside the pit by itself and jumps out with a vanilla long jump. If the chance does not trigger, it stays in normal behavior (searching/climbing).
- Licking happens once per `forageLickIntervalTicks` (20 ticks), at a distance up to `forageLickDistance` (1.8 blocks; effectively adjacent or from above), not from 3 blocks away.
- `rock_salt` loses 1 stage per lick, but normal licking does not lower it below `forageSaltMinStage` (default 1). Mountain calcite becomes `depleted_calcite` per lick with a `calciteDepleteChance` (0.33) chance.
- Normal licking **does not start or advance taming** and does not touch `taming_used`.
- Each successful lick (normal or during taming) has a `lickHealChance` (0.5) chance to heal the goat by `healAmount` (1.0 HP = half a heart). Healing is not applied at full health.
- Per visit, the goat makes: on mountain calcite, no more than `forageLicksPerVisit` (4) licks; on salt, randomly from `forageSaltLicksMin` (1) to `forageSaltLicksMax` (3) licks. Then the block gets a personal cooldown `forageVisitCooldownTicks` (600 ticks).
- After a vein: when `forageVeinBlocks` (2) blocks have been eaten within `forageVeinRadius` (default 5 blocks) (the count is shared by all goats), the whole area gets a shared licking ban for `forageVeinCooldownTicks` (600 ticks). While the ban is active, no goat selects targets there; the goat looks for another vein. Log: `[forage] VEIN lock ...`.
- Vein conflict: two goats are considered contesting the same vein if their targets are within `forageVeinRadius` and belong to the same resource (salt or calcite). This lets goats fight over different blocks of the same vein.
- Searching is also disabled while a passenger, fence-tied, in `InLove`/breeding, taming, or offended.

### Climbing vertical surfaces

- A goat climbs only blocks in `#minecraft:goats_spawnable_on`. In 26.1.2 the tag contains `#minecraft:animals_spawnable_on` (only `grass_block` there), `minecraft:stone`, `minecraft:snow`, `minecraft:snow_block`, `minecraft:packed_ice`, and `minecraft:gravel`. There is no own block tag; calcite, diorite, regular `ice`, and `rock_salt` itself are not in the tag and are not used as climbing walls.
- Climbing is enabled in three cases: (1) the goat is searching for salt/calcite and the approach point is above the goat, and ordinary pathfinding could not reach it (three failed path checks in a row); (2) a tamed goat in `CLIMB_WANDER` with no forage target picks a support above itself; (3) a tamed goat in `FOLLOW_DISTANCE`/`FOLLOW_PUSH` cannot reach the owner by an ordinary path and the owner is above the goat. Ordinary wandering in `WANDER`, ramming, fights, taming, and licking from reachable ground use the previous paths and are unchanged.
- The route is built by a custom local A* over a 3D grid (`climb`): ordinary stand cells (`STAND`) and hanging cells next to a tag wall (`HANG`). Horizontal walking and stepping up one block remain normal; vertical ascent goes along the tag wall. A `HANG` node is an air cell next to a tag block; the goat grabs it.
- Movement is in bursts: a short vertical jump to the next hanging cell, then a pause `climbBurstIntervalTicks` (default 10 ticks), then the next burst. There is no continuous “spider” climb. From a hanging cell the goat pulls itself onto a solid top/ledge within `climbMaxJumpBlocks` (default 3 blocks).
- Climbing pose: while the goat is on a wall, in a burst, or pulling up, it smoothly turns toward the wall and lies horizontally with its legs toward it. Turn speed is `climbTurnSpeedDegreesPerTick` (15°/tick). The hitbox is not scaled: the cross-section of a standing goat is used — width stays the same (0.9 for an adult), height becomes equal to width (0.9), so the goat fits through a 1-block-high opening. During ordinary walking toward the wall and along ledges the goat stays upright. Logic and dimensions are server-side; the model tilt is client mixins `GoatClimbRendererMixin` and `GoatModelMixin`. The tilt is stored in the climbing state and applied after the vanilla look control: otherwise `LookControl` overwrites `xRot`/`yRot` every tick, and the goat cannot accumulate to 90°.
- Jumping over blocks that are not climbable: a higher hanging cell is taken only when intermediate wall cells are not hanging (i.e., a block outside the tag is being jumped over). Example `stone → stone → ice → stone → diorite → salt` goes like this: two stones — in bursts; ice is skipped by grabbing the next stone above; then a jump onto the top of the salt. Tagged step supports also allow jumping over an intermediate non-tag block; a wall made entirely of non-tag blocks is not climbed.
- Access to mountain calcite and salt: since they are not in the tag, the goat climbs a neighboring stone/gravel/grass/snow block/`packed_ice` and gets onto the top of mountain calcite/salt (or an adjacent ledge). If the target is surrounded by blocks and not open from above, but there is a hanging cell next to a tag wall on the side, the goat grabs it, licks the salt/mountain calcite, and after the visit is released and falls. Mountain calcite does not become a “climbable” block; there is no custom salt tag.
- The route and climbing state are stored only in server memory and are not written to NBT. After a relog the goat simply builds the route again. If the route fails (target disappears, goat is tamed, is leashed, state changes, etc.), the goat stops holding the wall and falls; the fall deals vanilla damage (reduced by 10 for goats), so height matters. Zero fall damage is intentionally not introduced: the goat can be healed by licking salt/calcite or with salted wheat.
- During an active climbing route, fights do not start (the goat cannot fight on a wall), and `RAM`/`LONG_JUMP`/`IDLE` do not override the route. Stopping the forage activity when switching to climbing does not cancel a `CLIMB_WANDER`/`FOLLOW` route; only the forage route is cancelled.
- Logs: `[climb] START ... purpose=FORAGE|CLIMB_WANDER|FOLLOW ... path=[...S/H...]`, `[climb] HOLD` (holding on a hanging target), `[climb] DONE`, `[climb] FAIL ... reason=...`, `[climb] NO ROUTE ...` (for forage routes).

### Goat fights

Vein fights happen only between wild adult goats whose targets are within `forageVeinRadius` (default 5 blocks) and belong to the same resource (salt or mountain calcite); tamed goats do not join vein fights.

- **For `rock_salt`:** once per `conflictCheckIntervalTicks` (40 ticks), chance `conflictFightChance` (0.25) per pair, cooldown `conflictFightCooldownTicks` (1200 ticks).
- **For calcite:** the same rules, but chance `calciteConflictFightChance` (0.08), i.e. noticeably rarer.
- **Random fights outside a vein:** adult wild/tamed goats in `WANDER`/`CLIMB_WANDER`, not busy licking, taming, following, leashed, or breeding. Check once per `randomFightCheckIntervalTicks` (200 ticks), chance `randomFightChance` (0.005), partner within `randomFightRadius` (8 blocks), cooldown `randomFightCooldownTicks` (2400 ticks).
- Two tamed goats of the same owner do not fight. Tamed goats with 0 horns do not participate; with one horn they do. Wild goats with 0/1 horn follow vanilla rules.

Fight:

- run-up 4–7 blocks;
- if no run-up point can be found (no reachable support within 4–7 blocks around the target), the goat rams **without a run-up** from its current position — the fight is not cancelled. Log: `FIGHT charge ... withoutRunUp=no ram start position|ram start unreachable`;
- 20 ticks of preparation;
- speed 3.0;
- damage `ATTACK_DAMAGE` (2 for an adult goat);
- knockback 2.5;
- sound `GOAT_RAM_IMPACT` (or the screaming variant);
- damage/blocking/knockback/effects repeat vanilla `RamTarget`.

A fight ends after `fightDurationTicks` (200 ticks), when distance exceeds `fightBreakDistance` (12 blocks), on the opponent's death/removal, on a state change (taming, following, etc.), fence leashing, entering a vehicle, or starting breeding. After the fight both participants get a cooldown.

Vanilla ram conditions are unchanged: the custom fight uses a separate activity and its own targets, so vanilla goat rams against players/mobs and horn loss work as before.

### Goat crowding and crowd brawl

- If several **wild adult** goats (not tamed, not kits) keep touching hitboxes for `crowdContactTicks` (default 100 ticks = 5 seconds), they start a crowd brawl. A hitbox separation no longer than `crowdContactGraceTicks` (default 20 ticks = 1 second) does not reset the timer; a longer gap counts as leaving and resets contact.
- This works anywhere, not only near salt/calcite. Goats in a fight, startled, in a lead scenario, tamed goats, and kits do not participate in the contact group.
- All participants get different opponents in a circle, so they ram simultaneously (directed fights, not just mutual pairs). Each fight uses the regular combat system with a 4–7 block run-up and a fallback ram without a run-up.
- After all crowd fights end, the nearest available `rock_salt` block (stage above `forageSaltMinStage`, not a taming session) or `mountain_calcite` to the crowd center within `crowdBlockClaimRadius` (default 16 blocks) and vertical `forageSearchVerticalRadius` is chosen. One participating goat (closest to the block and able to forage) gets that block as its current target, and the block is claimed for it alone for `crowdBlockClaimTicks` (default 1200 ticks) — other goats do not select it.
- After a brawl, the shared cooldown `crowdBrawlCooldownTicks` (default 1200 ticks) applies. The minimum number of goats to start is `crowdBrawlMinGoats` (default 2), and the contact check interval is `crowdCheckIntervalTicks` (default 5 ticks).
- Logs: `[crowd] BRAWL center=... goats=[...]`, `[crowd] WINNER goat=... block=...`, `[crowd] NO BLOCK ...`, `[forage] CROWD claim goat=... block=...`, `[forage] FIGHT start ... reason="crowd brawl"`.
- Contact, fight, and block claim state is transient and is cleared on server start/stop. If there is no salt/calcite nearby, the fight still happens, but no block is claimed.

### Wild goat patience

- Only wild adult goats participate. Kits and tamed goats are not tracked.
- The goat tracks the nearest player within `patienceTriggerRadius` (6.0) in any state: forage, waiting, taming, offended, leashed, fighting, breeding. The timer is not tied to the forage cycle; short pauses (rest, self-buried jump) do not freeze or reset it.
- `patienceTicks` increases by `patienceCheckIntervalTicks` (10) once per interval. On reaching `patienceAlertThresholdTicks` (400 = 20 s), the goat looks at the player and plays a warning sound once per `patienceAlertSoundIntervalTicks` (60); searching/licking is not interrupted.
- While the tracked player is jumping, the accumulation step is multiplied by `patienceJumpTickMultiplier` (2.0); when they stop jumping, the normal step returns. The “sneak + salt” protection still freezes the counter.
- If the tracked player wears `goat_horns`, the step for an ordinary wild goat is multiplied by `goatHornsPatienceMultiplier` (0.5), and for a herd mother by `goatHornsMotherPatienceMultiplier` (2.0). The multiplier is applied after the jump multiplier; the deadline and “Alert” threshold do not change. See “Player goat horns”.
- The deadline is picked randomly when tracking starts: from `patienceDeadlineMinTicks` (400 = 20 s) to `patienceDeadlineMaxTicks` (600 = 30 s) and saved in `JustGoatPatience.DeadlineTicks`. On reaching the deadline the goat starts a ram through the combat system: run-up 4–7 blocks, preparation, hit. If no run-up point can be found, the goat rams without a run-up from its current position (see “Goat fights”). Damage/knockback/sound come from `performFightRam`. The run-up point is searched by support under the player (including if they are jumping) and, if there are no straight lines, along a ring 4–7 blocks around them.
- After a hit, `patienceTicks` is cleared and `patienceCooldownTicks` (400) is set for the (goat, player) pair. If the ram is interrupted (player left/protected), the cooldown is not set, but the search target is already cleared and the timer starts over.
- If the player leaves the radius or the nearest player changes, the timer resets. It also resets if the goat stops being a wild adult (is tamed). Fighting, taming/offense, leashing, and breeding do not reset or freeze the timer. If at the deadline the goat is a passenger, in love, or fighting, the ram starts as soon as that state ends; the counter stays at the deadline.
- **Sneak + salt:** while the player is protected, the counter does not grow, but accumulated progress is not reset; the hit at the deadline is blocked. Immunity is also checked immediately before the hit, so the ram does not happen if the player starts sneaking during the run-up.
- A herd mother is less patient with a player than a regular goat: fixed deadline `herdMotherPatienceDeadlineTicks` (default 300 ticks = 15 s vs. 20–30 s for a regular goat) and its own “Alert” threshold `herdMotherPatienceAlertThresholdTicks` (200 ticks = 10 s). Patience radius is `herdMotherPatienceTriggerRadius` (8.0).
- Logs: `[patience] ALERT goat=<uuid> player=<name> ticks=<n>`, `[patience] STRIKE goat=<uuid> player=<name>`, `[patience] RESET ... reason=<...>`.

### Wild goat herds

- A group is a shared `herdGroupId` (UUID) on each goat; the member list is rebuilt by scanning loaded goats with the same UUID. Tamed goats do not participate in herds.
- When an adult wild goat spawns naturally, with `herdMotherSpawnChance` (0.15) it becomes a herd mother: it gets `HerdMother`, a new group, and a random number of kits (`herdMotherChildCountMin`..`Max`, default 1–4) within `herdMotherChildSpawnRadius` (3.0). Kits are ordinary wild kits with the same `herdGroupId`.
- Kits follow their living mother at `herdMotherChildFollowDistance` (default 3.0 blocks) until they grow up. While they are in the herd with their mother, they do not search for salt/calcite, do not fight, and do not wander on their own. After growing up they become ordinary goats of the same group if the mother is still alive; the group persists.
- A free wild adult goat once per `herdFormationCheckIntervalTicks` (200) may join an existing group within `herdJoinRadius` (6.0) with `herdJoinChance` (0.05) if the size is less than `herdMaxSize` (5), or form a new group with the nearest free goat within `herdFormationSearchRadius` (10.0) with `herdFormationChance` (0.02). Free means: no group, not fighting/taming/targeting, not leashed, not in love.
- A group member moves toward its nearest neighbor if that neighbor is farther than `herdCohesionDistance` (6.0). Foraging for salt/calcite, vein fights, and climbing to a vein take priority over the separate `justgoatthings:herding` activity. During an active search loop without a target, a goat that has fallen behind the group shifts its loop target toward its neighbor, but target searching is not disabled.
- Once per `herdFightCheckIntervalTicks` (400) each pair inside a group is checked with `herdInternalFightChance` (0.13). On a roll, a regular pair fight starts, the group fully disbands, and all members get `herdReformCooldownTicks` (1200).
- Random fights choose an opponent only outside their own group; a herd mother applies `herdMotherOutsiderFightChanceMultiplier` (3.0) to `randomFightChance` for outside goats and does not fight goats in her own group.
- The group disbands on a member's death or taming, and also on scattering: if a goat has no group neighbor within `herdDisbandDistance` (20.0), all found members disband. After disbanding, `herdReformCooldownTicks` applies.
- NBT: `JustGoatThings.HerdGroup`, `JustGoatThings.HerdMother`, `JustGoatThings.HerdReformCooldownUntil`; patience progress/cooldowns — `JustGoatPatience`. Check timers survive a restart through saved group/cooldown values and are recalculated after loading.
- Logs: `[herd] FORM group=<id> members=[...]`, `[herd] JOIN group=<id> member=<uuid>`, `[herd] FIGHT group=<id> a=<uuid> b=<uuid>`, `[herd] DISBAND group=<id> reason=internal_fight|death|tamed|scattered`.

### Advancements

The mod has a separate advancement tab `justgoatthings` with the root “King of the Mountain”. All names and descriptions live in `advancements.justgoatthings.*` keys in `en_us.json` and `ru_ru.json`; `G.O.A.T.` is intentionally not translated.

| ID | English name | Parent | Icon | Frame | Condition |
|---|---|---|---|---|---|
| `justgoatthings:root` | King of the Mountain | — | `salt_dust` | task | the player is in `frozen_peaks`, `jagged_peaks`, or `snowy_slopes` |
| `justgoatthings:salt_of_the_earth` | Salt of the Earth | root | `mountain_calcite` | task | right-click `mountain_calcite` with a pickaxe and receive salt |
| `justgoatthings:look_before_you_leap` | Look Before You Leap | salt_of_the_earth | `rock_salt` | task | successfully taming a wild goat through the salt ritual |
| `justgoatthings:smart_goat_doesnt_climb` | The Wise Goat Doesn't Climb | look_before_you_leap | `salted_wheat` | goal | a tamed goat in `FOLLOW_DISTANCE`/`FOLLOW_PUSH` finished a FOLLOW climbing route with a `HANG` node to its owner |
| `justgoatthings:safety_measures` | Safety Measures | look_before_you_leap | `goat_horn_caps` | task | horn caps are put on a goat by right-click/Shift+right-click or via the tamed goat's inventory slot |
| `justgoatthings:mountain_steed` | Mountain Steed | look_before_you_leap | `goat_saddle` | goal | the owner mounted a saddled tamed goat |
| `justgoatthings:goat` | G.O.A.T. | mountain_steed | `goat_whetstone` | challenge | a hostile mob (`Enemy`) died no later than 100 ticks after a goat ram; reward 50 XP |
| `justgoatthings:icy_stride` | Icy Stride | salt_of_the_earth | `goat_fur_boots` with `justgoatthings:dipped=true` | task | right-click `minecraft:powder_snow` with the boots |

The `justgoatthings` tab is visible immediately: the technical hidden advancement `justgoatthings:tab_visible` has no `display` and uses the vanilla `minecraft:tick` trigger, so it is granted automatically on the first tick and makes the root visible, but it is not drawn in the tree. “King of the Mountain” itself still requires being in one of the three biomes.

Additionally, the vanilla “Adventure” tab contains `justgoatthings:spyglass_at_goat` “Is It a Super Goat?”. Its parent is `minecraft:adventure/spyglass_at_parrot` (“Is It a Bird?”), and its icon is the vanilla `minecraft:spyglass`. The condition uses the vanilla `minecraft:using_item` trigger: a spyglass is in hand and the player looks at a `minecraft:goat` entity with `is_on_ground: false`, i.e. a goat in a jump/flight.

The root uses the vanilla `minecraft:location` trigger with three biome criteria (any one is enough). All other advancements use one shared custom trigger `justgoatthings:goat_action`: its condition is the string field `action` (`salt_harvest`, `tame_goat`, `climb_follow_hang`, `equip_horn_caps`, `mount_saddled_goat`, `goat_ram_kill`, `dip_boots`). There is no separate trigger class per advancement.

G.O.A.T. counts both a player's ride ram and a vanilla/custom ram by the owner's tamed goat. The ram mark is set **before** damage is dealt, so a direct ram kill can see it; death from falling after being knocked off a cliff also counts if no more than 100 ticks have passed since the ram. A wild goat's ram does not count.

**How to test:**

1. Open the advancements tab: the root “King of the Mountain” with the salt icon and calcite background should appear. Enter one of the three biomes (`/locate biome minecraft:jagged_peaks`, then teleport to the found point) — the root is granted automatically.
2. `/advancement revoke @s only justgoatthings:salt_of_the_earth`, then right-click mountain calcite with a pickaxe — “Salt of the Earth”.
3. Perform the normal taming ritual (sneak + salt, place `rock_salt`, two licks) — “Look Before You Leap”.
4. Craft/give `goat_horn_caps`; equip them by right-clicking a wild goat and separately by Shift+right-click on a tamed goat, then repeat via the “Caps” slot in the goat's inventory — each path should grant “Safety Measures”.
5. Saddle a tamed goat and mount it with an empty hand — “Mountain Steed”.
6. Kill a hostile mob with a ram (easier while riding with `salt_on_a_stick`) or knock it off a height with a ram; the death must occur within 100 ticks — “G.O.A.T.”. To test falling, it is convenient to hurt a zombie with a ram at a cliff edge.
7. Right-click `goat_fur_boots` on `powder_snow` — “Icy Stride”.
8. To re-test, use `/advancement revoke @s only justgoatthings:<id>`. The FOLLOW climbing state is checked by log `[climb] DONE ... purpose=FOLLOW` and `H` in the `[climb] START ... path=[...]` line.
9. The extra advancement “Is It a Super Goat?”: take `minecraft:spyglass` and look at a goat while it is not touching the ground (jumping or flying). It should appear in the vanilla “Adventure” tab after “Is It a Bird?”.

## Configuration

File: `config/justgoatthings.json` (in a dev run — `run/config/justgoatthings.json`). All values are server-side and are read on server start and after a successful `/reload`. The file is managed by Cloth Config AutoConfig: class `JustGoatThingsConfig` implements `ConfigData`, is annotated with `@Config(name = "justgoatthings")`, and is registered via `AutoConfig.register(JustGoatThingsConfig.class, GsonConfigSerializer::new)`.

The settings screen opens through the NeoForge mod list: Mods → Just Goat Things → Config. Labels, tooltips, and limits come from AutoConfig annotations and `en_us`/`ru_ru` localizations. Integer fields are shown as text fields with a lower-bound check (a slider over a range up to `Integer.MAX_VALUE` is inconvenient), and decimal fields as regular fields with a hint about the bounds. The limits in `validatePostLoad()` are the source of truth; they are applied on load and `/reload`.

**Important:** the settings screen is client-side. In singleplayer/an integrated server, client and server are one process, so changes are immediately visible to the local server. On a dedicated server the screen changes only the client's `config/justgoatthings.json` and does not affect the server: there, edit the config on the server and then run `/reload` or restart.

**Developer mode.** By default the settings screen shows only the “regular” fields from the `JustGoatThingsConfigScreen` whitelist: `rainRestoreIntervalTicks`, `stoneRestoreDelayTicks`, `tamingWindowTicks`, `tamingInterestRadius`, `hornCallRadius`, `hornMaxSharpness`, `herdMaxSize`, `herdMotherSpawnChance`, `rideSpeedMultiplier`, `goatFurBootsAbsorbPercent`, `startleChance`. Other parameters do not appear in the screen and are edited through the file. The `developerMode` field (default `false`) is not shown in the GUI: to open the full screen with all fields, set `"developerMode": true` in `config/justgoatthings.json` and restart the game or run `/reload`. This is a UI lock, not security: anyone with access to the config file can enable the flag themselves.

**Logging.** The `logging` field (default `false`) is not part of the regular screen whitelist; it can be set manually in the config file, and in the full developer-mode screen it is shown with a tooltip. While the flag is off, the mod does not write its diagnostic lines (`[taming]`, `[forage]`, `[herd]`, `[boots]`, etc.) to the game log. To enable them for debugging, set `"logging": true` in `config/justgoatthings.json` and restart the server/game or run `/reload`; after checking, set it back to `false`.

| Field | Default | Meaning |
|---|---:|---|
| `logging` | false | write the mod's diagnostic logs; not part of the regular screen whitelist |
| `rainRestoreIntervalTicks` | 2400 | +1 salt stage per this many ticks of precipitation |
| `stoneRestoreDelayTicks` | 24000 | restore from stone to the full stage |
| `calciteRestoreMinTicks` | 3600 | minimum delay for `depleted_calcite` to return to mountain calcite during precipitation (3 minutes) |
| `calciteRestoreMaxTicks` | 4800 | maximum delay for `depleted_calcite` to return to mountain calcite during precipitation (4 minutes) |
| `tamingWindowTicks` | 200 | window to place the block during taming |
| `tamingInterestRadius` | 8.0 | taming interest radius |
| `tamingBlockPlaceRadius` | 8.0 | radius in which a placed block counts |
| `shiftSaltRamImmunityRadius` | 16.0 | ram immunity radius while sneaking with salt |
| `sprintSaltCheckIntervalTicks` | 5 | sprint-with-salt check interval |
| `sprintSaltTriggerRadius` | 6.0 | radius where a sprinting player with salt provokes a ram |
| `sprintSaltCooldownTicks` | 600 | cooldown after a sprint-with-salt ram |
| `leashedRamCheckIntervalTicks` | 200 | interval for the leashed goat's ram chance check |
| `leashedRamChance` | 0.4 | chance per check that a leashed goat starts a ram at a player |
| `leashedRamTriggerRadius` | 7.0 | radius for finding a player for a leashed ram |
| `wildLeashJumpHeight` | 10.0 | wild goat on a lead jump height, blocks |
| `wildLeashLaunchDelayTicks` | 10 | delay from launch to the start of the air ram |
| `wildLeashPlayerLaunchDelayTicks` | 4 | player launch delay relative to the goat |
| `wildLeashPlayerLaunchMultiplier` | 1.0 | player vertical launch multiplier (0..1) |
| `wildLeashAirRamTimeoutTicks` | 60 | air ram timeout before aborting |
| `wildLeashAirRamSpeed` | 0.8 | goat homing speed toward the player in the air |
| `startleChance` | 0.7 | startle chance per event (0..1) |
| `startleDamageChance` | 0.1 | startle chance from taking damage (0..1) |
| `startleDurationTicks` | 60 | how many ticks the goat lies on its side (minimum 1) |
| `startleLightningRadius` | 6.0 | radius in which lightning startles goats (minimum 1.0) |
| `startleExplosionRadius` | 32.0 | radius in which an explosion startles goats (minimum 0.0) |
| `crowdCheckIntervalTicks` | 5 | goat hitbox contact check interval |
| `crowdContactTicks` | 100 | how many ticks goats must rub hitboxes to brawl (5 s) |
| `crowdContactGraceTicks` | 20 | allowed contact gap without resetting the timer (1 s) |
| `crowdBrawlMinGoats` | 2 | minimum goats in a crowd brawl (2–16) |
| `crowdBrawlCooldownTicks` | 1200 | cooldown after a crowd brawl |
| `crowdBlockClaimRadius` | 16.0 | radius to search for the nearest salt/calcite block for the winner |
| `crowdBlockClaimTicks` | 1200 | how many ticks the block is claimed by one goat (0 — do not claim) |
| `offendedDurationTicks` | 100 | offense/flight duration |
| `offendedButtRadius` | 6.0 | distance to start the retaliatory ram on failure |
| `lickIntervalTicks` | 20 | interval between licks during taming |
| `followDistanceStopDistance` | 2.5 | stop distance in `FOLLOW_DISTANCE` |
| `followDurationTicks` | 1200 | `FOLLOW_DISTANCE` duration before returning to `WANDER` |
| `pushMoodCheckIntervalTicks` | 200 | interval for the `FOLLOW_PUSH` mood check |
| `pushMoodChance` | 0.01 | chance to enter `FOLLOW_PUSH` per check |
| `climbMoodCheckIntervalTicks` | 200 | interval for the `CLIMB_WANDER` mood check |
| `climbMoodChance` | 0.01 | chance to enter `CLIMB_WANDER` per check |
| `hornCallRadius` | 104.0 | goat horn call radius |
| `hornCapsDropChance` | 0.6 | chance per successful ram that caps fall off a wild goat (0..1); does not apply to tamed goats |
| `followSpeed` | 1.25 | following speed multiplier |
| `followTeleportDistance` | 12.0 | teleport at this distance from the owner |
| `followTeleportAttempts` | 10 | number of attempts to find a safe point |
| `followTeleportHorizontalRange` | 3 | search radius on X/Z |
| `followTeleportVerticalRange` | 1 | search radius on Y |
| `followTeleportIntervalTicks` | 20 | minimum interval between teleport attempts |
| `followPathCheckIntervalTicks` | 20 | path reachability check interval |
| `followUnreachableTeleportTicks` | 60 | how many ticks of unreachable path to tolerate |
| `followPathTeleportMinDistance` | 3.0 | minimum distance for a teleport due to unreachable path |
| `followClimbPlanIntervalTicks` | 40 | interval for trying to plan climbing to an unreachable owner |
| `followClimbGoalAttempts` | 4 | how many supports near the owner to check when planning climbing |
| `followClimbGoalHorizontalRange` | 2 | horizontal support search radius around the owner |
| `followClimbGoalVerticalRange` | 1 | vertical support search radius around the owner |
| `followJumpMaxHeight` | 10 | maximum height difference for a jump to the owner |
| `followJumpMaxHorizontalDistance` | 10.0 | maximum horizontal distance for a jump to the owner |
| `followJumpCooldownTicks` | 40 | cooldown after a jump to the owner |
| `followJumpApproachTicks` | 120 | how many ticks the goat may walk to the jump point before teleporting |
| `forageSearchIntervalTicks` | 80 | salt/calcite search interval |
| `forageSearchRadius` | 10.0 | search radius |
| `forageSearchVerticalRadius` | 4 | vertical search radius |
| `forageLickDistance` | 1.8 | lick distance (adjacent/from above) |
| `forageLickIntervalTicks` | 20 | interval between licks |
| `forageLicksPerVisit` | 4 | lick limit per visit on calcite |
| `forageVisitCooldownTicks` | 600 | personal block cooldown after a visit/unreachability |
| `forageSeekDurationTicks` | 600 | active search duration in the cycle |
| `forageRelaxDurationTicks` | 100 | break duration (ordinary wandering) |
| `forageSnowDigIntervalTicks` | 10 | interval for digging one snow block |
| `forageMaxSnowDepth` | 4 | maximum snow thickness above the target |
| `forageSelfBuriedJumpChance` | 0.6 | chance that a snow-buried goat jumps out with a vanilla long jump |
| `forageSelfBuriedJumpMinDepth` | 1 | minimum number of snow blocks dug per visit for this chance |
| `calciteDepleteChance` | 0.33 | chance per lick that calcite becomes `depleted_calcite` |
| `forageSaltLicksMin` | 1 | minimum salt licks per visit |
| `forageSaltLicksMax` | 3 | maximum salt licks per visit |
| `forageSaltMinStage` | 1 | stage below which normal licking does not lower a salt block (1 — leave one stage for the player) |
| `forageVeinBlocks` | 2 | how many blocks a goat eats in one vein before leaving |
| `forageVeinRadius` | 5.0 | vein area radius (shared ban and vein conflict) |
| `forageVeinCooldownTicks` | 600 | shared vein area cooldown after blocks are eaten |
| `forageCenterTolerance` | 0.12 | tolerance from the block center before digging/licking from above |
| `forageCenterSpeed` | 0.6 | centering speed |
| `lickHealChance` | 0.5 | healing chance per lick |
| `healAmount` | 1.0 | how much health a lick/salted wheat heals (1.0 — half a heart) |
| `climbBurstIntervalTicks` | 10 | pause after each vertical climbing burst |
| `climbMaxJumpBlocks` | 3 | maximum height of one jump/pull-up or jumped non-tag block |
| `climbSearchRadius` | 6 | horizontal radius of the local climbing path search |
| `climbSearchVerticalRadius` | 6 | vertical radius of the local climbing path search |
| `climbMaxSearchNodes` | 6000 | node limit for one climbing path search |
| `climbJumpVelocityMultiplier` | 2.5 | jump strength multiplier for high climbing jumps |
| `climbActionTimeoutTicks` | 60 | timeout of one climbing movement (step, burst, jump) |
| `climbRouteTimeoutTicks` | 600 | timeout of the whole climbing route |
| `climbWanderIntervalTicks` | 100 | interval of self-directed attempts to climb higher in `CLIMB_WANDER` |
| `climbWanderGoalAttempts` | 4 | how many higher supports to check per attempt in `CLIMB_WANDER` |
| `climbTurnSpeedDegreesPerTick` | 15 | smooth turn and tilt speed of a goat while climbing (degrees/tick) |
| `conflictCheckIntervalTicks` | 40 | vein fight check interval |
| `conflictFightChance` | 0.25 | chance of a fight over `rock_salt` |
| `calciteConflictFightChance` | 0.08 | chance of a fight over calcite (rarer than salt) |
| `conflictFightCooldownTicks` | 1200 | cooldown after a vein fight |
| `randomFightCheckIntervalTicks` | 200 | random fight check interval |
| `randomFightChance` | 0.005 | random fight chance |
| `randomFightRadius` | 8.0 | opponent search radius |
| `randomFightCooldownTicks` | 2400 | cooldown after a random fight |
| `fightDurationTicks` | 200 | maximum fight duration |
| `fightBreakDistance` | 12.0 | fight break distance |
| `fightRamCooldownTicks` | 80 | pause between rams by one goat in a fight |
| `patienceTriggerRadius` | 6.0 | radius in which a player annoys a busy wild goat |
| `patienceCheckIntervalTicks` | 10 | patience accumulation interval |
| `patienceAlertThresholdTicks` | 400 | “Alert” stage threshold |
| `patienceDeadlineMinTicks` | 400 | minimum random ram deadline (20 s) |
| `patienceDeadlineMaxTicks` | 600 | maximum random ram deadline (30 s) |
| `patienceJumpTickMultiplier` | 2.0 | patience accumulation multiplier while the player jumps |
| `patienceAlertSoundIntervalTicks` | 60 | warning sound interval (0 — disable) |
| `patienceCooldownTicks` | 400 | (goat, player) pair cooldown after a hit |
| `goatHornsPatienceMultiplier` | 0.5 | patience accumulation multiplier for an ordinary wild goat if the player wears `goat_horns` |
| `goatHornsMotherPatienceMultiplier` | 2.0 | patience accumulation multiplier for a herd mother if the player wears `goat_horns` |
| `herdMotherSpawnChance` | 0.15 | natural herd mother spawn chance |
| `herdMotherChildSpawnRadius` | 3.0 | herd mother kit spawn radius |
| `herdMotherChildCountMin` | 1 | minimum kits per mother |
| `herdMotherChildCountMax` | 4 | maximum kits per mother |
| `herdMotherChildFollowDistance` | 3.0 | kit follow distance behind the mother |
| `herdMotherPatienceDeadlineTicks` | 300 | mother's patience deadline (shorter than a regular goat) |
| `herdMotherPatienceAlertThresholdTicks` | 200 | mother's “Alert” threshold |
| `herdMotherPatienceTriggerRadius` | 8.0 | mother's patience radius |
| `herdMotherOutsiderFightChanceMultiplier` | 3.0 | multiplier for the mother's fight chance with outside goats |
| `herdFormationCheckIntervalTicks` | 200 | interval for herd formation/joining checks |
| `herdFormationChance` | 0.02 | chance to form a new group |
| `herdFormationSearchRadius` | 10.0 | partner search radius for a group |
| `herdJoinRadius` | 6.0 | join radius for an existing group |
| `herdJoinChance` | 0.05 | chance to join a group |
| `herdMaxSize` | 5 | maximum group size |
| `herdCohesionDistance` | 6.0 | distance after which a goat moves toward its neighbor |
| `herdFightCheckIntervalTicks` | 400 | internal fight check interval |
| `herdInternalFightChance` | 0.13 | fight chance per pair inside a group per check |
| `herdReformCooldownTicks` | 1200 | cooldown after a group disbands |
| `herdDisbandDistance` | 20.0 | scattering distance that disbands the group |
| `furRegrowLickChance` | 0.15 | fur regrowth chance per successful salt/calcite lick |
| `curseCheckIntervalTicks` | 20 | interval for checking cursed horns in player inventories/on the ground and refreshing the “Mountain Outcast” effect |
| `cursedRamChance` | 0.05 | chance of an extra ram at a cursed player per patience check |
| `cursedRamRadius` | 16.0 | radius in which wild adult goats (except herd mothers) ram a cursed player and in which hunting turns into a fight |
| `cursedHuntRadius` | 32.0 | radius in which a goat notices a cursed player in its biome and starts hunting |
| `cursedHuntSpeed` | 1.5 | movement speed multiplier while hunting |
| `cursedHuntSearchIntervalTicks` | 20 | cursed player search interval for hunting |
| `dripRestoreMinTicks` | 9600 | minimum full salt restoration cycle by dripstone (0→4) |
| `dripRestoreMaxTicks` | 10800 | maximum full salt restoration cycle by dripstone (0→4) |
| `rideSpeedMultiplier` | 0.8 | saddled goat speed multiplier while steered by salt on a stick |
| `rideJumpMaxHeight` | 10.0 | maximum Space jump height (1–10 blocks) |
| `rideRamSpeedMultiplier` | 2.5 | extra speed multiplier during the ram dash |
| `rideRamDurationTicks` | 10 | ram dash duration |
| `rideRamCooldownTicks` | 80 | ram cooldown (4 seconds), shown via `ItemCooldown` on the stick |
| `rideRamDamageMultiplier` | 1.5 | ram damage multiplier |
| `rideRamKnockback` | 5.0 | target knockback multiplier on a ram (default doubled) |
| `rideRamEaseTicks` | 1 | smooth dash ramp in/out; 0 disables |
| `rideRamCameraLiftDegrees` | 4.0 | visual camera lift during the dash; 0 disables |
| `rideRamCameraSmoothTicks` | 3 | camera lift and return speed |
| `goatFurBootsAbsorbPercent` | 0.7 | share of fall damage absorbed by dipped boots **on a player** (0..1); the goat negates the remainder after −10 completely |
| `goatFurBootsDurabilityPerDamage` | 1.0 | boot durability points per point of absorbed damage |
| `frostbittenBootsFreezeTicksPerTick` | 0.5 | player freeze counter increase per tick in dipped boots |
| `goatFurBootsPowderSnowSpeedMultiplier` | 0.5 | goat speed multiplier on powder snow with dipped boots (0.1..1.0) |
| `wanderMaxDistance` | 60.0 | maximum distance from the owner for a tamed goat in `WANDER`/`CLIMB_WANDER`; beyond that — safe teleport to the owner |
| `traderAggroCheckIntervalTicks` | 100 | tamed goat aggression check interval toward a wandering trader and its llamas |
| `traderAggroChance` | 0.35 | chance per check to start a fight with a trader or its llama (0..1) |
| `traderAggroRadius` | 16.0 | trader and llama search radius |
| `traderAggroCooldownTicks` | 600 | cooldown after a fight with a trader or its llama |

## Project layout

- `src/main/java/com/justgoatthings` — common and server logic, plus the client-only classes in the same source set (NeoForge loads them only through the client-gated setup). Packages are split by mechanic: `taming` (taming, states, following, and leads), `forage` (searching for and licking salt/calcite, fights), `climb` (climbing and routes), `herd` (herds), `patience` (patience), `startle` (startle), `curse` (cursed horn and hunting), `riding` (riding), `boots` (fur boots), `horn` (horns, sharpness, caps), `fur` (shearing), `crowd` (crowd fights), `block` (salt, calcite, whetstone), `config`, `registry`, and `compat` (Jade/JEI).
- Client-only classes live under `client`, `boots/client`, `fur/client`, `horn/client`, and `mixin/client`: goat renderers and layers, boot cuffs, horn caps, the player horn layer, the goat inventory screen, the riding camera, and the settings screen.
- `src/main/resources` — recipes, tags, loot tables, worldgen, models, textures, and localizations. Data is prepared by hand, without datagen.
- The client handles only visuals and input. Game logic, states, and timers live on the server; the server config is read from `config/justgoatthings.json` and reloaded after a successful `/reload`.

### Data and saves

- Goat state is stored in NBT in several compound fields: `JustGoatThings` (taming, owner, `TamedState`, timers, herd, etc.), `JustGoatPatience`, `JustGoatForaging`, and separate fields `SaddleItem`, `Saddled`, `BootsItem`, `HornCapsItem`, `Sheared`, `LeftHornSharpness`/`RightHornSharpness`, and `LeftHornInstalled`/`RightHornInstalled`.
- Fast client indicators (flags and some items) are synced via `SynchedEntityData`; the rest is computed from NBT or server data when needed.
- Timers for salt, calcite, and whetstone blocks are stored in block entities and survive a restart. Climbing routes, fights, and some timers are temporary and are recreated after loading.
- Old worlds must load; worldgen changes apply only to new chunks.

### Mixins and client

- Mixins are used only where unavoidable: vanilla goat AI (Brain/Activity instead of the old GoalSelector), ram conditions, horn installation, dripstone behavior, and rendering of fur, horns, caps, and boots.
- Separate client mixins handle the climbing pose, riding camera, horn cap layer, boot cuffs, and player horn layer. Fresh Animations/EMF are supported through the live renderer model: poses and part bounds are taken from the current model, without a new EMF dependency.
- There are no custom fluids or salt block tags; the only new calcite texture is the separate `depleted_calcite` texture, while `mountain_calcite` uses the vanilla one. Salt is found via `#c:dusts/salt`, climbing via `#minecraft:goats_spawnable_on`, and horn loss via `#minecraft:snaps_goat_horn`.

### Minecraft 26.1.2 specifics

- Goats already have no `GoalSelector` in 26.1.2: behavior is built on Brain and custom Activity (`taming`, `foraging`, `fighting`, `climbing`, `herding`, `startled`, `outcast_hunt`, `justgoatthings:following`, `riding`). The AI layer is the same Brain/Activity design as the 26.3 version, not a Goal rewrite.
- Entity and block saving goes through `ValueInput`/`ValueOutput`, not `CompoundTag`.
- Class `ArmorItem` does not exist in 26.1.2: boot armor is defined via `Item.Properties.humanoidArmor` and a custom `ArmorMaterial`.
- Vanilla goat ram searches for a target at 4–7 blocks; custom fights and triggers use the shared server combat system.
- Generation of `rock_salt` and mountain calcite is done by custom configured/placed features; old chunks are not regenerated. 26.1.2 uses the `data/<namespace>/worldgen/configured_feature/` path with a `config` object, and its older loot-table/advancement JSON schema compared with 26.3; the port data files use the 26.1.2 schema. Details and API differences are recorded in [DOCS/PORT_26.1.2.md](DOCS/PORT_26.1.2.md).

## Documentation

- `DOCS/SPEC.md` — design specification of mechanics and change boundaries.
- `DOCS/PORT_26.1.2.md` — the 26.1.2 downport log: versions, API/data differences, conversions, and verification.
- `TECH_NOTES.md` — detailed technical notes on the original 26.3 API and implementation (see the port note for 26.1.2).

## License

Author: `quxxciy`. The project is distributed under the MIT license; see `LICENSE`.
