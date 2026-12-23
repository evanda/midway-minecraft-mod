package org.remingtons.midwaymisc.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import org.remingtons.midwaymisc.ModContent;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.help.KitCommand;

public class KitGameTests {
	@GameTest(maxTicks = 400, structure = "midway_misc_test:track_area", padding = 8, skyAccess = true)
	public void testLoopKeepsACartGoing(GameTestHelper h) {
		BlockPos o = h.absolutePos(new BlockPos(1, 1, 1));
		KitCommand.build(h.getLevel(), o);
		h.assertTrue(h.getLevel().getBlockState(o).getValue(((BaseRailBlock) Blocks.RAIL).getShapeProperty()) == RailShape.SOUTH_EAST,
				"the loop's first corner should turn south and east");
		AABB box = new AABB(o).inflate(30);
		var carts = h.getLevel().getEntitiesOfClass(Minecart.class, box);
		h.assertTrue(carts.size() == 1, "the loop should come with one cart, got " + carts.size());
		h.assertTrue(h.getLevel().getEntitiesOfClass(DirtBikeEntity.class, box).size() == 1, "the loop should come with one bike");
		h.assertTrue(h.getLevel().getBlockState(o.offset(10, 0, 12)).is(ModContent.JUMP_RAMP), "a jump ramp should sit beside the loop");
		Minecart cart = carts.get(0);
		cart.setDeltaMovement(0.4, 0, 0);
		double[] travelled = {0};
		var last = new net.minecraft.world.phys.Vec3[] {cart.position()};
		h.onEachTick(() -> {
			travelled[0] += cart.position().distanceTo(last[0]);
			last[0] = cart.position();
		});
		h.succeedWhen(() -> {
			h.assertTrue(cart.isAlive() && cart.isOnRails(), "the cart should stay on the loop");
			h.assertTrue(travelled[0] > 70, "the cart should get round the 60-block loop, travelled " + travelled[0]);
		});
	}

	@GameTest(maxTicks = 20)
	public void kitHasItemsFromEveryInstalledMod(GameTestHelper h) {
		var stacks = KitCommand.kitStacks();
		h.assertTrue(stacks.stream().anyMatch(s -> s.is(ModContent.DIRT_BIKE_ITEM)), "the kit should include a dirt bike");
		h.assertTrue(stacks.stream().anyMatch(s -> s.is(ModContent.GUIDE)), "the kit should include the guide");
		h.assertTrue(stacks.size() >= 12, "the kit should have at least the racing items, got " + stacks.size());
		h.succeed();
	}
}
