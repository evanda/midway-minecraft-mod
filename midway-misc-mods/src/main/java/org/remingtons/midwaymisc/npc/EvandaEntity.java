package org.remingtons.midwaymisc.npc;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import org.remingtons.midwaymisc.mixin.AvatarAccessor;
import org.remingtons.midwaymisc.mixin.MannequinAccessor;
import org.remingtons.midwaymisc.mixin.MobAccessor;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;

/**
 * Evanda: a friendly character in jeans and a red shirt, carrying a purple book. Talk to him (right-click) for a
 * proverb, a line of poetry or a Shakespearean insult, and once a day a bite to eat. He can't be hurt, and he doesn't
 * take kindly to being hit. Plain games draw him as a mannequin wearing his skin from the server's resource pack.
 */
public class EvandaEntity extends PathfinderMob implements PolymerEntity {
	/** His skin, from the resource pack: assets/midway_misc/textures/entity/evanda.png. */
	static final ResolvableProfile PROFILE = ResolvableProfile.CODEC
			.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"texture\":\"midway_misc:entity/evanda\",\"model\":\"wide\"}"))
			.getOrThrow();
	private static final byte ALL_LAYERS = 0x7F;
	private static final String GIFT_TAG = "midway_evanda_gift:";
	private record Food(net.minecraft.world.item.Item item, int count) {
	}

	private static final List<Food> FOOD = List.of(new Food(Items.BREAD, 2), new Food(Items.APPLE, 2), new Food(Items.COOKIE, 4),
			new Food(Items.BAKED_POTATO, 2), new Food(Items.PUMPKIN_PIE, 1), new Food(Items.COOKED_CHICKEN, 1),
			new Food(Items.SWEET_BERRIES, 6), new Food(Items.CARROT, 3), new Food(Items.MELON_SLICE, 4), new Food(Items.MUSHROOM_STEW, 1));
	/** When each player may hear another line, so a held click doesn't flood the chat. */
	private final Map<UUID, Long> nextTalk = new HashMap<>();

	public EvandaEntity(EntityType<? extends EvandaEntity> type, Level level) {
		super(type, level);
		setCustomName(Component.literal("Evanda"));
		setCustomNameVisible(true);
		setPersistenceRequired();
		setItemSlot(EquipmentSlot.MAINHAND, purpleBook());
		setDropChance(EquipmentSlot.MAINHAND, 0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		// a /summon with data loads an empty hand over the book he was made with
		if (getMainHandItem().isEmpty()) {
			setItemSlot(EquipmentSlot.MAINHAND, purpleBook());
		}
	}

	/** A book wearing the purple book model from the resource pack. */
	static ItemStack purpleBook() {
		ItemStack book = new ItemStack(Items.BOOK);
		book.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("midway_misc", "purple_book"));
		return book;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8F, 1F)); // always looks at whoever is near
		goalSelector.addGoal(2, new RandomLookAroundGoal(this));
		// only Evanda at his home (see EvandaHome) strolls, a few blocks around it; ones placed by command stand still
		goalSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.6) {
			@Override
			public boolean canUse() {
				return hasHome() && super.canUse();
			}
		});
		goalSelector.addGoal(4, new net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal(this, 0.5, 0.004F) {
			@Override
			public boolean canUse() {
				return hasHome() && super.canUse();
			}
		});
	}

	// ---- what plain games see ----

	@Override
	public EntityType<?> getPolymerEntityType(PacketContext context) {
		return EntityTypes.MANNEQUIN;
	}

	@Override
	public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
		// a mob's own flags sit where a mannequin keeps its main hand
		data.removeIf(v -> v.id() == MobAccessor.midwayMisc$mobFlags().id());
		if (initial) {
			data.add(SynchedEntityData.DataValue.create(AvatarAccessor.midwayMisc$layers(), ALL_LAYERS));
			data.add(SynchedEntityData.DataValue.create(MannequinAccessor.midwayMisc$profile(), PROFILE));
			data.add(SynchedEntityData.DataValue.create(MannequinAccessor.midwayMisc$description(), Optional.empty()));
		}
	}

	// ---- behavior ----

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			// turn his whole body to where he's looking, since plain games draw the body from the entity's facing
			float head = getYHeadRot();
			float yaw = getYRot() + net.minecraft.util.Mth.wrapDegrees(head - getYRot()) * 0.3F;
			setYRot(yaw);
			setYBodyRot(yaw);
		}
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, damage); // /kill and the void still work
		}
		if (source.getEntity() instanceof ServerPlayer attacker) {
			Revenge.start(this, attacker);
		}
		return false;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer sp && level() instanceof ServerLevel server) {
			long now = server.getGameTime();
			if (nextTalk.getOrDefault(sp.getUUID(), 0L) > now) {
				return InteractionResult.SUCCESS;
			}
			nextTalk.put(sp.getUUID(), now + 20);
			EvandaLines.Line line = EvandaLines.pick(getRandom());
			say(sp, Component.literal(line.text()).append(Component.literal("  (" + line.source() + ")").withStyle(ChatFormatting.GRAY)));
			giveDailyFood(sp, server);
		}
		return InteractionResult.SUCCESS;
	}

	/** Once a day (by the calendar), a bite to eat. */
	void giveDailyFood(ServerPlayer player, ServerLevel level) {
		String today = GIFT_TAG + LocalDate.now().toEpochDay();
		if (player.entityTags().contains(today)) {
			return;
		}
		player.entityTags().stream().filter(t -> t.startsWith(GIFT_TAG)).toList().forEach(player::removeTag);
		player.addTag(today);
		Food pick = FOOD.get(getRandom().nextInt(FOOD.size()));
		ItemStack food = new ItemStack(pick.item(), pick.count());
		say(player, Component.literal("Here, have something to eat."));
		if (!player.getInventory().add(food)) {
			player.spawnAtLocation(level, food);
		}
		level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.2F);
	}

	static void say(ServerPlayer to, Component words) {
		to.sendSystemMessage(Component.empty().append(Component.literal("Evanda: ").withStyle(ChatFormatting.GOLD)).append(words));
	}
}
