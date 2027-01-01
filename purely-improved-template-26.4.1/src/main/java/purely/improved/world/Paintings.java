package purely.improved.world;

import net.minecraft.tags.TagKey;
import purely.improved.PurelyImproved;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import purely.improved.config.ModConfig;

/** Right clicking a hung painting with a painting changes its picture, never its size. */
public final class Paintings {
	private Paintings() {
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			ItemStack held = player.getItemInHand(hand);

			if (!ModConfig.get().paintingSwap || player.isSpectator() || !player.mayBuild() || !held.is(Items.PAINTING)
					|| !BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().equals("painting")) {
				return InteractionResult.PASS;
			}

			if (!level.isClientSide()) {
				change(entity, held);
			}

			return InteractionResult.SUCCESS;
		});
	}

	private static void change(Entity painting, ItemStack held) {
		// Paintings in this tag are never changed, and never changed into.
		var locked = TagKey.create(Registries.PAINTING_VARIANT, PurelyImproved.id("locked"));
		var current = painting.get(DataComponents.PAINTING_VARIANT);

		if (current == null || current.is(locked)) return;

		var sameSize = painting.level().registryAccess().lookupOrThrow(Registries.PAINTING_VARIANT).listElements()
				.filter(variant -> variant.value().width() == current.value().width()
						&& variant.value().height() == current.value().height()
						&& !variant.is(locked))
				.toList();
		var wanted = held.get(DataComponents.PAINTING_VARIANT);
		var next = wanted;

		if (next == null) {
			// A plain painting goes on to the following picture of this size.
			int index = 0;

			for (int i = 0; i < sameSize.size(); i++) {
				if (sameSize.get(i).value() == current.value()) index = i + 1;
			}

			next = sameSize.isEmpty() ? null : sameSize.get(index % sameSize.size());
		} else if (next.value().width() != current.value().width() || next.value().height() != current.value().height()) {
			return;
		}

		if (next == null) return;

		ItemStack picture = new ItemStack(Items.PAINTING);
		picture.set(DataComponents.PAINTING_VARIANT, next);
		painting.applyComponentsFromItemStack(picture);
	}
}
