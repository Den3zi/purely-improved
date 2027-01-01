package purely.improved.world;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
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

			if (source.is(DamageTypes.SWEET_BERRY_BUSH)) {
				if (!(wears(player, EquipmentSlot.LEGS, false) && wears(player, EquipmentSlot.FEET, false))) return true;

				wear(player, EquipmentSlot.LEGS, EquipmentSlot.FEET);
				return false;
			}

			if (source.is(DamageTypes.CACTUS)) {
				int height = cactusHeight(player.level(), player.getBoundingBox().inflate(0.1));
				boolean safe = height > 0
						&& wears(player, EquipmentSlot.LEGS, true) && wears(player, EquipmentSlot.FEET, true)
						&& (height < 2 || wears(player, EquipmentSlot.CHEST, true))
						&& (height < 3 || wears(player, EquipmentSlot.HEAD, true));
				if (!safe) return true;

				wear(player, EquipmentSlot.LEGS, EquipmentSlot.FEET);
				if (height >= 2) wear(player, EquipmentSlot.CHEST);
				if (height >= 3) wear(player, EquipmentSlot.HEAD);
				return false;
			}

			return true;
		});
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
		// The tags leave out elytra, pumpkins and heads.
		boolean armor = switch (slot) {
			case HEAD -> stack.is(ItemTags.HEAD_ARMOR);
			case CHEST -> stack.is(ItemTags.CHEST_ARMOR);
			case LEGS -> stack.is(ItemTags.LEG_ARMOR);
			default -> stack.is(ItemTags.FOOT_ARMOR);
		};
		// Armor of other mods may be missing from the tags: anything with durability in the slot counts,
		// except wings.
		armor |= stack.isDamageableItem() && !stack.has(DataComponents.GLIDER);
		boolean leather = stack.is(Items.LEATHER_HELMET) || stack.is(Items.LEATHER_CHESTPLATE)
				|| stack.is(Items.LEATHER_LEGGINGS) || stack.is(Items.LEATHER_BOOTS);
		return armor && !(cactus && leather);
	}

	/** Height of the tallest cactus that touches the box, 0 if there is none. */
	private static int cactusHeight(Level level, AABB box) {
		int tallest = 0;

		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (!level.getBlockState(pos).is(Blocks.CACTUS)) continue;

			int height = 1;
			for (BlockPos p = pos.below(); level.getBlockState(p).is(Blocks.CACTUS); p = p.below()) height++;
			for (BlockPos p = pos.above(); level.getBlockState(p).is(Blocks.CACTUS); p = p.above()) height++;
			tallest = Math.max(tallest, height);
		}

		return tallest;
	}
}
