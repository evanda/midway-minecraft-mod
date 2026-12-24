package org.remingtons.midwaymisc.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import org.remingtons.midwaymisc.ModContent;

/** Every race block and the Course Wand can be crafted in survival, from the grid the guide shows. */
public class RaceRecipeGameTests {
	/** Fills a crafting grid from pattern rows, finds the recipe the game picks for it, and checks what it makes. */
	private static void crafts(GameTestHelper h, String name, Item result, int count, Map<Character, Item> key, String... rows) {
		int width = 0;
		for (String row : rows) {
			width = Math.max(width, row.length());
		}
		List<ItemStack> grid = new ArrayList<>();
		for (String row : rows) {
			for (int i = 0; i < width; i++) {
				Item item = i < row.length() ? key.get(row.charAt(i)) : null;
				grid.add(item == null ? ItemStack.EMPTY : new ItemStack(item));
			}
		}
		CraftingInput input = CraftingInput.of(width, rows.length, grid);
		var recipes = h.getLevel().getServer().getRecipeManager();
		var key2 = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("midway_misc", name));
		h.assertTrue(recipes.byKey(key2).isPresent(), "recipe midway_misc:" + name + " should be loaded");
		var found = recipes.getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
		h.assertTrue(found.isPresent(), "the grid for " + name + " should match a recipe");
		h.assertTrue(found.get().id().equals(key2), "the grid for " + name + " should match our recipe, not " + found.get().id());
		ItemStack out = found.get().value().assemble(input);
		h.assertTrue(out.is(result) && out.getCount() == count, name + " should make " + count + " " + result + ", not " + out);
	}

	@GameTest(maxTicks = 20, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void raceBlocksAndTheWandAreCraftable(GameTestHelper h) {
		Item white = Items.WOOL.pick(DyeColor.WHITE);
		crafts(h, "race_controller", ModContent.RACE_CONTROLLER.asItem(), 1,
				Map.of('I', Items.IRON_INGOT, 'R', Items.REDSTONE, 'C', Items.CLOCK), "IRI", "RCR", "III");
		crafts(h, "start_finish_gate", ModContent.START_FINISH_GATE.asItem(), 1,
				Map.of('W', white, 'B', Items.WOOL.pick(DyeColor.BLACK), 'I', Items.IRON_INGOT, 'F', Items.OAK_FENCE), "WBW", "IFI", "I I");
		crafts(h, "checkpoint_gate", ModContent.CHECKPOINT_GATE.asItem(), 1,
				Map.of('O', Items.WOOL.pick(DyeColor.ORANGE), 'W', white, 'I', Items.IRON_INGOT, 'F', Items.OAK_FENCE), "OWO", "IFI", "I I");
		crafts(h, "leaderboard", ModContent.LEADERBOARD.asItem(), 1,
				Map.of('I', Items.IRON_INGOT, 'S', Items.OAK_SIGN), "ISI", "ISI");
		crafts(h, "jump_ramp", ModContent.JUMP_RAMP.asItem(), 2,
				Map.of('I', Items.IRON_INGOT, 'S', Items.OAK_SLAB), "  I", " IS", "ISS");
		crafts(h, "course_wand", ModContent.COURSE_WAND, 1,
				Map.of('T', Items.REDSTONE_TORCH, 'I', Items.IRON_INGOT, 'S', Items.STICK), "T", "I", "S");
		h.succeed();
	}
}
