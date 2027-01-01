package purely.improved.api;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import purely.improved.PurelyImproved;

/**
 * Every tag Purely Improved reads. Another mod (or a datapack) extends a feature by adding its
 * own file with the same name under data/purely-improved/tags/, with no code at all.
 */
public final class PurelyTags {
	public static final TagKey<Block> CACTUS_LIKE = TagKey.create(Registries.BLOCK, PurelyImproved.id("cactus_like"));
	public static final TagKey<Block> THORNY_BLOCKS = TagKey.create(Registries.BLOCK, PurelyImproved.id("thorny_blocks"));
	public static final TagKey<Block> WEATHER_AFFECTED = TagKey.create(Registries.BLOCK, PurelyImproved.id("weather_affected"));
	public static final TagKey<Block> ASH_FERTILIZABLE = TagKey.create(Registries.BLOCK, PurelyImproved.id("ash_fertilizable"));
	public static final TagKey<Block> SWING_THROUGH_BLOCKS = TagKey.create(Registries.BLOCK, PurelyImproved.id("swing_through_blocks"));
	public static final TagKey<Block> SLEEP_TICKABLE_BLOCKS = TagKey.create(Registries.BLOCK, PurelyImproved.id("sleep_tickable_blocks"));
	public static final TagKey<Block> LEAF_PILE_REPLACEABLE = TagKey.create(Registries.BLOCK, PurelyImproved.id("leaf_pile_replaceable"));
	public static final TagKey<Block> LEAVES_NEVER_FALL = TagKey.create(Registries.BLOCK, PurelyImproved.id("leaves_never_fall"));
	public static final TagKey<Block> NO_PAIRED_OPENING = TagKey.create(Registries.BLOCK, PurelyImproved.id("no_paired_opening"));

	public static final TagKey<Item> THORN_PIERCED_ARMOR = TagKey.create(Registries.ITEM, PurelyImproved.id("thorn_pierced_armor"));
	public static final TagKey<Item> THORN_PROOF_ARMOR = TagKey.create(Registries.ITEM, PurelyImproved.id("thorn_proof_armor"));
	public static final TagKey<Item> NEVER_BURNS = TagKey.create(Registries.ITEM, PurelyImproved.id("never_burns"));

	public static final TagKey<DamageType> THORNS = TagKey.create(Registries.DAMAGE_TYPE, PurelyImproved.id("thorns"));


	public static final TagKey<EntityType<?>> HORSES = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("horses"));
	public static final TagKey<EntityType<?>> MOUNT_MODES = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_modes"));
	public static final TagKey<EntityType<?>> MOUNT_LEAVES = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_leaves"));
	public static final TagKey<EntityType<?>> MOUNT_BOOST = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_boost"));
	public static final TagKey<EntityType<?>> MOUNT_GEAR = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_gear"));
	public static final TagKey<EntityType<?>> MOUNT_SWIM = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_swim"));
	public static final TagKey<EntityType<?>> MOUNT_SEE_THROUGH = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("mount_see_through"));
	public static final TagKey<EntityType<?>> BOAT_JUMP_DISABLED = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("boat_jump_disabled"));
	public static final TagKey<EntityType<?>> BOAT_BANNER_DISABLED = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("boat_banner_disabled"));
	public static final TagKey<EntityType<?>> CANNOT_BE_NAMED = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("cannot_be_named"));
	public static final TagKey<EntityType<?>> RANGED_ATTACKERS = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("ranged_attackers"));
	public static final TagKey<EntityType<?>> SLEEP_NEUTRAL = TagKey.create(Registries.ENTITY_TYPE, PurelyImproved.id("sleep_neutral"));

	private PurelyTags() {
	}

	public static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
		return BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType()).is(tag);
	}
}
