package purely.improved.leaves;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.SlabType;
import purely.improved.PurelyImproved;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LeafPiles {
	private static final List<String> WOODS = List.of(
			"oak",
			"spruce",
			"birch",
			"jungle",
			"acacia",
			"dark_oak",
			"mangrove",
			"cherry",
			"pale_oak",
			"azalea",
			"flowering_azalea",
			"red_poplar",
			"orange_poplar",
			"yellow_poplar");
	public static final List<LeafPileBlock> ALL = new ArrayList<>();
	private static final Map<Block, LeafPileBlock> BY_LEAVES = new HashMap<>();

	private LeafPiles() {
	}

	public static LeafPileBlock of(Block leaves) {
		return BY_LEAVES.get(leaves);
	}

	public static LeafPileBlock create(Identifier id, Block leaves) {
		// Sound, hardness, map colour and burning are the same as for the leaves.
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(leaves)
				.setId(ResourceKey.create(Registries.BLOCK, id))
				.randomTicks()
				.noOcclusion()
				.noLootTable();

		LeafPileBlock block = Registry.register(BuiltInRegistries.BLOCK, id, new LeafPileBlock(properties, leaves));
		Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block,
				new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
		link(leaves, block);
		return block;
	}

	public static void link(Block leaves, LeafPileBlock pile) {
		if (!ALL.contains(pile)) ALL.add(pile);
		BY_LEAVES.put(leaves, pile);
	}

	public static void register() {
		TreeFelling.register();
		for (String wood : WOODS) {
			Block leaves = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(wood + "_leaves"));
			// The azalea leaves have no "_leaves" after the wood name in the usual order.
			if (wood.equals("flowering_azalea")) {
				leaves = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("flowering_azalea_leaves"));
			}

			create(PurelyImproved.id("leaf_pile_" + wood), leaves);
		}

		// A full block gives the real leaf block back, a single slab gives the slab. Any tool will do.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(level instanceof ServerLevel server) || !(state.getBlock() instanceof LeafPileBlock pile) || player.isCreative()) {
				return true;
			}

			boolean full = state.getValue(LeafPileBlock.TYPE) == SlabType.DOUBLE;
			server.removeBlock(pos, false);
			Block.popResource(server, pos, new ItemStack(full ? pile.leaves : pile));

			return false;
		});
	}
}
