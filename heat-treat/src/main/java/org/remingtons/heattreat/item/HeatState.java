package org.remingtons.heattreat.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.remingtons.heattreat.logic.HeatTreatModel.Carbon;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.HeatTreatModel.Temper;

/**
 * A steel tool's heat treatment, kept on the item as heat_treat:heat.
 *
 * @param temp the temperature at game time {@code since}; it cools in the air from there
 * @param austenite heated above the hardening temperature and not yet quenched or cooled
 * @param peak the hottest it has been since it was last quenched or tempered
 */
public record HeatState(String carbon, String state, String temper, float temp, long since, boolean austenite, float peak) {
	public static final Codec<HeatState> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("carbon", "medium").forGetter(HeatState::carbon),
			Codec.STRING.optionalFieldOf("state", "as_forged").forGetter(HeatState::state),
			Codec.STRING.optionalFieldOf("temper", "none").forGetter(HeatState::temper),
			Codec.FLOAT.optionalFieldOf("temp", 20F).forGetter(HeatState::temp),
			Codec.LONG.optionalFieldOf("since", 0L).forGetter(HeatState::since),
			Codec.BOOL.optionalFieldOf("austenite", false).forGetter(HeatState::austenite),
			Codec.FLOAT.optionalFieldOf("peak", 20F).forGetter(HeatState::peak)).apply(i, HeatState::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, HeatState> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

	public static HeatState forged(String carbon) {
		return new HeatState(carbon, "as_forged", "none", 20F, 0L, false, 20F);
	}

	public Carbon carbonLevel() {
		return Carbon.of(carbon);
	}

	public State stateValue() {
		return State.of(state);
	}

	public Temper temperValue() {
		return Temper.of(temper);
	}

	public HeatState with(State s, Temper t) {
		return new HeatState(carbon, s.key(), t.key(), temp, since, austenite, peak);
	}

	public HeatState at(float temp, long since, boolean austenite, float peak) {
		return new HeatState(carbon, state, temper, temp, since, austenite, peak);
	}
}
