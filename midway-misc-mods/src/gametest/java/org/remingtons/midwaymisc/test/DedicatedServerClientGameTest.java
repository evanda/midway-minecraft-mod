package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import org.remingtons.midwaymisc.net.ServerPresence;

/** Join a real dedicated server running the mod: the client sees it as modded and both sides use the fast physics. */
public class DedicatedServerClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
				TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			boolean modded = context.computeOnClient(mc -> ServerPresence.moddedServer());
			if (!modded) {
				throw new AssertionError("client should see the dedicated server as running Midway Misc Mods");
			}
			server.runCommand("fill -2 99 -2 70 99 2 minecraft:stone");
			server.runCommand("fill 0 100 0 68 100 0 minecraft:rail[shape=east_west]");
			for (int x = 4; x <= 64; x += 4) {
				server.runCommand("setblock " + x + " 99 0 minecraft:redstone_block");
				server.runCommand("setblock " + x + " 100 0 minecraft:powered_rail[shape=east_west,powered=true]");
			}
			server.runCommand("summon minecraft:minecart 1.5 100 0.5 {Tags:[\"dedi\"]}");
			server.runCommand("summon minecraft:villager 1.5 101 0.5 {NoAI:1b,Tags:[\"dediRider\"]}");
			server.runCommand("ride @e[tag=dediRider,limit=1] mount @e[tag=dedi,limit=1]");
			server.runCommand("tp @a 30 103 6 135 20");
			context.waitTicks(5);
			server.runCommand("data merge entity @e[tag=dedi,limit=1] {Motion:[0.5d,0.0d,0.0d]}");

			double[] peak = {0};
			for (int i = 0; i < 60; i++) {
				context.waitTick();
				double bps = server.computeOnServer(s -> {
					for (Entity e : s.overworld().getAllEntities()) {
						if (e instanceof Minecart && e.entityTags().contains("dedi")) {
							return e.getDeltaMovement().horizontalDistance() * 20.0;
						}
					}
					return 0.0;
				});
				peak[0] = Math.max(peak[0], bps);
			}
			if (peak[0] < 12.0) {
				throw new AssertionError("cart on the dedicated server peaked at " + peak[0] + " blocks/s, want well over vanilla's 8");
			}
			boolean clientNewPhysics = context.computeOnClient(mc -> {
				for (Entity e : mc.level.entitiesForRendering()) {
					if (e instanceof Minecart m) {
						return m.getBehavior() instanceof NewMinecartBehavior;
					}
				}
				return false;
			});
			if (!clientNewPhysics) {
				throw new AssertionError("client cart should use the newer physics when the server runs the mod");
			}
		}
	}
}
