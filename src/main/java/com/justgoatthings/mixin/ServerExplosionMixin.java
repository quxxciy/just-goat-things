package com.justgoatthings.mixin;

import com.justgoatthings.config.JustGoatThingsConfig;
import com.justgoatthings.startle.GoatStartle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * An explosion startles goats that are merely near it, not only the ones it damaged or knocked back. One scan per
 * explosion event gives every goat in the configured radius exactly one roll. The tail runs after explosion damage,
 * so a goat killed by the blast does not startle.
 */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Inject(method = "explode", at = @At("TAIL"))
	private void jgt$startleNearExplosion(CallbackInfoReturnable<Integer> cir) {
		ServerExplosion explosion = (ServerExplosion)(Object)this;
		ServerLevel level = explosion.level();
		double radius = JustGoatThingsConfig.startleExplosionRadius();
		Vec3 center = explosion.center();
		List<Goat> goats = level.getEntitiesOfClass(
			Goat.class,
			new AABB(
				center.x - radius,
				center.y - radius,
				center.z - radius,
				center.x + radius,
				center.y + radius,
				center.z + radius
			),
			goat -> goat.distanceToSqr(center) <= radius * radius
		);
		long now = level.getGameTime();

		for (Goat goat : goats) {
			GoatStartle.tryStart(level, goat, "explosion", now);
		}
	}
}
