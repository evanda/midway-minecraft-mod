package org.remingtons.heattreat.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import org.remingtons.heattreat.HTContent;
import org.remingtons.heattreat.logic.HeatTreatModel;
import org.remingtons.heattreat.logic.HeatTreatModel.Medium;
import org.remingtons.heattreat.logic.HeatTreatModel.Props;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.HeatTreatModel.Temper;
import org.remingtons.heattreat.logic.SteelData;

/** Reading and changing a steel tool's heat state, and turning it into mining speed, damage and durability. */
public final class HeatTreating {
	private HeatTreating() {
	}

	public static boolean treatable(ItemStack stack) {
		return stack.getItem() instanceof HeatTreatableItem;
	}

	public static HeatState get(ItemStack stack) {
		HeatState s = stack.get(HTContent.HEAT);
		return s != null ? s : HeatState.forged("medium");
	}

	/** The temperature now, as it cools in the air from its last recorded temperature. */
	public static double tempNow(HeatState s, long now) {
		return HeatTreatModel.cool(s.temp(), Math.max(0, now - s.since()), SteelData.get().airTicks);
	}

	/**
	 * Brings a tool's state up to now as it cools in the air: hot steel that cools slowly without a quench is
	 * normalized (as forged), a quenched tool that was reheated gently is tempered once it cools, and one reheated past
	 * the temper range is over-tempered (annealed).
	 */
	public static HeatState settle(HeatState s, long now) {
		SteelData d = SteelData.get();
		double t = tempNow(s, now);
		HeatState out = s;
		if (s.austenite() && t < d.normalizeBelow) {
			out = new HeatState(s.carbon(), State.AS_FORGED.key(), Temper.NONE.key(), (float) t, now, false, (float) t);
		} else if (HeatTreatModel.hardened(s.stateValue(), s.austenite()) && t < 150 && HeatTreatModel.overTempered(d, s.peak())) {
			// reheated past the temper range without hardening again: soft, like annealed steel
			out = new HeatState(s.carbon(), State.ANNEALED.key(), Temper.NONE.key(), (float) t, now, false, (float) t);
		} else if (HeatTreatModel.hardened(s.stateValue(), s.austenite()) && t < 150) {
			Temper reached = HeatTreatModel.temperFor(d, s.peak());
			if (reached != Temper.NONE && reached.ordinal() > s.temperValue().ordinal()) {
				out = new HeatState(s.carbon(), State.TEMPERED.key(), reached.key(), (float) t, now, false, (float) t);
			}
		}
		return out;
	}

	/** Called from inventory ticks: settle, then keep the glow and tool numbers in step. */
	public static void tick(ItemStack stack, long now) {
		HeatState s = get(stack);
		HeatState settled = settle(s, now);
		if (settled != s) {
			stack.set(HTContent.HEAT, settled);
			applyEffects(stack);
		} else if (!effectsCurrent(stack)) {
			// freshly crafted: its carbon level hasn't been turned into numbers yet
			applyEffects(stack);
		}
		updateGlow(stack, tempNow(settled, now));
	}

