package org.remingtons.heattreat.test;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import org.remingtons.heattreat.HTContent;
import org.remingtons.heattreat.block.AlloyCrucibleBlockEntity;
import org.remingtons.heattreat.block.ForgeBlockEntity;

/** Screenshots: the forge with a glowing pickaxe, the crucible, the quench tanks, the tool sets and steel armor. */
public class HeatTreatClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamerule advance_time false");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("weather clear");
			sp.getServer().runCommand("fill -1 -61 -1 9 -61 3 minecraft:stone_bricks");
			sp.getServer().runCommand("setblock 0 -61 1 minecraft:campfire");
			sp.getServer().runCommand("setblock 0 -60 1 heat_treat:alloy_crucible");
			sp.getServer().runCommand("setblock 2 -60 1 heat_treat:forge[facing=north,lit=true]");
			sp.getServer().runCommand("setblock 4 -60 1 heat_treat:oil_cauldron[level=3]");
			sp.getServer().runCommand("setblock 6 -60 1 minecraft:water_cauldron[level=3]");
			sp.getServer().runCommand("summon minecraft:armor_stand 8.5 -60 1.5 {Rotation:[180f,0f],equipment:{head:{id:\"heat_treat:steel_helmet\"},"
					+ "chest:{id:\"heat_treat:steel_chestplate\"},legs:{id:\"heat_treat:steel_leggings\"},feet:{id:\"heat_treat:steel_boots\"},"
					+ "mainhand:{id:\"heat_treat:stainless_steel_sword\"}}}");
			sp.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				if (level.getBlockEntity(new BlockPos(2, -60, 1)) instanceof ForgeBlockEntity forge) {
					ItemStack pick = new ItemStack(HTContent.TOOLS.get("steel_pickaxe"));
					forge.testFuel(100000);
					forge.testInsert(pick, 840F);
				}
				if (level.getBlockEntity(new BlockPos(0, -60, 1)) instanceof AlloyCrucibleBlockEntity crucible) {
					crucible.testAdd("copper", 6);
					crucible.testAdd("tin", 2);
					crucible.testMelt();
				}
			});
			sp.getServer().runCommand("tp @a 4.0 -58.3 -2.6 0 20");
			sp.getConnection().waitForChunksRender();
			if (!context.computeOnClient(mc -> mc.gui.hud.isHidden())) {
				context.getInput().pressKey(o -> o.keyToggleGui);
			}
			context.waitTicks(40);
			context.takeScreenshot("workshop");

			// a wall of item frames with each tool set and the steel pickaxe at four temperatures
			sp.getServer().runCommand("fill 20 -60 5 30 -56 5 minecraft:spruce_planks");
			List<String> metals = List.of("bronze", "steel", "stainless_steel", "cobalt_chrome");
			List<String> kinds = List.of("pickaxe", "axe", "shovel", "hoe", "sword");
			for (int m = 0; m < metals.size(); m++) {
				for (int k = 0; k < kinds.size(); k++) {
					sp.getServer().runCommand("summon minecraft:item_frame " + (21 + k) + " " + (-57 - m) + " 4 {Facing:2,Fixed:1b,Item:{id:\"heat_treat:"
							+ metals.get(m) + "_" + kinds.get(k) + "\"}}");
				}
			}
			float[] temps = {550, 700, 850, 950};
			for (int i = 0; i < temps.length; i++) {
				sp.getServer().runCommand("summon minecraft:item_frame " + (27 + i % 2) + " " + (-57 - i / 2) + " 4 {Facing:2,Fixed:1b,Item:{id:"
						+ "\"heat_treat:steel_pickaxe\",components:{\"minecraft:custom_model_data\":{floats:[" + temps[i] + "f]}}}}");
			}
			sp.getServer().runCommand("tp @a 24.5 -58.2 -0.8 0 6");
			sp.getConnection().waitForChunksRender();
			context.waitTicks(20);
			context.takeScreenshot("tools");
		}
	}
}
