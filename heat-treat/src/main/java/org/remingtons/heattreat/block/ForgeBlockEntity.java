package org.remingtons.heattreat.block;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.remingtons.heattreat.HTContent;
import org.remingtons.heattreat.item.HeatState;
import org.remingtons.heattreat.item.HeatTreating;
import org.remingtons.heattreat.logic.HeatTreatModel;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.HeatTreatModel.Temper;
import org.remingtons.heattreat.logic.SteelData;

public class ForgeBlockEntity extends BlockEntity {
	public static final int COAL_TICKS = 1600;
	public static final int MAX_FUEL = COAL_TICKS * 8;
	private ItemStack item = ItemStack.EMPTY;
	/** Burn time left on the piece of fuel that is alight now. It is lost if the forge is broken. */
	private int burning;
	/** Unburnt fuel waiting its turn, oldest first. Broken forges drop exactly these. */
	private final ArrayDeque<Fuel> unburnt = new ArrayDeque<>();
	private float temp = 20F;

	/** What the forge burns, and for how long. */
	enum Fuel {
		COAL("coal", COAL_TICKS),
		CHARCOAL("charcoal", COAL_TICKS),
		COAL_BLOCK("coal_block", COAL_TICKS * 9);

		final String key;
		final int ticks;

		Fuel(String key, int ticks) {
			this.key = key;
			this.ticks = ticks;
		}

		Item item() {
			return switch (this) {
				case COAL -> Items.COAL;
				case CHARCOAL -> Items.CHARCOAL;
				case COAL_BLOCK -> Items.COAL_BLOCK;
			};
		}

		static Fuel of(ItemStack stack) {
			for (Fuel f : values()) {
				if (stack.is(f.item())) {
					return f;
				}
			}
			return null;
		}

		static Fuel byKey(String key) {
			for (Fuel f : values()) {
				if (f.key.equals(key)) {
					return f;
				}
			}
			return null;
		}
	}

	public ForgeBlockEntity(BlockPos pos, BlockState state) {
		super(HTContent.FORGE_BE, pos, state);
	}

	public ItemStack item() {
		return item;
	}

	/** Burn time left in total: the piece alight now plus every unburnt piece. */
	public int fuel() {
		int total = burning;
		for (Fuel f : unburnt) {
			total += f.ticks;
		}
		return total;
	}

	public float temp() {
		return temp;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeBlockEntity be) {
		if (be.burning <= 0 && !be.unburnt.isEmpty()) {
			// light the next piece
			be.burning = be.unburnt.poll().ticks;
			be.setChanged();
		}
		boolean lit = be.burning > 0;
		if (lit) {
			be.burning--;
			// keep the saved fuel close to the real one even with nothing on the coals (once a second, and when it runs out)
			if (be.burning == 0 || be.burning % 20 == 0) {
				be.setChanged();
			}
		}
		if (state.getValue(ForgeBlock.LIT) != lit) {
			level.setBlock(pos, state.setValue(ForgeBlock.LIT, lit), Block.UPDATE_ALL);
		}
		if (be.item.isEmpty()) {
			return;
		}
		SteelData d = SteelData.get();
		long now = level.getGameTime();
		HeatState s = HeatTreating.get(be.item);
		int heatTau = HeatTreatModel.heatTau(d, s.stateValue(), s.austenite(), be.temp);
		be.temp = (float) (lit ? HeatTreatModel.heat(be.temp, 1, heatTau, d.forgeMax) : HeatTreatModel.cool(be.temp, 1, d.forgeTicks));
		boolean austenite = s.austenite() || be.temp >= d.hardenAbove;
		float peak = Math.max(s.peak(), be.temp);
		HeatState next = s.at(be.temp, now, austenite, peak);
		if (!lit && austenite && be.temp < d.normalizeBelow) {
			// cooled slowly inside the forge: annealed
			next = new HeatState(s.carbon(), State.ANNEALED.key(), Temper.NONE.key(), be.temp, now, false, be.temp);
		}
		boolean stateChanged = !next.state().equals(s.state());
		be.item.set(HTContent.HEAT, next);
		if (stateChanged) {
			HeatTreating.applyEffects(be.item);
		}
		if (now % 10 == 0) {
			HeatTreating.updateGlow(be.item, be.temp);
		}
		// while a hardened tool is in the temper bands, report every few ticks so players can catch the colour
		boolean watch = HeatTreatModel.temperWatch(d, next.stateValue(), next.austenite(), be.temp);
		if (now % 10 == 0 || (watch && now % 4 == 0)) {
			be.tellNearby((ServerLevel) level, pos, lit, next);
		}
		be.setChanged();
	}

