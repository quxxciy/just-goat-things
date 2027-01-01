package com.justgoatthings.advancement;

import com.justgoatthings.JustGoatThings;
import com.justgoatthings.taming.GoatTaming;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Registration and server-side plumbing for the mod's advancements.
 */
public final class GoatAdvancements {
	private static final int RAM_KILL_WINDOW_TICKS = 100;
	private static final Map<UUID, RamMark> RECENT_RAMS = new HashMap<>();
	private static final DeferredRegister<CriterionTrigger<?>> TRIGGER_TYPES = DeferredRegister.create(
		BuiltInRegistries.TRIGGER_TYPES,
		JustGoatThings.MOD_ID
	);
	public static final GoatActionTrigger GOAT_ACTION = GoatActionTrigger.INSTANCE;

	static {
		TRIGGER_TYPES.register("goat_action", () -> GOAT_ACTION);
	}

	private GoatAdvancements() {
	}

	public static void register(IEventBus modEventBus) {
		// Calling this method loads the class during mod initialization, before advancement JSON is parsed.
		TRIGGER_TYPES.register(modEventBus);
	}

	public static void award(Player player, String action) {
		if (player instanceof ServerPlayer serverPlayer) {
			GOAT_ACTION.trigger(serverPlayer, action);
		}
	}

	/**
	 * Records that a tamed goat owned by someone rammed a hostile mob. Must be called before the ram damage is
	 * applied: a direct kill fires the death callback from inside hurtServer, and the mark has to exist by then.
	 */
	public static void onGoatRamHit(ServerLevel level, Goat goat, LivingEntity target) {
		if (!(target instanceof Enemy) || !GoatTaming.isTamed(goat)) {
			return;
		}

		UUID owner = GoatTaming.data(goat).getOwner();

		if (owner == null) {
			return;
		}

		prune(level);
		RECENT_RAMS.put(target.getUUID(), new RamMark(owner, level, level.getGameTime()));
	}

	public static void onAfterDeath(LivingEntity entity, DamageSource source) {
		if (!(entity instanceof Enemy)) {
			return;
		}

		RamMark mark = RECENT_RAMS.remove(entity.getUUID());

		if (mark == null || !(entity.level() instanceof ServerLevel level) || level != mark.level()) {
			return;
		}

		long now = level.getGameTime();

		if (now < mark.tick() || now - mark.tick() > RAM_KILL_WINDOW_TICKS) {
			return;
		}

		Player owner = level.getServer().getPlayerList().getPlayer(mark.owner());

		if (owner != null) {
			award(owner, GoatActions.GOAT_RAM_KILL);
		}
	}

	public static void clear() {
		RECENT_RAMS.clear();
	}

	private static void prune(ServerLevel level) {
		long now = level.getGameTime();
		RECENT_RAMS.entrySet().removeIf(entry -> entry.getValue().level() == level
			&& now - entry.getValue().tick() > RAM_KILL_WINDOW_TICKS);
	}

	private record RamMark(UUID owner, ServerLevel level, long tick) {
	}
}