	/**
	 * Stores where the current glow starts in custom model data, so the item model picks the glowing texture that
	 * matches the forge's readout. It changes only when the glow does, so displays aren't resent as the heat creeps.
	 */
	public static void updateGlow(ItemStack stack, double t) {
		float shown = HeatTreatModel.glowStart(t);
		CustomModelData cur = stack.get(DataComponents.CUSTOM_MODEL_DATA);
		float old = cur == null || cur.floats().isEmpty() ? 0F : cur.floats().get(0);
		if (old != shown) {
			if (shown == 0F) {
				stack.remove(DataComponents.CUSTOM_MODEL_DATA);
			} else {
				stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(shown), List.of(), List.of(), List.of()));
			}
		}
	}

	public static Props props(ItemStack stack) {
		HeatState s = get(stack);
		return HeatTreatModel.props(SteelData.get(), s.carbonLevel(), s.stateValue(), s.temperValue());
	}

	static boolean effectsCurrent(ItemStack stack) {
		Integer maxBase = stack.getItem().components().get(DataComponents.MAX_DAMAGE);
		if (maxBase == null) {
			return true;
		}
		int expected = Math.max(1, (int) Math.round(maxBase * HeatTreatModel.durabilityMultiplier(props(stack).toughness())));
		return stack.getMaxDamage() == expected;
	}

	/** Rewrites the tool's mining speed, attack damage and durability from its hardness and toughness. */
	public static void applyEffects(ItemStack stack) {
		if (!treatable(stack)) {
			return;
		}
		Item item = stack.getItem();
		Props p = props(stack);
		double speed = HeatTreatModel.speedMultiplier(p.hardness());
		Tool base = item.components().get(DataComponents.TOOL);
		if (base != null) {
			List<Tool.Rule> rules = new ArrayList<>();
			for (Tool.Rule r : base.rules()) {
				rules.add(new Tool.Rule(r.blocks(), r.speed().map(v -> (float) (v * speed)), r.correctForDrops()));
			}
			stack.set(DataComponents.TOOL, new Tool(rules, base.defaultMiningSpeed(), base.damagePerBlock(), base.canDestroyBlocksInCreative()));
		}
		Integer maxBase = item.components().get(DataComponents.MAX_DAMAGE);
		if (maxBase != null) {
			int max = Math.max(1, (int) Math.round(maxBase * HeatTreatModel.durabilityMultiplier(p.toughness())));
			stack.set(DataComponents.MAX_DAMAGE, max);
			if (stack.getDamageValue() >= max) {
				stack.setDamageValue(max - 1);
			}
		}
		ItemAttributeModifiers mods = item.components().get(DataComponents.ATTRIBUTE_MODIFIERS);
		if (mods != null) {
			double bonus = HeatTreatModel.attackBonus(p.hardness());
			List<ItemAttributeModifiers.Entry> entries = new ArrayList<>();
			for (ItemAttributeModifiers.Entry e : mods.modifiers()) {
				if (e.attribute().equals(Attributes.ATTACK_DAMAGE) && e.modifier().id().equals(Item.BASE_ATTACK_DAMAGE_ID)) {
					AttributeModifier m = e.modifier();
					entries.add(new ItemAttributeModifiers.Entry(e.attribute(), new AttributeModifier(m.id(), m.amount() + bonus, m.operation()),
							e.slot(), e.display()));
				} else {
					entries.add(e);
				}
			}
			stack.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(entries));
		}
	}

	public enum QuenchResult {
		HARDENED, CRACKED, TOO_COOL
	}

	/** Plunges the tool into water or oil. A cracked tool is replaced by scrap by the caller. */
	public static QuenchResult quench(ItemStack stack, long now, Medium medium, RandomSource random) {
		SteelData d = SteelData.get();
		HeatState s = settle(get(stack), now);
		double t = tempNow(s, now);
		float to = medium == Medium.WATER ? d.waterTo : d.oilTo;
		if (s.austenite() && t >= d.critical) {
			if (random.nextDouble() < HeatTreatModel.crackChance(d, s.carbonLevel(), medium)) {
				return QuenchResult.CRACKED;
			}
			stack.set(HTContent.HEAT, new HeatState(s.carbon(), State.QUENCHED.key(), Temper.NONE.key(), to, now, false, to));
			applyEffects(stack);
			updateGlow(stack, to);
			return QuenchResult.HARDENED;
		}
		stack.set(HTContent.HEAT, new HeatState(s.carbon(), s.austenite() ? State.AS_FORGED.key() : s.state(), s.temper(), to, now, false,
				s.peak()));
		applyEffects(stack);
		updateGlow(stack, to);
		return QuenchResult.TOO_COOL;
	}
}
