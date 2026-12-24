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
import eu.pb4.polymer.core.api.block.PolymerBlockUtils;
import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import eu.pb4.polymer.core.api.item.PolymerBlockItem;
import net.minecraft.world.item.Items;
import org.remingtons.midwaymisc.poly.Poly;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import java.util.Set;
import java.util.function.Function;
import org.remingtons.midwaymisc.block.GateBlock;
import org.remingtons.midwaymisc.block.JumpRampBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlock;
import org.remingtons.midwaymisc.block.LeaderboardBlockEntity;
import org.remingtons.midwaymisc.block.RaceControllerBlock;
import org.remingtons.midwaymisc.item.CourseWandItem;
import org.remingtons.midwaymisc.bike.DirtBikeEntity;
import org.remingtons.midwaymisc.bike.DirtBikeItem;

/** Entity types and items this mod adds. */
public final class ModContent {
	public static final ResourceKey<EntityType<?>> DIRT_BIKE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("dirt_bike"));
	public static final EntityType<DirtBikeEntity> DIRT_BIKE = Registry.register(BuiltInRegistries.ENTITY_TYPE, DIRT_BIKE_KEY,
			EntityType.Builder.<DirtBikeEntity>of(DirtBikeEntity::new, MobCategory.MISC)
					.sized(0.69F, 0.79F) // a hair under the scaled horse plain games ride, so the server never finds a collision the rider's game didn't
					.clientTrackingRange(10)
					.build(DIRT_BIKE_KEY));

	public static final ResourceKey<EntityType<?>> EVANDA_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("evanda"));
	public static final EntityType<org.remingtons.midwaymisc.npc.EvandaEntity> EVANDA = Registry.register(BuiltInRegistries.ENTITY_TYPE, EVANDA_KEY,
			EntityType.Builder.<org.remingtons.midwaymisc.npc.EvandaEntity>of(org.remingtons.midwaymisc.npc.EvandaEntity::new, MobCategory.MISC)
					.sized(0.6F, 1.8F)
					.eyeHeight(1.62F)
					.clientTrackingRange(10)
					.build(EVANDA_KEY));

	public static final ResourceKey<Item> DIRT_BIKE_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("dirt_bike"));
	public static final Item DIRT_BIKE_ITEM = Registry.register(BuiltInRegistries.ITEM, DIRT_BIKE_ITEM_KEY,
			new DirtBikeItem(new Item.Properties().setId(DIRT_BIKE_ITEM_KEY).stacksTo(1)));

	// ---- racing ----
	public static final Block START_FINISH_GATE = block("start_finish_gate",
			p -> new GateBlock(true, p), BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0F).noCollision().noOcclusion());
	public static final Block CHECKPOINT_GATE = block("checkpoint_gate",
			p -> new GateBlock(false, p), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1.0F).noCollision().noOcclusion());
	public static final Block RACE_CONTROLLER = block("race_controller",
			RaceControllerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F)
					.pushReaction(PushReaction.IMMOVEABLE)); // a piston would carry it away from its course
	public static final Block LEADERBOARD = block("leaderboard",
			LeaderboardBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).noOcclusion());
	public static final Block JUMP_RAMP = block("jump_ramp",
			JumpRampBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).noOcclusion());
	public static final BlockEntityType<LeaderboardBlockEntity> LEADERBOARD_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			id("leaderboard"), new BlockEntityType<>(LeaderboardBlockEntity::new, Set.of(LEADERBOARD)));
	public static final ResourceKey<Item> GUIDE_KEY = ResourceKey.create(Registries.ITEM, id("guide"));
	public static final Item GUIDE = Registry.register(BuiltInRegistries.ITEM, GUIDE_KEY,
			new org.remingtons.midwaymisc.help.GuideItem(new Item.Properties().setId(GUIDE_KEY).stacksTo(1)));
	public static final ResourceKey<Item> COURSE_WAND_KEY = ResourceKey.create(Registries.ITEM, id("course_wand"));
	public static final Item COURSE_WAND = Registry.register(BuiltInRegistries.ITEM, COURSE_WAND_KEY,
			new CourseWandItem(new Item.Properties().setId(COURSE_WAND_KEY).stacksTo(1)));

	private ModContent() {
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id(name));
		// plain games see paper with our block's model, so their game doesn't try to place a block of its own
		Registry.register(BuiltInRegistries.ITEM, itemKey, new PolymerBlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix(), Items.PAPER, true));
		return block;
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MidwayMisc.MOD_ID, path);
	}

	static void init() {
		FabricDefaultAttributeRegistry.register(DIRT_BIKE, DirtBikeEntity.createAttributes());
		// tell Polymer these exist only on the server; plain games get stand-ins
		PolymerEntityUtils.registerType(DIRT_BIKE);
		FabricDefaultAttributeRegistry.register(EVANDA, org.remingtons.midwaymisc.npc.EvandaEntity.createAttributes());
		PolymerEntityUtils.registerType(EVANDA);
		PolymerBlockUtils.registerBlockEntity(LEADERBOARD_BE);
		Poly.item(DIRT_BIKE_ITEM);
		Poly.item(COURSE_WAND, Items.STICK);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(output -> {
					output.accept(new ItemStack(DIRT_BIKE_ITEM));
					output.accept(new ItemStack(COURSE_WAND));
					output.accept(new ItemStack(GUIDE));
				});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			for (Block b : new Block[] {RACE_CONTROLLER, START_FINISH_GATE, CHECKPOINT_GATE, LEADERBOARD, JUMP_RAMP}) {
				output.accept(new ItemStack(b));
			}
		});
	}
}
