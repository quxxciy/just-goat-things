package com.justgoatthings.mixin;

import com.justgoatthings.curse.GoatCurse;
import com.justgoatthings.curse.GoatOutcastHunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatEntry;
import net.minecraft.world.damagesource.CombatTracker;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Replaces the vanilla death message when the killing blow came directly from a goat. A cursed player killed by a goat
 * in the same biome gets the "Mountain Outcast" variant. The check uses the killing entry of the combat tracker, so a
 * death from a fall that merely followed a ram keeps its vanilla message.
 */
@Mixin(CombatTracker.class)
public abstract class CombatTrackerDeathMessageMixin {
	@Shadow
	private List<CombatEntry> entries;

	@Shadow
	private LivingEntity mob;

	@Inject(method = "getDeathMessage", at = @At("RETURN"), cancellable = true)
	private void jgt$goatDeathMessage(CallbackInfoReturnable<Component> cir) {
		if (!(this.mob instanceof Player player) || this.entries.isEmpty()) {
			return;
		}

		DamageSource killingSource = this.entries.get(this.entries.size() - 1).source();

		if (!(killingSource.getDirectEntity() instanceof Goat goat) || !(player.level() instanceof ServerLevel level)) {
			return;
		}

		String key = GoatCurse.isOutcast(player) && GoatOutcastHunt.sameBiome(level, goat, player)
			? "death.attack.justgoatthings.mountain_outcast"
			: "death.attack.justgoatthings.goat_ram";
		cir.setReturnValue(Component.translatable(key, player.getDisplayName()));
	}
}
