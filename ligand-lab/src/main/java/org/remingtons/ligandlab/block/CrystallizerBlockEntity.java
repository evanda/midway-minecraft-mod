package org.remingtons.ligandlab.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.chem.ComplexColor;
import org.remingtons.ligandlab.chem.CrystalGrowth;
import org.remingtons.ligandlab.item.CrystalItems;
import org.remingtons.ligandlab.item.LigandItem;
import org.remingtons.ligandlab.item.SaltItem;

public class CrystallizerBlockEntity extends BlockEntity {
	/** Ticks of cooling per growth stage. 6000 (5 minutes) puts a flawless crystal about one Minecraft day away. */
	/** Five minutes of cooling per growth stage. */
	public static final int TICKS_PER_STAGE = 6000;
	private static int ticksPerStage = TICKS_PER_STAGE;

	private boolean solvent;
	private String metal = "";
	private String ligand = "water";
	private boolean impure;
	private int dissolved;
	private boolean cooling;
	private boolean slowCooling;
	private long coolTicks;

	public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
		super(LLContent.CRYSTALLIZER_BE, pos, state);
	}

	public boolean hasSolution() {
		return solvent && !metal.isEmpty();
	}

	public String metal() {
		return metal;
	}

	public String ligand() {
		return ligand;
	}

	public boolean cooling() {
		return cooling;
	}

	public int stage() {
		return cooling ? CrystalGrowth.stageAfter(coolTicks, ticksPerStage, CrystalGrowth.maxStage(slowCooling, impure)) : -1;
	}

	public boolean failed() {
		return hasSolution() && Chemistry.get().fails.containsKey(Chemistry.key(metal, ligand));
	}

	/** The solution's color, for the tint: pale water, then the complex's color. */
	public int color() {
		if (!hasSolution()) {
			return 0x6A8FD8;
		}
		if (failed()) {
			return 0x8A4A20;
		}
		int c = ComplexColor.of(Chemistry.get(), metal, ligand);
		return impure ? blend(c, 0xB0B0B0) : c;
	}

	private static int blend(int a, int b) {
		int r = (((a >> 16) & 255) + ((b >> 16) & 255)) / 2;
		int g = (((a >> 8) & 255) + ((b >> 8) & 255)) / 2;
		int bl = ((a & 255) + (b & 255)) / 2;
		return (r << 16) | (g << 8) | bl;
	}

	public static boolean isHeat(BlockState below) {
		return below.is(BlockTags.FIRE) || below.is(Blocks.LAVA) || below.is(Blocks.MAGMA_BLOCK)
				|| (below.getBlock() instanceof CampfireBlock && below.getValue(CampfireBlock.LIT));
	}

	/** Wool on at least three sides cools the vessel slowly. */
	public static boolean insulated(Level level, BlockPos pos) {
		int wool = 0;
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (level.getBlockState(pos.relative(d)).is(BlockTags.WOOL)) {
				wool++;
			}
		}
		return wool >= 3;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, CrystallizerBlockEntity be) {
		if (!be.hasSolution()) {
			return;
		}
		boolean heated = isHeat(level.getBlockState(pos.below()));
		if (heated) {
			if (be.cooling) {
				// heat again: the crystals dissolve and it starts over
				be.cooling = false;
				be.coolTicks = 0;
			}
			if (be.dissolved < CrystalGrowth.DISSOLVE_TICKS) {
				be.dissolved++;
			}
		} else if (be.dissolved >= CrystalGrowth.DISSOLVE_TICKS) {
			if (!be.cooling) {
				be.cooling = true;
				be.slowCooling = insulated(level, pos);
				be.coolTicks = 0;
			}
			be.coolTicks++;
		}
		be.setChanged();
		be.updateFill(level, pos, state);
	}

	private void updateFill(Level level, BlockPos pos, BlockState state) {
		int fill;
		if (!solvent) {
			fill = 0;
		} else if (!cooling || failed() || stage() < 1) {
			fill = 1;
		} else {
			fill = stage() >= CrystalGrowth.LARGE ? 3 : 2;
		}
		if (state.getValue(CrystallizerBlock.FILL) != fill) {
			level.setBlock(pos, state.setValue(CrystallizerBlock.FILL, fill), Block.UPDATE_ALL);
		}
	}

	boolean useItem(Player player, InteractionHand hand, ItemStack stack) {
		Level level = this.level;
		if (level == null || level.isClientSide()) {
			return isUseful(stack);
		}
		if (stack.is(Items.WATER_BUCKET) || isWaterBottle(stack)) {
			if (solvent) {
				return say(player, "ligand_lab.crystallizer.full");
			}
			solvent = true;
			if (!player.getAbilities().instabuild) {
				player.setItemInHand(hand, stack.is(Items.WATER_BUCKET) ? new ItemStack(Items.BUCKET) : new ItemStack(Items.GLASS_BOTTLE));
			}
			level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
			changed();
			return true;
		}
		if (stack.getItem() instanceof SaltItem salt) {
			if (!solvent) {
				return say(player, "ligand_lab.crystallizer.need_water");
			}
			if (metal.equals(salt.metal)) {
				// more of the same salt changes nothing, so keep it
				return say(player, "ligand_lab.crystallizer.salt_duplicate");
			}
			if (metal.isEmpty()) {
				metal = salt.metal;
			} else {
				impure = true;
			}
			stack.consume(1, player);
			changed();
			return say(player, impure ? "ligand_lab.crystallizer.impure" : "ligand_lab.crystallizer.salt_added");
		}
		if (stack.getItem() instanceof LigandItem lig) {
			if (!solvent) {
				return say(player, "ligand_lab.crystallizer.need_water");
			}
			if (dissolved >= CrystalGrowth.DISSOLVE_TICKS || cooling) {
				// the complex has formed: a new ligand now would swap it without any heating
				return say(player, "ligand_lab.crystallizer.ligand_too_late");
			}
			ligand = lig.ligand;
			stack.consume(1, player);
			changed();
			return say(player, "ligand_lab.crystallizer.ligand_added");
		}
		return false;
	}

	private static boolean isWaterBottle(ItemStack stack) {
		var contents = stack.get(DataComponents.POTION_CONTENTS);
		return stack.is(Items.POTION) && contents != null && contents.is(Potions.WATER);
	}

	private static boolean isUseful(ItemStack stack) {
		return stack.is(Items.WATER_BUCKET) || isWaterBottle(stack) || stack.getItem() instanceof SaltItem || stack.getItem() instanceof LigandItem;
	}

	void useEmptyHand(Player player) {
		if (level == null || level.isClientSide()) {
			return;
		}
		if (!hasSolution()) {
			say(player, solvent ? "ligand_lab.crystallizer.need_salt" : "ligand_lab.crystallizer.empty");
			return;
		}
		String formula = CrystalItems.formula(metal, ligand);
		if (!cooling) {
			int pct = dissolved * 100 / CrystalGrowth.DISSOLVE_TICKS;
			player.sendOverlayMessage(Component.translatable(pct >= 100 ? "ligand_lab.crystallizer.dissolved" : "ligand_lab.crystallizer.heating",
					formula, pct));
			return;
		}
		if (failed()) {
			player.sendSystemMessage(Component.translatable("ligand_lab.crystallizer.failed", formula,
					Chemistry.get().fails.get(Chemistry.key(metal, ligand))));
			reset();
			return;
		}
		int stage = stage();
		if (stage < 1) {
			player.sendOverlayMessage(Component.translatable("ligand_lab.crystallizer.growing", formula, CrystalItems.stageName(stage)));
			return;
		}
		int max = CrystalGrowth.maxStage(slowCooling, impure);
		if (stage < max && !player.isSecondaryUseActive()) {
			player.sendOverlayMessage(Component.translatable("ligand_lab.crystallizer.growing_harvestable", formula, CrystalItems.stageName(stage),
					CrystalItems.stageName(max)));
			return;
		}
		ItemStack crystals = CrystalItems.crystal(metal, ligand, stage, CrystalGrowth.harvestCount(stage, slowCooling));
		if (stage == CrystalGrowth.FLAWLESS && player instanceof net.minecraft.server.level.ServerPlayer sp) {
			org.remingtons.ligandlab.help.EventTrigger.fire(sp, "grow_flawless");
		}
		if (!player.getInventory().add(crystals)) {
			player.spawnAtLocation((net.minecraft.server.level.ServerLevel) player.level(), crystals);
		}
		level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2F);
		reset();
	}

	private void reset() {
		solvent = false;
		metal = "";
		ligand = "water";
		impure = false;
		dissolved = 0;
		cooling = false;
		coolTicks = 0;
		changed();
		if (level != null) {
			updateFill(level, worldPosition, getBlockState());
		}
	}

	private void changed() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
			updateFill(level, worldPosition, getBlockState());
		}
	}

	private static boolean say(Player player, String key) {
		player.sendOverlayMessage(Component.translatable(key));
		return true;
	}

	/** Breaking the vessel gives back the salt and the ligand that went in; the water spills. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!(level instanceof net.minecraft.server.level.ServerLevel server)) {
			return;
		}
		for (Item back : new Item[] {LLContent.SALTS.get(metal), LLContent.LIGANDS.get(ligand)}) {
			if (back != null) {
				Containers.dropItemStack(server, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(back));
			}
		}
		metal = "";
		ligand = "water";
	}

	/** For tests and screenshots: fill the vessel without a player. */
	public void testFill(String metal, String ligand) {
		this.solvent = true;
		this.metal = metal;
		this.ligand = ligand;
		changed();
	}

	/** For tests: skip straight to cooling. */
	public void testSetDissolved() {
		dissolved = CrystalGrowth.DISSOLVE_TICKS;
	}

	/** For game tests only: speed up growth, and put it back with {@link #TICKS_PER_STAGE}. */
	public static void testTicksPerStage(int ticks) {
		ticksPerStage = Math.max(1, ticks);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("Solvent", solvent);
		output.putString("Metal", metal);
		output.putString("Ligand", ligand);
		output.putBoolean("Impure", impure);
		output.putInt("Dissolved", dissolved);
		output.putBoolean("Cooling", cooling);
		output.putBoolean("Slow", slowCooling);
		output.putLong("CoolTicks", coolTicks);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		solvent = input.getBooleanOr("Solvent", false);
		metal = input.getStringOr("Metal", "");
		ligand = input.getStringOr("Ligand", "water");
		impure = input.getBooleanOr("Impure", false);
		dissolved = input.getIntOr("Dissolved", 0);
		cooling = input.getBooleanOr("Cooling", false);
		slowCooling = input.getBooleanOr("Slow", false);
		coolTicks = input.getLongOr("CoolTicks", 0L);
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
