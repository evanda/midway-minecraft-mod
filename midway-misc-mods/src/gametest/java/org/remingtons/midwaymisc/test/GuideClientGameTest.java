package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.remingtons.midwaymisc.client.guide.GuideScreen;

/** Screenshots of the guide: its contents page and the gap page with its diagram. */
public class GuideClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			context.runOnClient(mc -> mc.gui.setScreen(new GuideScreen()));
			context.waitTicks(5);
			int chapters = context.computeOnClient(mc -> ((GuideScreen) mc.gui.screen()).chapters().size());
			if (chapters < 3) {
				throw new AssertionError("expected the three Midway Misc chapters, found " + chapters);
			}
			context.takeScreenshot("guide_contents");
			context.runOnClient(mc -> ((GuideScreen) mc.gui.screen()).open(0, 1));
			context.waitTicks(3);
			context.takeScreenshot("guide_gap_page");
			context.runOnClient(mc -> mc.gui.setScreen(null));
		}
	}
}
