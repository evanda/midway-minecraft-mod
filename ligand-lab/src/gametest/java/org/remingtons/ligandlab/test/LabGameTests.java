package org.remingtons.ligandlab.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.LigandLab;
import org.remingtons.ligandlab.block.CrystalBlock;
import org.remingtons.ligandlab.block.CrystalBlockEntity;
import org.remingtons.ligandlab.block.CrystallizerBlockEntity;
import org.remingtons.ligandlab.chem.Chemistry;
import org.remingtons.ligandlab.chem.CrystalField;
import org.remingtons.ligandlab.chem.CrystalGrowth;
import org.remingtons.ligandlab.item.CharmItem;
import org.remingtons.ligandlab.item.CrystalItems;

public class LabGameTests {
	static final BlockPos AT = new BlockPos(2, 1, 2);

	@SuppressWarnings("removal")
	static ServerPlayer player(GameTestHelper h) {
		return h.makeMockServerPlayerInLevel();
	}

	static void hold(Player p, ItemStack stack) {
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	static int count(ServerPlayer p, java.util.function.Predicate<ItemStack> match) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (match.test(s)) {
				n += s.getCount();
			}
		}
		return n;
	}

	static void floor(GameTestHelper h) {
		for (int x = 0; x < 6; x++) {
			for (int z = 0; z < 6; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	/** Fill a crystallizer by hand, skip the heating, then let it cool and harvest. */
	@GameTest(maxTicks = 200)
	public void crystallizerGrowsACrystal(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		ServerPlayer p = player(h);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("cu_ii")));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.LIGANDS.get("ammonia")));
		h.useBlock(AT, p);
		CrystallizerBlockEntity be = (CrystallizerBlockEntity) h.getBlockEntity(AT, CrystallizerBlockEntity.class);
		h.assertTrue(be.hasSolution() && be.metal().equals("cu_ii") && be.ligand().equals("ammonia"), "solution should hold copper and ammonia");
		CrystallizerBlockEntity.testTicksPerStage(10);
		be.testSetDissolved();
		h.succeedWhen(() -> {
			h.assertTrue(be.cooling() && be.stage() == CrystalGrowth.maxStage(false, false),
					"stage " + be.stage() + " should reach " + CrystalGrowth.maxStage(false, false));
			hold(p, ItemStack.EMPTY);
			h.useBlock(AT, p);
			CrystallizerBlockEntity.testTicksPerStage(CrystallizerBlockEntity.TICKS_PER_STAGE);
			int got = count(p, s -> s.is(LLContent.CRYSTAL_CLUSTER.asItem()) && CrystalItems.metal(s).equals("cu_ii")
					&& CrystalItems.ligand(s).equals("ammonia") && CrystalItems.stage(s) == CrystalGrowth.maxStage(false, false));
			h.assertTrue(got > 0, "harvest should give copper ammine crystals");
			h.assertFalse(be.hasSolution(), "the vessel should be empty after harvest");
			p.discard();
		});
	}

	/** Items lying on the ground around a test position that match. */
	static int dropped(GameTestHelper h, BlockPos rel, java.util.function.Predicate<ItemStack> match) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(2))) {
			if (match.test(e.getItem())) {
				n += e.getItem().getCount();
			}
		}
		return n;
	}

	@GameTest(maxTicks = 40)
	public void brokenCrystallizerGivesBackSaltAndLigand(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		ServerPlayer p = player(h);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("cu_ii")));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.LIGANDS.get("ammonia")));
		h.useBlock(AT, p);
		h.getLevel().destroyBlock(h.absolutePos(AT), false);
		h.assertBlockPresent(Blocks.AIR, AT);
		h.assertTrue(dropped(h, AT, s -> s.is(LLContent.SALTS.get("cu_ii"))) == 1, "the copper salt drops");
		h.assertTrue(dropped(h, AT, s -> s.is(LLContent.LIGANDS.get("ammonia"))) == 1, "the ammonia flask drops");
		p.discard();
		h.succeed();
	}

	/** A furnace boils a water bottle down to sea salt, but not a brewed potion. */
	@GameTest(maxTicks = 300)
	public void onlyWaterBottlesSmeltToSalt(GameTestHelper h) {
		floor(h);
		BlockPos water = new BlockPos(1, 1, 1);
		BlockPos swift = new BlockPos(3, 1, 1);
		h.setBlock(water, Blocks.FURNACE);
		h.setBlock(swift, Blocks.FURNACE);
		FurnaceBlockEntity a = (FurnaceBlockEntity) h.getBlockEntity(water, FurnaceBlockEntity.class);
		FurnaceBlockEntity b = (FurnaceBlockEntity) h.getBlockEntity(swift, FurnaceBlockEntity.class);
		a.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		a.setItem(1, new ItemStack(Items.COAL));
		b.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
		b.setItem(1, new ItemStack(Items.COAL));
		h.succeedWhen(() -> {
			h.assertTrue(a.getItem(2).is(LLContent.LIGANDS.get("chloride")), "a water bottle smelts to sea salt");
			h.assertTrue(b.getItem(2).isEmpty(), "a potion of swiftness gives no salt");
			h.assertTrue(b.getItem(0).is(Items.POTION), "the potion stays in the furnace");
		});
	}

	/** A ligand can be changed while the salt dissolves, but not once the solution has formed or crystals are growing. */
	@GameTest(maxTicks = 40)
	public void ligandRefusedOnceDissolved(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		// a survival player, so a used item really is used up
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("cu_ii")));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.LIGANDS.get("chloride")));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.LIGANDS.get("ammonia")));
		h.useBlock(AT, p);
		CrystallizerBlockEntity be = (CrystallizerBlockEntity) h.getBlockEntity(AT, CrystallizerBlockEntity.class);
		h.assertTrue(be.ligand().equals("ammonia"), "before it dissolves the ligand can still change: " + be.ligand());
		be.testSetDissolved();
		hold(p, new ItemStack(LLContent.LIGANDS.get("en")));
		h.useBlock(AT, p);
		h.assertTrue(be.ligand().equals("ammonia"), "once dissolved a new ligand is refused: " + be.ligand());
		h.assertTrue(p.getMainHandItem().is(LLContent.LIGANDS.get("en")) && p.getMainHandItem().getCount() == 1,
				"the refused ligand isn't used up");
		h.runAfterDelay(3, () -> {
			h.assertTrue(be.cooling(), "no heat, so it's cooling and growing");
			h.useBlock(AT, p);
			h.assertTrue(be.ligand().equals("ammonia"), "a new ligand is refused while crystals grow: " + be.ligand());
			h.assertTrue(p.getMainHandItem().getCount() == 1, "the refused ligand still isn't used up");
			h.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void duplicateSaltIsNotUsedUp(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		// a survival player, so a used item really is used up
		Player p = h.makeMockPlayer(GameType.SURVIVAL);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("ni_ii"), 2));
		h.useBlock(AT, p);
		h.assertTrue(p.getMainHandItem().getCount() == 1, "the first salt goes in");
		h.useBlock(AT, p);
		h.assertTrue(p.getMainHandItem().getCount() == 1, "the same salt again is refused and kept");
		CrystallizerBlockEntity be = (CrystallizerBlockEntity) h.getBlockEntity(AT, CrystallizerBlockEntity.class);
		h.assertTrue(be.metal().equals("ni_ii"), "still nickel: " + be.metal());
		h.assertTrue(be.color() == org.remingtons.ligandlab.chem.ComplexColor.of(Chemistry.get(), "ni_ii", "water"),
				"a duplicate salt doesn't make it cloudy");
		h.succeed();
	}

	/** Iron(III) with ammonia can't form a complex; it fails and empties. */
	@GameTest(maxTicks = 100)
	public void ironAmmoniaFails(GameTestHelper h) {
		ironFailsWith(h, "ammonia");
	}

	/** Iron(III) with en fails the same way: en is a base too, so iron hydroxide sludge forms instead of a crystal. */
	@GameTest(maxTicks = 100)
	public void ironEnFails(GameTestHelper h) {
		ironFailsWith(h, "en");
	}

	private static void ironFailsWith(GameTestHelper h, String ligand) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		ServerPlayer p = player(h);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("fe_iii")));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.LIGANDS.get(ligand)));
		h.useBlock(AT, p);
		CrystallizerBlockEntity be = (CrystallizerBlockEntity) h.getBlockEntity(AT, CrystallizerBlockEntity.class);
		be.testSetDissolved();
		h.runAfterDelay(5, () -> {
			h.assertTrue(be.failed(), "iron(III) + " + ligand + " should fail");
			hold(p, ItemStack.EMPTY);
			h.useBlock(AT, p);
			h.assertFalse(be.hasSolution(), "a failed batch is poured out");
			h.assertTrue(count(p, s -> s.is(LLContent.CRYSTAL_CLUSTER.asItem())) == 0, "no crystals from a failed batch");
			p.discard();
			h.succeed();
		});
	}

	/** Heat from a campfire below dissolves; a wool jacket on three sides means slow cooling. */
	@GameTest(maxTicks = 700)
	public void heatDissolvesAndWoolSlowsCooling(GameTestHelper h) {
		floor(h);
		h.setBlock(AT.below(), Blocks.CAMPFIRE);
		h.setBlock(AT, LLContent.CRYSTALLIZER);
		h.setBlock(AT.north(), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
		h.setBlock(AT.east(), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
		h.setBlock(AT.west(), Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE));
		ServerPlayer p = player(h);
		hold(p, new ItemStack(Items.WATER_BUCKET));
		h.useBlock(AT, p);
		hold(p, new ItemStack(LLContent.SALTS.get("ni_ii")));
		h.useBlock(AT, p);
		CrystallizerBlockEntity be = (CrystallizerBlockEntity) h.getBlockEntity(AT, CrystallizerBlockEntity.class);
		h.runAfterDelay(CrystalGrowth.DISSOLVE_TICKS + 5, () -> {
			h.assertFalse(be.cooling(), "still heated, so not cooling yet");
			h.setBlock(AT.below(), Blocks.STONE);
			h.runAfterDelay(3, () -> {
				h.assertTrue(be.cooling(), "cooling once the heat is gone");
				h.assertTrue(CrystalGrowth.maxStage(true, false) == CrystalGrowth.FLAWLESS, "slow cooling can reach flawless");
				p.discard();
				h.succeed();
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void labBenchMakesSaltsAndCharms(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.LAB_BENCH);
		ServerPlayer p = player(h);
		hold(p, new ItemStack(LLContent.COBALT_INGOT));
		h.useBlock(AT, p);
		h.assertTrue(count(p, s -> s.is(LLContent.SALTS.get("co_ii"))) >= 2, "a cobalt ingot gives cobalt(II) salt");
		p.getInventory().add(new ItemStack(Items.REDSTONE, 4));
		hold(p, new ItemStack(LLContent.SALTS.get("co_ii")));
		h.useBlock(AT, p);
		h.assertTrue(count(p, s -> s.is(LLContent.SALTS.get("co_iii"))) >= 1, "redstone oxidizes cobalt(II) to cobalt(III)");
		p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 4));
		hold(p, CrystalItems.crystal("co_ii", "water", CrystalGrowth.MEDIUM, 1));
		h.useBlock(AT, p);
		int expected = CrystalField.of(Chemistry.get(), "co_ii", "water").unpaired();
		int charms = count(p, s -> s.is(LLContent.CHARM) && CharmItem.unpaired(s) == expected);
		h.assertTrue(charms == 1, "a crystal and copper make a charm with " + expected + " unpaired electrons");
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 80)
	public void humiditySensorTurnsPinkNearWater(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTAL_CLUSTER.defaultBlockState().setValue(CrystalBlock.STAGE, 2));
		CrystalBlockEntity be = (CrystalBlockEntity) h.getBlockEntity(AT, CrystalBlockEntity.class);
		be.set("co_ii", "chloride");
		h.assertFalse(h.getBlockState(AT).getValue(CrystalBlock.ACTIVE), "dry to start");
		h.setBlock(AT.east(), Blocks.WATER);
		h.succeedWhen(() -> {
			h.assertTrue(h.getBlockState(AT).getValue(CrystalBlock.ACTIVE), "wet sensor should be active");
			h.assertTrue(be.color() == CrystalBlockEntity.PINK, "wet sensor shows pink");
			h.assertTrue(h.getBlockState(AT).getSignal(h.getLevel(), h.absolutePos(AT), net.minecraft.core.Direction.EAST) > 0,
					"wet sensor gives redstone power");
		});
	}

	@GameTest(maxTicks = 100)
	public void ironDetectorFindsOre(GameTestHelper h) {
		floor(h);
		h.setBlock(AT, LLContent.CRYSTAL_CLUSTER.defaultBlockState().setValue(CrystalBlock.STAGE, 2));
		CrystalBlockEntity be = (CrystalBlockEntity) h.getBlockEntity(AT, CrystalBlockEntity.class);
		be.set("fe_ii", "phen");
		h.setBlock(new BlockPos(5, 0, 5), Blocks.IRON_ORE);
		h.succeedWhen(() -> h.assertTrue(h.getBlockState(AT).getValue(CrystalBlock.ACTIVE), "iron ore within 8 blocks lights it"));
	}

	@GameTest(maxTicks = 100)
	public void charmPullsItems(GameTestHelper h) {
		floor(h);
		ServerPlayer p = player(h);
		Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
		p.teleportTo(at.x, at.y, at.z);
		ItemStack charm = new ItemStack(LLContent.CHARM);
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("metal", "cr_iii");
		tag.putString("ligand", "water");
		tag.putInt("unpaired", 3);
		charm.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		p.getInventory().add(charm);
		ItemEntity item = h.spawnItem(Items.DIAMOND, new Vec3(4.5, 1, 4.5));
		item.setPickUpDelay(1000);
		double start = item.position().distanceTo(p.position());
		h.onEachTick(() -> LigandLab.charmPull(p));
		h.succeedWhen(() -> {
			double d = item.position().distanceTo(p.position());
			h.assertTrue(d < start - 1.5, "item should be pulled closer (" + start + " -> " + d + ")");
			p.discard();
		});
	}

	/** An item the player just threw flies away from them while it's on pickup delay; the charm doesn't pull it back. */
	@GameTest(maxTicks = 40)
	public void charmLetsThrownItemsGo(GameTestHelper h) {
		floor(h);
		ServerPlayer p = player(h);
		Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
		p.teleportTo(at.x, at.y, at.z);
		ItemStack charm = new ItemStack(LLContent.CHARM);
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("metal", "cr_iii");
		tag.putString("ligand", "water");
		tag.putInt("unpaired", 3);
		charm.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
		p.getInventory().add(charm);
		ItemEntity item = h.spawnItem(Items.DIAMOND, new Vec3(4.5, 1, 4.5));
		item.setDeltaMovement(Vec3.ZERO);
		item.setThrower(p);
		item.setPickUpDelay(1000);
		double start = item.position().distanceTo(p.position());
		h.onEachTick(() -> LigandLab.charmPull(p));
		h.runAtTickTime(20, () -> {
			double d = item.position().distanceTo(p.position());
			h.assertTrue(d > start - 0.5, "a just-thrown item isn't pulled back (" + start + " -> " + d + ")");
			p.discard();
			h.succeed();
		});
	}

	/** Unknown metal or ligand names in a crystal's custom data read as the defaults instead of breaking its name and tooltip. */
	@GameTest(maxTicks = 20)
	public void unknownCrystalDataFallsBack(GameTestHelper h) {
		ItemStack odd = CrystalItems.crystal("unobtainium", "custard", 1, 1);
		h.assertTrue(CrystalItems.metal(odd).equals(Chemistry.DEFAULT_METAL), "metal falls back: " + CrystalItems.metal(odd));
		h.assertTrue(CrystalItems.ligand(odd).equals(Chemistry.DEFAULT_LIGAND), "ligand falls back: " + CrystalItems.ligand(odd));
		h.assertTrue(!odd.getHoverName().getString().isEmpty(), "it still has a name");
		h.assertTrue(CrystalItems.describe("unobtainium", "custard") != null, "and a tooltip line");
		h.succeed();
	}

	/** chemistry.json loads through the server's data packs (the jar's copy, unless a pack overrides it). */
	@GameTest(maxTicks = 20)
	public void chemistryLoadsFromDataPacks(GameTestHelper h) {
		Chemistry loaded = org.remingtons.ligandlab.LLData.load(h.getLevel().getServer().getResourceManager());
		h.assertTrue(loaded != null, "chemistry.json found in the data packs");
		h.assertTrue(loaded.metals.keySet().equals(Chemistry.get().metals.keySet()) && loaded.colors.equals(Chemistry.get().colors),
				"the loaded table is the one in use");
		h.succeed();
	}

	/** Every metal and ligand pair makes a crystal named by its formula, with a tooltip line and its own color. */
	@GameTest(maxTicks = 20)
	public void everyPairMakesANamedCrystal(GameTestHelper h) {
		Chemistry chem = Chemistry.get();
		for (String metal : chem.metals.keySet()) {
			for (String ligand : chem.ligands.keySet()) {
				ItemStack c = CrystalItems.crystal(metal, ligand, 1, 1);
				String formula = CrystalItems.formula(metal, ligand);
				h.assertTrue(formula.equals(org.remingtons.ligandlab.chem.Formula.of(chem, metal, ligand)), "formula for " + metal + "+" + ligand);
				h.assertTrue(c.getHoverName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
						&& java.util.Arrays.asList(tc.getArgs()).contains(formula), metal + "+" + ligand + " name: " + c.getHoverName());
				h.assertTrue(CrystalItems.describe(metal, ligand) != null, "tooltip for " + metal + "+" + ligand);
				h.assertTrue(c.has(net.minecraft.core.component.DataComponents.DYED_COLOR), "color for " + metal + "+" + ligand);
			}
		}
		h.succeed();
	}
}
