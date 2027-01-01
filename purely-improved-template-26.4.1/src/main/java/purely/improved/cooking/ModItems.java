package purely.improved.cooking;

import purely.improved.api.PurelyTags;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import purely.improved.PurelyImproved;

public final class ModItems {
	public static Item ASH;
	public static Block ASH_LAYER;

	private ModItems() {
	}

	public static void register() {
		Identifier id = PurelyImproved.id("ash");
		ASH_LAYER = Registry.register(BuiltInRegistries.BLOCK, id, new AshLayerBlock(
				// Copied from sand for its soft sound; the rest makes it behave like a thin layer.
				BlockBehaviour.Properties.ofFullCopy(Blocks.SAND)
						.setId(ResourceKey.create(Registries.BLOCK, id))
						.strength(0.1F)
						.replaceable()
						.forceSolidOff()
						.noLootTable()));
		ASH = Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(ASH_LAYER,
				new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (!level.isClientSide() && state.is(ASH_LAYER) && !player.isCreative()) {
				Block.popResource(level, pos, new ItemStack(ASH, state.getValue(BlockStateProperties.LAYERS)));
			}
		});

		// On a plant ash works like bone meal, but only four times in ten.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack held = player.getItemInHand(hand);
			BlockPos pos = hit.getBlockPos();

			if (player.isSpectator() || !held.is(ASH) || !level.getBlockState(pos).is(PurelyTags.ASH_FERTILIZABLE)) {
				return InteractionResult.PASS;
			}

			if (!level.isClientSide()) {
				if (level.getRandom().nextFloat() < 0.4F) {
					BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos);
					level.levelEvent(1505, pos, 15);
				}

				if (!player.isCreative()) held.shrink(1);
			}

			return InteractionResult.SUCCESS;
		});
	}
}
