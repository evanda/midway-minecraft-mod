package org.remingtons.midwaycommon.poly;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reserves vanilla block states that plain games draw with our block models.
 *
 * <p>Shared source: the template lives in {@code common/src/main/java} and {@code gradle/mod.gradle} copies it into
 * each mod under that mod's own package. Edit the template, not the copy in {@code build/}.
 */
public final class Models {
	private Models() {
	}

	/** One reserved state for each horizontal facing, with the model turned the way our blockstate files turn it. */
	public static Map<Direction, BlockState> byFacing(Function<Direction, BlockModelType> type, Identifier model) {
		Map<Direction, BlockState> out = new EnumMap<>(Direction.class);
		for (Direction d : Direction.Plane.HORIZONTAL) {
			out.put(d, PolymerBlockResourceUtils.requestBlock(type.apply(d), PolymerBlockModel.of(model, 0, yRot(d))));
		}
		return out;
	}

	/** Our blockstate files face north at 0 degrees and turn clockwise. */
	public static int yRot(Direction d) {
		return switch (d) {
			case EAST -> 90;
			case SOUTH -> 180;
			case WEST -> 270;
			default -> 0;
		};
	}

	public static BlockState fullBlock(Identifier model) {
		return PolymerBlockResourceUtils.requestBlock(BlockModelType.FULL_BLOCK, PolymerBlockModel.of(model));
	}
}
