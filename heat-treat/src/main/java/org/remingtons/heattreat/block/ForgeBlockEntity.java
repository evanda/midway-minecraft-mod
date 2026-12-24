package org.remingtons.heattreat.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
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
	private int fuel;
	private float temp = 20F;

	public ForgeBlockEntity(BlockPos pos, BlockState state) {
		super(HTContent.FORGE_BE, pos, state);
	}

	public ItemStack item() {
		return item;
	}

	public int fuel() {
		return fuel;
	}

	public float temp() {
		return temp;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeBlockEntity be) {
		boolean lit = be.fuel > 0;
		if (lit) {
			be.fuel--;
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
			be.sync();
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
		int add = stack.is(Items.COAL) || stack.is(Items.CHARCOAL) ? COAL_TICKS : stack.is(Items.COAL_BLOCK) ? COAL_TICKS * 9 : 0;
		if (add > 0) {
			if (fuel >= MAX_FUEL) {
				player.sendOverlayMessage(Component.translatable("heat_treat.forge.full"));
				return true;
			}
			fuel += add;
			stack.consume(1, player);
			level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
			sync();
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
			sync();
			return true;
		}
		return false;
	}

	void useEmptyHand(Player player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (item.isEmpty()) {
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
		sync();
	}

	/**
	 * Breaking the forge drops the tool on the coals, at its current heat, and the unburnt fuel as charcoal (whole
	 * pieces only, so the forge never turns charcoal into coal).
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
		int pieces = fuel / COAL_TICKS;
		fuel = 0;
		while (pieces > 0) {
			int n = Math.min(64, pieces);
			Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.CHARCOAL, n));
			pieces -= n;
		}
	}

	/** For tests and screenshots: put an item in without a player. */
	public void testInsert(ItemStack stack, float t) {
		item = stack;
		temp = t;
		sync();
	}

	/** For tests: set the temperature of whatever is inside. */
	public void testSetTemp(float t) {
		temp = t;
	}

	/** For tests: start with fuel. */
	public void testFuel(int ticks) {
		fuel = ticks;
	}

	private void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("Item", ItemStack.OPTIONAL_CODEC, item);
		output.putInt("Fuel", fuel);
		output.putFloat("Temp", temp);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		item = input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		fuel = input.getIntOr("Fuel", 0);
		temp = input.getFloatOr("Temp", 20F);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