	private void tellNearby(ServerLevel level, BlockPos pos, boolean lit, HeatState s) {
		Component look = Component.translatable("heat_treat.glow." + HeatTreatModel.glow(temp));
		SteelData d = SteelData.get();
		if (HeatTreatModel.hardened(s.stateValue(), s.austenite()) && temp >= d.temperStraw) {
			// hardened steel shows its temper colour rather than a glow; past the range it's going soft
			look = HeatTreatModel.overTempered(d, temp)
					? Component.translatable("heat_treat.forge.over_tempered")
					: Component.translatable("heat_treat.forge.temper_colour",
							Component.translatable("heat_treat.temper." + HeatTreatModel.temperFor(d, temp).key()));
		}
		Component msg = Component.translatable("heat_treat.forge.status", item.getHoverName(), Math.round(temp), look,
				Component.translatable(lit ? "heat_treat.forge.lit" : "heat_treat.forge.out"));
		for (ServerPlayer p : level.players()) {
			if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 36) {
				p.sendOverlayMessage(msg);
			}
		}
	}

	boolean useItem(Player player, InteractionHand hand, ItemStack stack) {
		if (level == null || level.isClientSide()) {
			return stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.COAL_BLOCK) || HeatTreating.treatable(stack);
		}
		Fuel add = Fuel.of(stack);
		if (add != null) {
			// a piece goes in only if it fits under the cap; an empty forge takes any one piece, so a coal block
			// (more than the cap on its own) can still be burnt
			int fuel = fuel();
			if (fuel > 0 && fuel + add.ticks > MAX_FUEL) {
				player.sendOverlayMessage(Component.translatable(fuel >= MAX_FUEL ? "heat_treat.forge.full" : "heat_treat.forge.no_room"));
				return true;
			}
			unburnt.add(add);
			stack.consume(1, player);
			level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
			setChanged();
			return true;
		}
		if (HeatTreating.treatable(stack)) {
			if (!item.isEmpty()) {
				player.sendOverlayMessage(Component.translatable("heat_treat.forge.occupied"));
				return true;
			}
			ItemStack in = stack.split(1);
			HeatState s = HeatTreating.settle(HeatTreating.get(in), level.getGameTime());
			temp = (float) HeatTreating.tempNow(s, level.getGameTime());
			in.set(HTContent.HEAT, s);
			item = in;
			level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.8F);
			setChanged();
			return true;
		}
		return false;
	}

	void useEmptyHand(Player player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (item.isEmpty()) {
			int fuel = fuel();
			player.sendOverlayMessage(Component.translatable(fuel > 0 ? "heat_treat.forge.empty_lit" : "heat_treat.forge.empty", fuel / 20));
			return;
		}
		ItemStack out = item;
		item = ItemStack.EMPTY;
		HeatState s = HeatTreating.get(out);
		out.set(HTContent.HEAT, s.at(temp, level.getGameTime(), s.austenite(), s.peak()));
		HeatTreating.updateGlow(out, temp);
		if (s.stateValue() == State.ANNEALED && player instanceof ServerPlayer sp) {
			org.remingtons.heattreat.help.EventTrigger.fire(sp, "anneal");
		}
		if (!player.getInventory().add(out)) {
			player.spawnAtLocation((ServerLevel) level, out);
		}
		temp = 20F;
		level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 0.8F);
		setChanged();
	}

	/**
	 * Breaking the forge drops the tool on the coals, at its current heat, and the unburnt fuel exactly as it went in.
	 * The piece that is alight is lost.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		if (!item.isEmpty()) {
			ItemStack out = item;
			item = ItemStack.EMPTY;
			HeatState s = HeatTreating.get(out);
			out.set(HTContent.HEAT, s.at(temp, server.getGameTime(), s.austenite(), s.peak()));
			HeatTreating.updateGlow(out, temp);
			Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), out);
		}
		burning = 0;
		for (Fuel f : Fuel.values()) {
			int pieces = 0;
			for (Fuel u : unburnt) {
				if (u == f) {
					pieces++;
				}
			}
			while (pieces > 0) {
				int n = Math.min(64, pieces);
				Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(f.item(), n));
				pieces -= n;
			}
		}
		unburnt.clear();
	}

	/**
	 * Forges saved before they remembered their fuel kept only a burn time. Treat each whole piece of it as unburnt
	 * charcoal (so it never turns into coal) and the rest as the piece alight.
	 */
	private void loadLegacyFuel(int ticks) {
		unburnt.clear();
		int pieces = Math.max(0, ticks) / COAL_TICKS;
		for (int i = 0; i < pieces; i++) {
			unburnt.add(Fuel.CHARCOAL);
		}
		burning = Math.max(0, ticks) - pieces * COAL_TICKS;
	}

	/** For tests and screenshots: put an item in without a player. */
	public void testInsert(ItemStack stack, float t) {
		item = stack;
		temp = t;
		setChanged();
	}

	/** For tests: set the temperature of whatever is inside. */
	public void testSetTemp(float t) {
		temp = t;
	}

	/** For tests: start with fuel, as an old forge that kept only a burn time would load. */
	public void testFuel(int ticks) {
		loadLegacyFuel(ticks);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("Item", ItemStack.OPTIONAL_CODEC, item);
		output.putInt("Fuel", fuel());
		List<String> keys = new ArrayList<>();
		for (Fuel f : unburnt) {
			keys.add(f.key);
		}
		output.putString("FuelItems", String.join(",", keys));
		output.putFloat("Temp", temp);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		item = input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		int fuel = input.getIntOr("Fuel", 0);
		String keys = input.getStringOr("FuelItems", "?");
		if (keys.equals("?")) {
			loadLegacyFuel(fuel);
		} else {
			unburnt.clear();
			burning = 0;
			for (String k : keys.split(",")) {
				Fuel f = Fuel.byKey(k);
				if (f != null) {
					unburnt.add(f);
				}
			}
			int queued = fuel();
			burning = Math.max(0, fuel - queued);
		}
		temp = input.getFloatOr("Temp", 20F);
	}
}
