package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.help.EventTrigger;
import org.remingtons.midwaymisc.help.HelpEvents;
import org.remingtons.midwaymisc.poly.Poly;

public class HelpGameTests {
	@SuppressWarnings("removal")
	static ServerPlayer player(GameTestHelper h) {
		return h.makeMockServerPlayerInLevel();
	}

	static int guides(ServerPlayer p) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(ModContent.GUIDE)) {
				n += s.getCount();
			}
		}
		return n;
	}

	/** The helpers shared with the other mods (common/src) get this mod's namespace when the build copies them in. */
	@GameTest(maxTicks = 20)
	public void sharedHelpersUseOurNamespace(GameTestHelper h) {
		h.assertTrue(Identifier.fromNamespaceAndPath("midway_misc", "event").equals(BuiltInRegistries.TRIGGER_TYPES.getKey(EventTrigger.INSTANCE)),
				"the advancement trigger is midway_misc:event, not " + BuiltInRegistries.TRIGGER_TYPES.getKey(EventTrigger.INSTANCE));
		ItemStack bike = Poly.displayModel("dirt_bike", null, 0x7F123456);
		h.assertTrue(Identifier.fromNamespaceAndPath("midway_misc", "display/dirt_bike").equals(bike.get(DataComponents.ITEM_MODEL)),
				"the bike body wears midway_misc:display/dirt_bike, not " + bike.get(DataComponents.ITEM_MODEL));
		DyedItemColor dye = bike.get(DataComponents.DYED_COLOR);
		h.assertTrue(dye != null && dye.rgb() == 0x123456, "only the low 24 bits of the color count: " + dye);
		h.assertTrue(!bike.has(DataComponents.CUSTOM_MODEL_DATA), "no variant asked for, none set");
		ItemStack cart = Poly.displayModel("roadster", "closed", -1);
		CustomModelData variant = cart.get(DataComponents.CUSTOM_MODEL_DATA);
		h.assertTrue(variant != null && variant.strings().equals(List.of("closed")), "the roadster shows the closed variant: " + variant);
		h.assertTrue(!cart.has(DataComponents.DYED_COLOR), "a negative color means no dye");
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void guideIsGivenOnce(GameTestHelper h) {
		ServerPlayer p = player(h);
		p.getInventory().clearContent();
		p.removeTag(HelpEvents.GOT_GUIDE_TAG);
		HelpEvents.giveGuideOnce(p);
		HelpEvents.giveGuideOnce(p);
		h.assertTrue(guides(p) == 1, "one guide, not " + guides(p));
		p.discard();
		h.succeed();
	}

	@GameTest(maxTicks = 20)
	public void eventsAwardAdvancements(GameTestHelper h) {
		ServerPlayer p = player(h);
		AdvancementHolder gap = h.getLevel().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("midway_misc", "jump_gap"));
		h.assertTrue(gap != null, "the jump_gap advancement loaded");
		h.assertFalse(p.getAdvancements().getOrStartProgress(gap).isDone(), "not earned yet");
		EventTrigger.fire(p, "get_flashed");
		h.assertFalse(p.getAdvancements().getOrStartProgress(gap).isDone(), "a different event doesn't earn it");
		EventTrigger.fire(p, "jump_gap");
		h.assertTrue(p.getAdvancements().getOrStartProgress(gap).isDone(), "jumping a gap earns it");
		p.discard();
		h.succeed();
	}
}
