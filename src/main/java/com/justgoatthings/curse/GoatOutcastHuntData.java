package com.justgoatthings.curse;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Transient outcast-hunt bookkeeping for one goat. The target and its biome are rebuilt after a reload; the hunt
 * state itself is derived from the current player and goat biomes, so there is nothing useful to persist.
 */
public final class GoatOutcastHuntData {
	private @Nullable UUID targetPlayer;
	private @Nullable ResourceKey<Biome> targetBiome;
	private long nextSearchTick;

	public @Nullable UUID getTargetPlayer() {
		return this.targetPlayer;
	}

	public void setTargetPlayer(@Nullable UUID targetPlayer) {
		this.targetPlayer = targetPlayer;
	}

	public @Nullable ResourceKey<Biome> getTargetBiome() {
		return this.targetBiome;
	}

	public void setTargetBiome(@Nullable ResourceKey<Biome> targetBiome) {
		this.targetBiome = targetBiome;
	}

	public boolean hasTarget() {
		return this.targetPlayer != null && this.targetBiome != null;
	}

	public long getNextSearchTick() {
		return this.nextSearchTick;
	}

	public void setNextSearchTick(long nextSearchTick) {
		this.nextSearchTick = nextSearchTick;
	}

	public void clear() {
		this.targetPlayer = null;
		this.targetBiome = null;
		this.nextSearchTick = 0L;
	}
}
