package org.remingtons.midwaymisc.bike;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.remingtons.midwaymisc.ModContent;

/** Places a dirt bike on the clicked block, facing the way the player faces, in the item's color. */
public final class DirtBikeItem extends Item {
	public DirtBikeItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		Vec3 at = context.getClickLocation();
		if (context.getClickedFace().getStepY() == 0) {
			// clicked the side of a block: stand next to it rather than inside it
			at = at.add(context.getClickedFace().getStepX() * 0.5, 0, context.getClickedFace().getStepZ() * 0.5);
		}
		DirtBikeEntity bike = ModContent.DIRT_BIKE.create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
		if (bike == null) {
			return InteractionResult.FAIL;
		}
		float yaw = player != null ? player.getYRot() : 0F;
		bike.snapTo(at.x, at.y, at.z, yaw, 0F);
		bike.setYBodyRot(yaw);
		bike.setYHeadRot(yaw);
		DyedItemColor color = stack.get(DataComponents.DYED_COLOR);
		bike.setColor(color != null ? color.rgb() : DirtBikeEntity.DEFAULT_COLOR);
		if (!level.noCollision(bike, bike.getBoundingBox())) {
			return InteractionResult.FAIL;
		}
		if (level instanceof ServerLevel server) {
			server.addFreshEntity(bike);
			level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
			stack.consume(1, player);
		}
		return InteractionResult.SUCCESS;
	}
}
