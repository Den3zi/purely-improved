package purely.improved.client.combat;

import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import purely.improved.config.ModConfig;

import java.util.Set;

/** When a plant is targeted but a mob is in or behind it, the attack goes to the mob. */
public final class AttackThroughPlants {
	// All saplings count as well.
	private static final Set<String> PLANTS = Set.of(
			"short_grass", "tall_grass", "short_dry_grass", "tall_dry_grass", "seagrass", "tall_seagrass",
			"fern", "large_fern", "bush", "dead_bush", "firefly_bush", "red_shrub",
			"dandelion", "golden_dandelion", "poppy", "blue_orchid", "allium", "azure_bluet",
			"red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower",
			"lily_of_the_valley", "wither_rose", "torchflower", "open_eyeblossom", "closed_eyeblossom", "cactus_flower",
			"sunflower", "lilac", "rose_bush", "peony", "pitcher_plant", "wildflowers",
			"pink_petals", "leaf_litter", "spore_blossom", "mangrove_propagule", "brown_mushroom", "red_mushroom",
			"sugar_cane", "wheat", "carrots", "potatoes", "beetroots", "torchflower_crop",
			"pitcher_crop", "melon_stem", "pumpkin_stem", "attached_melon_stem", "attached_pumpkin_stem", "sweet_berry_bush",
			"nether_wart", "bamboo_sapling", "crimson_roots", "warped_roots", "nether_sprouts", "crimson_fungus",
			"warped_fungus", "vine", "weeping_vines", "weeping_vines_plant", "twisting_vines", "twisting_vines_plant",
			"cave_vines", "cave_vines_plant", "glow_lichen", "pale_hanging_moss", "hanging_roots", "kelp",
			"kelp_plant");

	private AttackThroughPlants() {
	}

	public static void register() {
		ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
			EntityHitResult target = find(client, player);

			if (target == null) {
				return false;
			}

			// Holding the button must not break the plant in front of the mob.
			if (clickCount == 0) {
				return true;
			}

			client.hitResult = target;
			return false;
		});
	}

	private static EntityHitResult find(Minecraft client, LocalPlayer player) {
		if (!ModConfig.get().attackThroughPlants || client.level == null || player.isSpectator()
				|| !(client.hitResult instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK
				|| !isPlant(client.level.getBlockState(block.getBlockPos()))) {
			return null;
		}

		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.entityInteractionRange()));
		Entity best = null;
		Vec3 bestPoint = null;

		for (Entity entity : client.level.getEntities(player, new AABB(eye, end).inflate(1.0))) {
			if (!(entity instanceof Mob || entity instanceof Player) || !entity.isAlive() || !entity.isPickable()) {
				continue;
			}

			AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
			Vec3 point = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);

			if (point != null && (bestPoint == null || eye.distanceToSqr(point) < eye.distanceToSqr(bestPoint))) {
				best = entity;
				bestPoint = point;
			}
		}

		// Plants have no collision, so only real walls stop this ray.
		if (best == null || client.level.clip(new ClipContext(eye, bestPoint, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
			return null;
		}

		return new EntityHitResult(best, bestPoint);
	}

	private static boolean isPlant(BlockState state) {
		String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		return PLANTS.contains(name) || name.endsWith("_sapling");
	}
}
