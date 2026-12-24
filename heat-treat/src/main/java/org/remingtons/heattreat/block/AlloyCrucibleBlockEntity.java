package org.remingtons.heattreat.block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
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
import org.remingtons.heattreat.logic.AlloyLogic;

public class AlloyCrucibleBlockEntity extends BlockEntity {
	public static final int MELT_TICKS = 200;
	public static final int CAPACITY = 64;
	private static final TagKey<Item> NICKEL = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/nickel"));
	private static final TagKey<Item> CHROMIUM = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/chromium"));
	private static final TagKey<Item> COBALT = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/cobalt"));
	private static final TagKey<Item> STEEL = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("heat_treat", "steel_ingots"));

	private final Map<String, Integer> contents = new LinkedHashMap<>();
	private int melt;

	public AlloyCrucibleBlockEntity(BlockPos pos, BlockState state) {
		super(HTContent.CRUCIBLE_BE, pos, state);
	}

	public Map<String, Integer> contents() {
		return contents;
	}

	public boolean molten() {
		return melt >= MELT_TICKS && total() > 0;
	}

	int total() {
		return contents.values().stream().mapToInt(Integer::intValue).sum();
	}

	/** Which crucible ingredient an item counts as, or null. */
	public static String ingredient(ItemStack s) {
		if (s.is(Items.COPPER_INGOT)) {
			return "copper";
		}
		if (s.is(HTContent.TIN_INGOT)) {
			return "tin";
		}
		if (s.is(HTContent.ZINC_INGOT)) {
			return "zinc";
		}
		if (s.is(Items.IRON_INGOT)) {
			return "iron";
		}
		if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) {
			return "coal";
		}
		if (s.is(NICKEL)) {
			return "nickel";
		}
		if (s.is(CHROMIUM)) {
			return "chromium";
		}
		if (s.is(COBALT)) {
			return "cobalt";
		}
		if (s.is(STEEL)) {
			return "steel";
		}
		return null;
	}

	/** The item handed back for an ingredient when the crucible is tipped out. */
	static Item returned(String key) {
		return switch (key) {
			case "copper" -> Items.COPPER_INGOT;
			case "tin" -> HTContent.TIN_INGOT;
			case "zinc" -> HTContent.ZINC_INGOT;
			case "iron" -> Items.IRON_INGOT;
			case "coal" -> Items.COAL;
			case "steel" -> HTContent.MILD_STEEL_INGOT;
			default -> BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ligand_lab", key + "_ingot"));
		};
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, AlloyCrucibleBlockEntity be) {
		// molten metal spits a little; plain games don't run the block's own effects, so the server sends them
		if (state.getValue(AlloyCrucibleBlock.CONTENTS) == 2 && level instanceof net.minecraft.server.level.ServerLevel server
				&& server.getRandom().nextInt(16) == 0) {
			server.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 1, 0, 0, 0, 0);
		}
		boolean heated = Heat.isHeat(level.getBlockState(pos.below()));
		if (be.total() > 0 && heated && be.melt < MELT_TICKS) {
			be.melt++;
			be.setChanged();
		} else if (!heated && be.melt > 0 && be.melt < MELT_TICKS) {
			be.melt = Math.max(0, be.melt - 2);
		}
		int shown = be.total() == 0 ? 0 : be.molten() && heated ? 2 : 1;
		if (state.getValue(AlloyCrucibleBlock.CONTENTS) != shown) {
			level.setBlock(pos, state.setValue(AlloyCrucibleBlock.CONTENTS, shown), Block.UPDATE_ALL);
		}
	}

	boolean useItem(Player player, ItemStack stack) {
		String key = ingredient(stack);
		if (level == null || level.isClientSide()) {
			return key != null;
		}
		if (key == null) {
			return false;
		}
		int room = CAPACITY - total();
		if (room <= 0) {
			player.sendOverlayMessage(Component.translatable("heat_treat.crucible.full"));
			return true;
		}
		int n = Math.min(room, player.isSecondaryUseActive() ? stack.getCount() : 1);
		stack.consume(n, player);
		contents.merge(key, n, Integer::sum);
		melt = Math.min(melt, MELT_TICKS / 2);
		level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.6F, 1.4F);
		player.sendOverlayMessage(Component.literal(describe()));
		sync();
		return true;
	}

	/** "3 copper, 1 tin" */
	public String describe() {
		return contents.entrySet().stream().filter(e -> e.getValue() > 0).map(e -> e.getValue() + " " + e.getKey())
				.collect(Collectors.joining(", "));
	}

	void useEmptyHand(Player player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (total() == 0) {
			player.sendOverlayMessage(Component.translatable("heat_treat.crucible.empty"));
			return;
		}
		if (player.isSecondaryUseActive()) {
			tipOut().forEach(s -> give(player, s));
			clear();
			return;
		}
		Optional<AlloyLogic.Match> match = AlloyLogic.match(contents, AlloyLogic.get());
		if (match.isEmpty()) {
			Optional<AlloyLogic.Alloy> near = AlloyLogic.closest(contents, AlloyLogic.get());
			player.sendSystemMessage(near.isPresent()
					? Component.translatable("heat_treat.crucible.no_match_hint", describe(),
							Component.translatable("heat_treat.alloy." + near.get().name()), ratio(near.get()))
					: Component.translatable("heat_treat.crucible.no_match", describe()));
			return;
		}
		if (!Heat.isHeat(level.getBlockState(worldPosition.below()))) {
			player.sendOverlayMessage(Component.translatable("heat_treat.crucible.needs_heat"));
			return;
		}
		if (!molten()) {
			player.sendOverlayMessage(Component.translatable("heat_treat.crucible.melting", melt * 100 / MELT_TICKS));
			return;
		}
		AlloyLogic.Match m = match.get();
		Item result = BuiltInRegistries.ITEM.getValue(Identifier.parse(m.alloy().result()));
		int left = m.ingots();
		while (left > 0) {
			int n = Math.min(64, left);
			give(player, new ItemStack(result, n));
			left -= n;
		}
		level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1.0F);
		player.sendOverlayMessage(Component.translatable("heat_treat.crucible.poured", m.ingots(), new ItemStack(result).getHoverName()));
		clear();
	}

	/** What tipping the crucible out (or breaking it) hands back, in stacks of at most 64. */
	List<ItemStack> tipOut() {
		List<ItemStack> out = new ArrayList<>();
		contents.forEach((k, v) -> {
			Item back = returned(k);
			if (back != null && back != Items.AIR) {
				for (int left = v; left > 0; left -= 64) {
					out.add(new ItemStack(back, Math.min(64, left)));
				}
			}
		});
		return out;
	}

	/** Breaking the crucible spills what's in it as the items that went in. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel server) {
			tipOut().forEach(s -> Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), s));
			contents.clear();
			melt = 0;
		}
	}

	static String ratio(AlloyLogic.Alloy a) {
		return a.ratio().entrySet().stream().map(e -> e.getValue() + " " + e.getKey()).collect(Collectors.joining(" : "));
	}

	private void give(Player player, ItemStack stack) {
		if (!player.getInventory().add(stack)) {
			player.spawnAtLocation((ServerLevel) level, stack);
		}
	}

	private void clear() {
		contents.clear();
		melt = 0;
		sync();
	}

	/** For screenshots: put metal in without a player. */
	public void testAdd(String key, int n) {
		contents.merge(key, n, Integer::sum);
		sync();
	}

	/** For tests: melt it at once. */
	public void testMelt() {
		melt = MELT_TICKS;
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
		CompoundTag c = new CompoundTag();
		contents.forEach(c::putInt);
		output.store("Contents", CompoundTag.CODEC, c);
		output.putInt("Melt", melt);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		contents.clear();
		input.read("Contents", CompoundTag.CODEC).ifPresent(c -> c.keySet().forEach(k -> contents.put(k, c.getIntOr(k, 0))));
		melt = input.getIntOr("Melt", 0);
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
