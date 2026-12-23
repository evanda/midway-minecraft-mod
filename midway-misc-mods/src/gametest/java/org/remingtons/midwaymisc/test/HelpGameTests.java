package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.help.EventTrigger;
import org.remingtons.midwaymisc.help.HelpEvents;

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
