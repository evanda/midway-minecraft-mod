package org.remingtons.midwaymisc;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.bike.DirtBikeItem;

/** Entity types and items this mod adds. */
public final class ModContent {
	public static final ResourceKey<EntityType<?>> DIRT_BIKE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("dirt_bike"));
	public static final EntityType<DirtBikeEntity> DIRT_BIKE = Registry.register(BuiltInRegistries.ENTITY_TYPE, DIRT_BIKE_KEY,
			EntityType.Builder.<DirtBikeEntity>of(DirtBikeEntity::new, MobCategory.MISC)
					.sized(0.9F, 1.1F)
					.clientTrackingRange(10)
					.build(DIRT_BIKE_KEY));

	public static final ResourceKey<Item> DIRT_BIKE_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("dirt_bike"));
	public static final Item DIRT_BIKE_ITEM = Registry.register(BuiltInRegistries.ITEM, DIRT_BIKE_ITEM_KEY,
			new DirtBikeItem(new Item.Properties().setId(DIRT_BIKE_ITEM_KEY).stacksTo(1)));

	private ModContent() {
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, path);
	}

	static void init() {
		FabricDefaultAttributeRegistry.register(DIRT_BIKE, DirtBikeEntity.createAttributes());
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> output.accept(new ItemStack(DIRT_BIKE_ITEM)));
	}
}
