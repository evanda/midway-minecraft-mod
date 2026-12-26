package org.remingtons.heattreat.test;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.remingtons.heattreat.HTContent;
import org.remingtons.heattreat.Quenching;
import org.remingtons.heattreat.block.AlloyCrucibleBlockEntity;
import org.remingtons.heattreat.block.ForgeBlockEntity;
import org.remingtons.heattreat.block.OilCauldronBlock;
import org.remingtons.heattreat.item.HeatState;
import org.remingtons.heattreat.item.HeatTreating;
import org.remingtons.heattreat.logic.HeatTreatModel.Medium;
import org.remingtons.heattreat.logic.HeatTreatModel.State;
import org.remingtons.heattreat.logic.HeatTreatModel.Temper;
import org.remingtons.heattreat.logic.SteelData;

public class HeatTreatGameTests {
	static final BlockPos AT = new BlockPos(2, 1, 2);
	static final BlockPos TANK = new BlockPos(4, 1, 2);

	@SuppressWarnings("removal")
	static ServerPlayer player(GameTestHelper h) {
		return h.makeMockServerPlayerInLevel();
	}

	static void hold(ServerPlayer p, ItemStack s) {
		p.setItemInHand(InteractionHand.MAIN_HAND, s);
	}

	static int count(ServerPlayer p, Predicate<ItemStack> m) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (m.test(s)) {
				n += s.getCount();
			}
		}
		return n;
	}

	static ItemStack find(ServerPlayer p, Predicate<ItemStack> m) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (m.test(p.getInventory().getItem(i))) {
				return p.getInventory().getItem(i);
			}
		}
		return ItemStack.EMPTY;
	}

	static void floor(GameTestHelper h) {
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 6; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	static void add(GameTestHelper h, ServerPlayer p, ItemStack s, int times) {
		for (int i = 0; i < times; i++) {
			hold(p, s.copyWithCount(1));
			h.useBlock(AT, p);
		}
	}

	static void useOn(GameTestHelper h, ServerPlayer p, BlockPos rel) {
		BlockPos abs = h.absolutePos(rel);
		Quenching.onUse(p, h.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
	}

	/** Items lying on the ground around a test position that match. */
	static int dropped(GameTestHelper h, BlockPos rel, Predicate<ItemStack> m) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2))) {
			if (m.test(e.getItem())) {
				n += e.getItem().getCount();
			}
		}
		return n;
	}

	static void breakBlock(GameTestHelper h, BlockPos rel) {
		h.getLevel().destroyBlock(h.absolutePos(rel), false);
	}

	static Predicate<ItemStack> is(Item item) {
		return s -> s.is(item);
	}

	@GameTest(maxTicks = 40)
	public void brokenCrucibleSpillsItsMetal(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COPPER_INGOT), 6);
		add(h, p, new ItemStack(HTContent.TIN_INGOT), 2);
		breakBlock(h, AT);
		h.assertBlockPresent(Blocks.AIR, AT);
		h.assertTrue(dropped(h, AT, is(Items.COPPER_INGOT)) == 6, "6 copper ingots spill out: " + dropped(h, AT, is(Items.COPPER_INGOT)));
		h.assertTrue(dropped(h, AT, is(HTContent.TIN_INGOT)) == 2, "2 tin ingots spill out");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void brokenForgeDropsToolAndFuel(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		forge.testInsert(new ItemStack(HTContent.TOOLS.get("steel_pickaxe")), 300F);
		forge.testFuel(ForgeBlockEntity.COAL_TICKS * 2 + 100);
		breakBlock(h, AT);
		h.assertBlockPresent(Blocks.AIR, AT);
		h.assertTrue(dropped(h, AT, is(HTContent.TOOLS.get("steel_pickaxe"))) == 1, "the pickaxe on the coals drops");
		h.assertTrue(dropped(h, AT, is(Items.CHARCOAL)) == 2, "two whole pieces of unburnt fuel drop as charcoal: "
				+ dropped(h, AT, is(Items.CHARCOAL)));
		h.assertTrue(dropped(h, AT, is(Items.COAL)) == 0, "fuel never comes back as coal");
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void brokenForgeReturnsFuelAsItWentIn(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COAL), 2);
		add(h, p, new ItemStack(Items.CHARCOAL), 3);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		h.assertTrue(forge.fuel() == ForgeBlockEntity.COAL_TICKS * 5, "all five pieces went in: " + forge.fuel());
		// nothing has caught yet, so every piece is unburnt
		breakBlock(h, AT);
		h.assertBlockPresent(Blocks.AIR, AT);
		h.assertTrue(dropped(h, AT, is(Items.COAL)) == 2, "2 coal back as coal: " + dropped(h, AT, is(Items.COAL)));
		h.assertTrue(dropped(h, AT, is(Items.CHARCOAL)) == 3, "3 charcoal back as charcoal: " + dropped(h, AT, is(Items.CHARCOAL)));
		// a coal block fits only an empty forge
		h.setBlock(AT, HTContent.FORGE);
		add(h, p, new ItemStack(Items.COAL_BLOCK), 1);
		forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		h.assertTrue(forge.fuel() == ForgeBlockEntity.COAL_TICKS * 9, "the coal block went in: " + forge.fuel());
		breakBlock(h, AT);
		h.assertTrue(dropped(h, AT, is(Items.COAL_BLOCK)) == 1, "the coal block back whole");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void forgeFuelStaysUnderTheCap(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ServerPlayer p = player(h);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		int cap = ForgeBlockEntity.MAX_FUEL / ForgeBlockEntity.COAL_TICKS;
		add(h, p, new ItemStack(Items.COAL), cap - 1);
		// a coal block would take it far past the cap
		ItemStack block = new ItemStack(Items.COAL_BLOCK);
		hold(p, block);
		h.useBlock(AT, p);
		h.assertTrue(block.getCount() == 1, "a coal block shouldn't go into a forge with no room for it");
		h.assertTrue(forge.fuel() == ForgeBlockEntity.COAL_TICKS * (cap - 1), "fuel unchanged: " + forge.fuel());
		add(h, p, new ItemStack(Items.COAL), 1);
		h.assertTrue(forge.fuel() == ForgeBlockEntity.MAX_FUEL, "the last coal fits exactly: " + forge.fuel());
		ItemStack coal = new ItemStack(Items.COAL);
		hold(p, coal);
		h.useBlock(AT, p);
		h.assertTrue(coal.getCount() == 1 && forge.fuel() == ForgeBlockEntity.MAX_FUEL, "a full forge takes no more coal");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 100)
	public void litEmptyForgeKeepsItsBurnTimeSaved(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COAL), 1);
		p.discard();
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		var chunk = h.getLevel().getChunkAt(h.absolutePos(AT));
		long[] savedAt = {-1};
		h.succeedWhen(() -> {
			if (savedAt[0] < 0) {
				h.assertTrue(forge.fuel() < ForgeBlockEntity.COAL_TICKS, "waiting for the coal to catch");
				// as if the chunk were saved now: the burning forge must mark it unsaved again
				chunk.tryMarkSaved();
				savedAt[0] = h.getTick();
			}
			h.assertTrue(h.getTick() - savedAt[0] > 25, "waiting a second or so");
			h.assertTrue(chunk.isUnsaved(), "a lit forge with nothing on it should still mark its burn time to be saved");
		});
	}

	@GameTest(maxTicks = 60)
	public void brokenForgeLosesTheBurningPiece(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.CHARCOAL), 1);
		add(h, p, new ItemStack(Items.COAL), 1);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		h.succeedWhen(() -> {
			h.assertTrue(forge.fuel() < ForgeBlockEntity.COAL_TICKS * 2, "the first piece caught: " + forge.fuel());
			breakBlock(h, AT);
			h.assertTrue(dropped(h, AT, is(Items.CHARCOAL)) == 0, "the burning charcoal is gone");
			h.assertTrue(dropped(h, AT, is(Items.COAL)) == 1, "the unburnt coal comes back as coal");
			p.discard();
		});
	}

	@GameTest(maxTicks = 40)
	public void crucibleMakesBronze(GameTestHelper h) {
		floor(h);
		h.setBlock(AT.below(), Blocks.CAMPFIRE);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COPPER_INGOT), 6);
		add(h, p, new ItemStack(HTContent.TIN_INGOT), 2);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		h.assertTrue(be.contents().get("copper") == 6 && be.contents().get("tin") == 2, "crucible holds 6 copper, 2 tin: " + be.describe());
		be.testMelt();
		hold(p, ItemStack.EMPTY);
		h.useBlock(AT, p);
		h.assertTrue(count(p, s -> s.is(HTContent.BRONZE_INGOT)) == 8, "6 copper + 2 tin pours 8 bronze");
		h.assertTrue(be.contents().isEmpty(), "empty after pouring");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void crucibleRefusesAWrongRatio(GameTestHelper h) {
		floor(h);
		h.setBlock(AT.below(), Blocks.CAMPFIRE);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COPPER_INGOT), 5);
		add(h, p, new ItemStack(HTContent.TIN_INGOT), 2);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		be.testMelt();
		hold(p, ItemStack.EMPTY);
		h.useBlock(AT, p);
		h.assertTrue(count(p, s -> s.is(HTContent.BRONZE_INGOT)) == 0, "5 copper + 2 tin isn't bronze");
		h.assertTrue(be.contents().get("copper") == 5, "the metal stays in");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void ironAndCoalMakeSteel(GameTestHelper h) {
		floor(h);
		h.setBlock(AT.below(), Blocks.MAGMA_BLOCK);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.IRON_INGOT), 8);
		add(h, p, new ItemStack(Items.COAL), 3);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		be.testMelt();
		hold(p, ItemStack.EMPTY);
		h.useBlock(AT, p);
		h.assertTrue(count(p, s -> s.is(HTContent.HIGH_CARBON_STEEL_INGOT)) == 8, "8 iron + 3 coal pours 8 high-carbon steel");
		p.discard();
		h.succeed();
	}

	static void tipOut(GameTestHelper h, ServerPlayer p) {
		hold(p, ItemStack.EMPTY);
		p.setShiftKeyDown(true);
		h.useBlock(AT, p);
		p.setShiftKeyDown(false);
	}

	@GameTest(maxTicks = 40)
	public void charcoalTipsOutAsCharcoal(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.IRON_INGOT), 3);
		add(h, p, new ItemStack(Items.CHARCOAL), 2);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		h.assertTrue(be.contents().get("coal") == 2, "charcoal counts as carbon: " + be.contents());
		tipOut(h, p);
		h.assertTrue(count(p, is(Items.CHARCOAL)) == 2, "2 charcoal come back as charcoal");
		h.assertTrue(count(p, is(Items.COAL)) == 0, "no coal from charcoal");
		h.assertTrue(count(p, is(Items.IRON_INGOT)) == 3, "the iron comes back");
		h.assertTrue(be.items().isEmpty(), "empty after tipping out");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void charcoalStillMakesSteel(GameTestHelper h) {
		floor(h);
		h.setBlock(AT.below(), Blocks.MAGMA_BLOCK);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.IRON_INGOT), 8);
		add(h, p, new ItemStack(Items.CHARCOAL), 1);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		be.testMelt();
		hold(p, ItemStack.EMPTY);
		h.useBlock(AT, p);
		h.assertTrue(count(p, is(HTContent.MILD_STEEL_INGOT)) == 8, "8 iron + 1 charcoal pours 8 mild steel");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 40)
	public void steelGradesTipOutUnchanged(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(HTContent.HIGH_CARBON_STEEL_INGOT), 5);
		add(h, p, new ItemStack(HTContent.MEDIUM_CARBON_STEEL_INGOT), 2);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		h.assertTrue(be.contents().get("steel") == 7, "every grade counts as steel: " + be.contents());
		tipOut(h, p);
		h.assertTrue(count(p, is(HTContent.HIGH_CARBON_STEEL_INGOT)) == 5, "high-carbon steel comes back as high-carbon steel");
		h.assertTrue(count(p, is(HTContent.MEDIUM_CARBON_STEEL_INGOT)) == 2, "medium-carbon steel comes back as medium-carbon steel");
		h.assertTrue(count(p, is(HTContent.MILD_STEEL_INGOT)) == 0, "nothing turns into mild steel");
		p.discard();
		h.succeed();
	}

	/**
	 * Heat Treat's game tests run without Ligand Lab, and the test mod tags gold ingots as {@code c:ingots/nickel} to
	 * stand in for another mod's nickel ingot. It must come back out as itself.
	 */
	@GameTest(maxTicks = 40)
	public void otherModsNickelTipsOutIntact(GameTestHelper h) {
		h.assertTrue(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ligand_lab", "nickel_ingot")) == Items.AIR,
				"these tests run without Ligand Lab");
		floor(h);
		h.setBlock(AT, HTContent.ALLOY_CRUCIBLE);
		ServerPlayer p = player(h);
		add(h, p, new ItemStack(Items.COPPER_INGOT), 3);
		add(h, p, new ItemStack(Items.GOLD_INGOT), 1);
		AlloyCrucibleBlockEntity be = (AlloyCrucibleBlockEntity) h.getBlockEntity(AT, AlloyCrucibleBlockEntity.class);
		h.assertTrue(be.contents().get("nickel") == 1, "a c:ingots/nickel item counts as nickel: " + be.contents());
		tipOut(h, p);
		h.assertTrue(count(p, is(Items.GOLD_INGOT)) == 1, "the tagged nickel ingot comes back intact");
		h.assertTrue(count(p, is(Items.COPPER_INGOT)) == 3, "the copper comes back");
		// a crucible saved by an older version stored only the metal's name: hand back the first tagged ingot
		be.testAdd("nickel", 1);
		tipOut(h, p);
		h.assertTrue(count(p, is(Items.GOLD_INGOT)) == 2, "an old crucible's nickel comes back as the first c:ingots/nickel item");
		p.discard();
		h.succeed();
	}

	/** Heat a medium-carbon pickaxe to cherry red, take it out and quench it in oil. */
	@GameTest(maxTicks = 700)
	public void forgeAndOilQuenchHarden(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		h.setBlock(TANK, HTContent.OIL_CAULDRON.defaultBlockState().setValue(OilCauldronBlock.LEVEL, 3));
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		forge.testFuel(2000);
		ServerPlayer p = player(h);
		ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
		int baseMax = pick.getMaxDamage();
		hold(p, pick);
		h.useBlock(AT, p);
		h.assertTrue(!forge.item().isEmpty(), "the pickaxe went in");
		h.succeedWhen(() -> {
			h.assertTrue(forge.temp() >= SteelData.get().hardenAbove + 20, "heating: " + forge.temp());
			hold(p, ItemStack.EMPTY);
			h.useBlock(AT, p);
			ItemStack hot = find(p, s -> s.is(HTContent.TOOLS.get("steel_pickaxe")));
			h.assertTrue(HeatTreating.get(hot).austenite(), "out of the forge it's ready to harden");
			h.assertTrue(hot.has(DataComponents.CUSTOM_MODEL_DATA), "it glows");
			p.getInventory().removeItem(hot);
			hold(p, hot);
			useOn(h, p, TANK);
			ItemStack q = p.getMainHandItem();
			HeatState s = HeatTreating.get(q);
			h.assertTrue(s.stateValue() == State.QUENCHED, "oil quench hardens it: " + s);
			h.assertTrue(q.getMaxDamage() < baseMax, "quenched medium steel is less tough: " + q.getMaxDamage() + " vs " + baseMax);
			h.assertTrue(!q.has(DataComponents.CUSTOM_MODEL_DATA), "no glow once quenched");
			p.discard();
		});
	}

	/** A quenched tool reheated to about 280 C and cooled is tempered purple or blue. Hardened steel warms slowly. */
	@GameTest(maxTicks = 400)
	public void reheatingTempers(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		forge.testFuel(2000);
		ServerPlayer p = player(h);
		ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
		long now = h.getLevel().getGameTime();
		pick.set(HTContent.HEAT, new HeatState("high", "quenched", "none", 20F, now, false, 20F));
		hold(p, pick);
		h.useBlock(AT, p);
		h.succeedWhen(() -> {
			h.assertTrue(forge.temp() >= 275, "warming: " + forge.temp());
			hold(p, ItemStack.EMPTY);
			h.useBlock(AT, p);
			ItemStack out = find(p, s -> s.is(HTContent.TOOLS.get("steel_pickaxe")));
			HeatState s = HeatTreating.settle(HeatTreating.get(out), h.getLevel().getGameTime() + 4000);
			h.assertTrue(s.stateValue() == State.TEMPERED && s.temperValue().ordinal() >= Temper.PURPLE.ordinal(), "tempered: " + s);
			p.discard();
		});
	}

	/** Take a quenched pickaxe out as soon as it shows straw: it tempers straw, the hardest temper. */
	@GameTest(maxTicks = 200)
	public void temperToStraw(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		forge.testFuel(2000);
		ServerPlayer p = player(h);
		ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
		long now = h.getLevel().getGameTime();
		pick.set(HTContent.HEAT, new HeatState("high", "quenched", "none", 20F, now, false, 20F));
		hold(p, pick);
		h.useBlock(AT, p);
		SteelData d = SteelData.get();
		forge.testSetTemp(d.temperStraw - 15);
		h.succeedWhen(() -> {
			h.assertTrue(forge.temp() >= d.temperStraw + 5, "warming: " + forge.temp());
			h.assertTrue(forge.temp() < d.temperBronze, "still straw when taken out: " + forge.temp());
			hold(p, ItemStack.EMPTY);
			h.useBlock(AT, p);
			ItemStack out = find(p, s -> s.is(HTContent.TOOLS.get("steel_pickaxe")));
			HeatState s = HeatTreating.settle(HeatTreating.get(out), h.getLevel().getGameTime() + 4000);
			h.assertTrue(s.stateValue() == State.TEMPERED && s.temperValue() == Temper.STRAW, "tempered straw: " + s);
			p.discard();
		});
	}

	/** Reheated past the temper range (but not to hardening) and cooled: over-tempered, soft like annealed steel. */
	@GameTest(maxTicks = 20)
	public void overTemperingSoftens(GameTestHelper h) {
		float hot = SteelData.get().temperMax + 50;
		HeatState s = HeatTreating.settle(new HeatState("high", "quenched", "none", hot, 0L, false, hot), 4000);
		h.assertTrue(s.stateValue() == State.ANNEALED, "over-tempered: " + s);
		HeatState blue = HeatTreating.settle(new HeatState("high", "quenched", "none", 400F, 0L, false, 400F), 4000);
		h.assertTrue(blue.stateValue() == State.TEMPERED && blue.temperValue() == Temper.BLUE, "blue below temper max: " + blue);
		h.succeed();
	}

	/** steel.json and alloys.json load through the server's data packs (the jar's copy, unless a pack overrides them). */
	@GameTest(maxTicks = 20)
	public void dataFilesLoadFromDataPacks(GameTestHelper h) {
		org.remingtons.heattreat.HTData.Loaded loaded = org.remingtons.heattreat.HTData.load(h.getLevel().getServer().getResourceManager());
		h.assertTrue(loaded.steel() != null, "steel.json found in the data packs");
		h.assertTrue(loaded.alloys() != null && !loaded.alloys().isEmpty(), "alloys.json found in the data packs");
		h.assertTrue(loaded.steel().temperMax == SteelData.get().temperMax && loaded.steel().temperHeatTicks == SteelData.get().temperHeatTicks,
				"the loaded numbers are the ones in use");
		h.succeed();
	}

	/** Settling in the air: tempering only ever moves toward blue, and waits until the tool has cooled. */
	@GameTest(maxTicks = 20)
	public void settleTempersOnlyOnceCoolAndOnlyUpward(GameTestHelper h) {
		HeatState blueWarmedToStraw = HeatTreating.settle(new HeatState("medium", "tempered", "blue", 220F, 0L, false, 220F), 4000);
		h.assertTrue(blueWarmedToStraw.stateValue() == State.TEMPERED && blueWarmedToStraw.temperValue() == Temper.BLUE,
				"a blue temper isn't undone by a gentler reheat: " + blueWarmedToStraw);
		HeatState neverWarm = HeatTreating.settle(new HeatState("medium", "quenched", "none", 120F, 0L, false, 120F), 4000);
		h.assertTrue(neverWarm.stateValue() == State.QUENCHED, "never warm enough to temper: " + neverWarm);
		HeatState stillHot = HeatTreating.settle(new HeatState("medium", "quenched", "none", 280F, 0L, false, 280F), 5);
		h.assertTrue(stillHot.stateValue() == State.QUENCHED, "not tempered until it cools below 150 C: " + stillHot);
		HeatState strawToPurple = HeatTreating.settle(new HeatState("medium", "tempered", "straw", 280F, 0L, false, 280F), 4000);
		h.assertTrue(strawToPurple.temperValue() == Temper.PURPLE, "a hotter reheat moves the temper on: " + strawToPurple);
		h.succeed();
	}

	/** Quenching: hot enough hardens, too cool doesn't, and high-carbon steel in water cracks some of the time (200 tries each). */
	@GameTest(maxTicks = 20)
	public void quenchOutcomes(GameTestHelper h) {
		long now = h.getLevel().getGameTime();
		SteelData d = SteelData.get();
		Item pickaxe = HTContent.TOOLS.get("steel_pickaxe");
		ItemStack low = new ItemStack(pickaxe);
		low.set(HTContent.HEAT, new HeatState("low", "as_forged", "none", 900F, now, true, 900F));
		HeatTreating.QuenchResult r = HeatTreating.quench(low, now, Medium.WATER, RandomSource.create(1));
		HeatState s = HeatTreating.get(low);
		h.assertTrue(r == HeatTreating.QuenchResult.HARDENED && s.stateValue() == State.QUENCHED && !s.austenite() && s.temp() == d.waterTo,
				"mild steel never cracks and hardens in water: " + r + " " + s);
		ItemStack cool = new ItemStack(pickaxe);
		cool.set(HTContent.HEAT, new HeatState("medium", "as_forged", "none", d.critical - 50F, now, true, 800F));
		r = HeatTreating.quench(cool, now, Medium.OIL, RandomSource.create(1));
		h.assertTrue(r == HeatTreating.QuenchResult.TOO_COOL && HeatTreating.get(cool).stateValue() == State.AS_FORGED,
				"below the critical temperature it doesn't harden: " + r + " " + HeatTreating.get(cool));
		int waterCracks = 0, oilCracks = 0;
		// one random sequence: the first draw of neighbouring seeds is nearly the same number
		RandomSource random = RandomSource.create(20261224L);
		for (int i = 0; i < 200; i++) {
			for (Medium m : Medium.values()) {
				ItemStack high = new ItemStack(pickaxe);
				high.set(HTContent.HEAT, new HeatState("high", "as_forged", "none", 900F, now, true, 900F));
				if (HeatTreating.quench(high, now, m, random) == HeatTreating.QuenchResult.CRACKED) {
					if (m == Medium.WATER) {
						waterCracks++;
					} else {
						oilCracks++;
					}
				}
			}
		}
		h.assertTrue(waterCracks > 10 && waterCracks < 80 && oilCracks < waterCracks,
				"high carbon cracks about 20% in water, less in oil: water " + waterCracks + ", oil " + oilCracks + " of 200 each");
		h.succeed();
	}

	/** Let the fire go out with a hot tool inside: annealed. */
	@GameTest(maxTicks = 400)
	public void forgeAnneals(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, HTContent.FORGE);
		ForgeBlockEntity forge = (ForgeBlockEntity) h.getBlockEntity(AT, ForgeBlockEntity.class);
		ServerPlayer p = player(h);
		ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
		long now = h.getLevel().getGameTime();
		pick.set(HTContent.HEAT, new HeatState("high", "quenched", "none", 800F, now, true, 800F));
		hold(p, pick);
		h.useBlock(AT, p);
		forge.testSetTemp(SteelData.get().normalizeBelow + 8);
		h.succeedWhen(() -> {
			HeatState s = HeatTreating.get(forge.item());
			h.assertTrue(s.stateValue() == State.ANNEALED, "slow cooling in the forge anneals: " + s);
			p.discard();
		});
	}

	@GameTest(maxTicks = 20)
	public void airCoolingNormalizes(GameTestHelper h) {
		HeatState hot = new HeatState("medium", "quenched", "none", 900F, 0L, true, 900F);
		HeatState s = HeatTreating.settle(hot, 3000);
		h.assertTrue(s.stateValue() == State.AS_FORGED && !s.austenite(), "cooled in air: as forged " + s);
		HeatState justOut = HeatTreating.settle(hot, 60);
		h.assertTrue(justOut.austenite(), "still hot after 3 seconds");
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void quenchOilFillsACauldron(GameTestHelper h) {
		floor(h);
		h.setBlock(TANK, Blocks.CAULDRON);
		ServerPlayer p = player(h);
		hold(p, new ItemStack(HTContent.QUENCH_OIL, 3));
		useOn(h, p, TANK);
		h.assertBlockPresent(HTContent.OIL_CAULDRON, TANK);
		useOn(h, p, TANK);
		h.assertTrue(h.getBlockState(TANK).getValue(OilCauldronBlock.LEVEL) == 2, "second bottle raises the oil");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void tooCoolToHarden(GameTestHelper h) {
		floor(h);
		h.setBlock(TANK, Blocks.WATER_CAULDRON);
		ServerPlayer p = player(h);
		ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
		hold(p, pick);
		useOn(h, p, TANK);
		h.assertTrue(HeatTreating.get(p.getMainHandItem()).stateValue() == State.AS_FORGED, "a cold tool doesn't harden");
		p.discard();
		h.succeed();
	}
}
