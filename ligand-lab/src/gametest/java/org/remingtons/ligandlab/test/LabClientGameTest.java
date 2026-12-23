package org.remingtons.ligandlab.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.block.CrystalBlock;
import org.remingtons.ligandlab.block.CrystalBlockEntity;
import org.remingtons.ligandlab.block.CrystallizerBlockEntity;

/** Screenshots: a row of grown crystals, one per complex, and the lab bench with crystallizers. */
public class LabClientGameTest implements FabricClientGameTest {
	static final String[][] ROW = {
			{"cu_ii", "water"}, {"cu_ii", "ammonia"}, {"ni_ii", "water"}, {"ni_ii", "en"}, {"co_ii", "chloride"},
			{"co_ii", "water"}, {"co_iii", "ammonia"}, {"fe_ii", "phen"}, {"fe_iii", "oxalate"}, {"cr_iii", "water"}};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("fill -1 -61 -1 10 -61 1 minecraft:dark_oak_planks");
			sp.getServer().runCommand("fill -1 -60 2 10 -57 2 minecraft:white_concrete");
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int i = 0; i < ROW.length; i++) {
					BlockPos pos = new BlockPos(i, -60, 0);
					level.setBlockAndUpdate(pos, LLContent.CRYSTAL_CLUSTER.defaultBlockState().setValue(CrystalBlock.STAGE, i % 2 == 0 ? 4 : 3));
					if (level.getBlockEntity(pos) instanceof CrystalBlockEntity be) {
						be.set(ROW[i][0], ROW[i][1]);
					}
				}
			});
			sp.getServer().runCommand("tp @a 4.5 -58.6 -3.2 0 22");
			sp.getConnection().waitForChunksRender();
			if (!context.computeOnClient(mc -> mc.gui.hud.isHidden())) {
				context.getInput().pressKey(o -> o.keyToggleGui);
			}
			context.waitTicks(20);
			context.takeScreenshot("crystal_row");

			sp.getServer().runCommand("fill 20 -61 0 26 -61 2 minecraft:stone_bricks");
			sp.getServer().runCommand("setblock 20 -60 1 ligand_lab:lab_bench");
			sp.getServer().runCommand("setblock 22 -61 1 minecraft:campfire");
			sp.getServer().runCommand("setblock 22 -60 1 ligand_lab:crystallizer");
			sp.getServer().runCommand("setblock 24 -60 1 ligand_lab:crystallizer");
			sp.getServer().runCommand("setblock 24 -60 2 minecraft:light_gray_wool");
			sp.getServer().runCommand("setblock 23 -60 2 minecraft:light_gray_wool");
			sp.getServer().runCommand("setblock 25 -60 2 minecraft:light_gray_wool");
			sp.getServer().runCommand("setblock 26 -60 1 ligand_lab:deepslate_cobalt_ore");
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				CrystallizerBlockEntity.ticksPerStage = 10;
				if (level.getBlockEntity(new BlockPos(22, -60, 1)) instanceof CrystallizerBlockEntity a) {
					a.testFill("cu_ii", "ammonia");
				}
				if (level.getBlockEntity(new BlockPos(24, -60, 1)) instanceof CrystallizerBlockEntity b) {
					b.testFill("co_ii", "water");
					b.testSetDissolved();
				}
			});
			sp.getServer().runCommand("tp @a 23 -58.6 -1.8 0 30");
			sp.getConnection().waitForChunksRender();
			context.waitTicks(60);
			context.takeScreenshot("lab_bench");
		}
	}
}
