package com.justgoatthings.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

/**
 * One shared custom trigger for the mod's advancements. The server calls {@link #trigger(ServerPlayer, String)}
 * with one of {@link GoatActions}; the advancement JSON supplies the matching {@code action} field.
 */
public final class GoatActionTrigger extends SimpleCriterionTrigger<GoatActionTrigger.TriggerInstance> {
	public static final GoatActionTrigger INSTANCE = new GoatActionTrigger();

	private GoatActionTrigger() {
	}

	@Override
	public Codec<TriggerInstance> codec() {
		return TriggerInstance.CODEC;
	}

	public void trigger(ServerPlayer player, String action) {
		trigger(player, instance -> instance.action().equals(action));
	}

	public record TriggerInstance(String action) implements SimpleInstance {
		public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.fieldOf("action").forGetter(TriggerInstance::action)
		).apply(instance, TriggerInstance::new));

		@Override
		public Optional<Holder<LootItemCondition>> player() {
			return Optional.empty();
		}
	}
}
