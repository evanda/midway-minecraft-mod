package org.remingtons.ligandlab.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import org.remingtons.ligandlab.LLContent;
import org.remingtons.ligandlab.block.CrystalBlockEntity;
import org.remingtons.ligandlab.block.CrystallizerBlockEntity;

public final class LigandLabClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// tint index 0 of the crystal and crystallizer models takes the complex's color
		BlockColorRegistry.register((state, level, pos, tints) -> {
			int c = 0xFFFFFF;
			if (level != null && pos != null && level.getBlockEntity(pos) instanceof CrystalBlockEntity be) {
				c = be.color();
			}
			tints.add(0xFF000000 | c);
		}, LLContent.CRYSTAL_CLUSTER);
		BlockColorRegistry.register((state, level, pos, tints) -> {
			int c = 0x6A8FD8;
			if (level != null && pos != null && level.getBlockEntity(pos) instanceof CrystallizerBlockEntity be) {
				c = be.color();
			}
			tints.add(0xFF000000 | c);
		}, LLContent.CRYSTALLIZER);
	}
}
