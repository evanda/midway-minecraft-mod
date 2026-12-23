package org.remingtons.midwaymisc.help;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * One advancement trigger for everything our code notices: {@code "trigger": "midway_misc:event"} with
 * {@code "conditions": {"event": "jump_gap"}}.
 */
public class EventTrigger extends SimpleCriterionTrigger<EventTrigger.Instance> {
	public static final EventTrigger INSTANCE = Registry.register(BuiltInRegistries.TRIGGER_TYPES,
			Identifier.fromNamespaceAndPath("midway_misc", "event"), new EventTrigger());

	@Override
	public Codec<Instance> codec() {
		return Instance.CODEC;
	}

	public static void fire(ServerPlayer player, String event) {
		INSTANCE.trigger(player, i -> i.event().equals(event));
	}

	public static void init() {
		// class load registers the trigger
	}

	public record Instance(Optional<Holder<LootItemCondition>> player, String event) implements SimpleCriterionTrigger.SimpleInstance {
		public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
				LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player),
				Codec.STRING.fieldOf("event").forGetter(Instance::event)).apply(i, Instance::new));
	}
}
