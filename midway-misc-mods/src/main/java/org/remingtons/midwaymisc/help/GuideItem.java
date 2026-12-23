package org.remingtons.midwaymisc.help;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The Midway Misc Guide: opens the guide screen on the client. */
public class GuideItem extends Item {
	/** Set by the client entrypoint; does nothing on a dedicated server. */
	public static Runnable openScreen = () -> {
	};

	public GuideItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			openScreen.run();
		}
		return InteractionResult.SUCCESS;
	}
}
