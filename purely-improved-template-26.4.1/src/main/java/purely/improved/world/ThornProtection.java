package purely.improved.world;

import purely.improved.api.ThornArmor;
import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import purely.improved.config.ModConfig;

/**
 * Armor against plants. Bush: leggings and boots. Cactus: the same, plus a chestplate from
 * two blocks and a helmet from three. Leather does not stop cactus spines.
 */
public final class ThornProtection {
	private ThornProtection() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!ModConfig.get().thornProtection || !(entity instanceof Player player)) {
				return true;
			}

			if (!source.is(PurelyTags.THORNS)) {
				return true;
			}

			AABB box = player.getBoundingBox().inflate(0.1);
			int height = cactusHeight(player.level(), box);

			if (height > 0) {
				boolean safe = wears(player, EquipmentSlot.LEGS, true) && wears(player, EquipmentSlot.FEET, true)
						&& (height < 2 || wears(player, EquipmentSlot.CHEST, true))
						&& (height < 3 || wears(player, EquipmentSlot.HEAD, true));

				if (!safe) return true;

				wear(player, EquipmentSlot.LEGS, EquipmentSlot.FEET);
				if (height >= 2) wear(player, EquipmentSlot.CHEST);
				if (height >= 3) wear(player, EquipmentSlot.HEAD);
				return false;
			}

			if (source.is(DamageTypes.SWEET_BERRY_BUSH) || touchesThorns(player.level(), box)) {
				if (!(wears(player, EquipmentSlot.LEGS, false) && wears(player, EquipmentSlot.FEET, false))) return true;

				wear(player, EquipmentSlot.LEGS, EquipmentSlot.FEET);
				return false;
			}

			return true;
		});
	}

	private static boolean touchesThorns(Level level, AABB box) {
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (level.getBlockState(pos).is(PurelyTags.THORNY_BLOCKS)) return true;
		}

		return false;
	}

	/** One point of durability every three seconds in the thorns. */
	private static void wear(Player player, EquipmentSlot... slots) {
		if (player.level().getGameTime() % 60 != 0) return;

		for (EquipmentSlot slot : slots) {
			player.getItemBySlot(slot).hurtAndBreak(1, player, slot);
		}
	}

	/** Used to stop the game's own, much faster wear. */
	public static boolean shields(Player player) {
		return ModConfig.get().thornProtection
				&& wears(player, EquipmentSlot.LEGS, false) && wears(player, EquipmentSlot.FEET, false);
	}

	private static boolean wears(Player player, EquipmentSlot slot, boolean cactus) {
		ItemStack stack = player.getItemBySlot(slot);

		if (stack.isEmpty()) return false;

		ThornArmor.Result rule = ThornArmor.ask(player, slot, stack, cactus);

		if (rule != ThornArmor.Result.PASS) return rule == ThornArmor.Result.PROTECTS;

		if (cactus && stack.is(PurelyTags.THORN_PIERCED_ARMOR)) return false;

		boolean armor = switch (slot) {
			case HEAD -> stack.is(ItemTags.HEAD_ARMOR);
			case CHEST -> stack.is(ItemTags.CHEST_ARMOR);
			case LEGS -> stack.is(ItemTags.LEG_ARMOR);
			default -> stack.is(ItemTags.FOOT_ARMOR);
		};

		// Armor of other mods may be missing from the tags: anything with durability in the slot counts,
		// except wings.
		return armor || stack.is(PurelyTags.THORN_PROOF_ARMOR)
				|| stack.isDamageableItem() && !stack.has(DataComponents.GLIDER);
	}

	/** Height of the tallest cactus that touches the box, 0 if there is none. */
	private static int cactusHeight(Level level, AABB box) {
		int tallest = 0;

		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (!level.getBlockState(pos).is(PurelyTags.CACTUS_LIKE)) continue;

			int height = 1;
			for (BlockPos p = pos.below(); level.getBlockState(p).is(PurelyTags.CACTUS_LIKE); p = p.below()) height++;
			for (BlockPos p = pos.above(); level.getBlockState(p).is(PurelyTags.CACTUS_LIKE); p = p.above()) height++;
			tallest = Math.max(tallest, height);
		}

		return tallest;
	}
}
