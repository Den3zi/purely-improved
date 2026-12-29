package purely.improved.grave;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import purely.improved.PurelyImproved;

public final class GraveContent {
	public static Block BLOCK;
	public static BlockEntityType<GraveBlockEntity> BLOCK_ENTITY;

	private GraveContent() {
	}

	public static void register() {
		Identifier id = PurelyImproved.id("grave");
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
				.setId(ResourceKey.create(Registries.BLOCK, id))
				.strength(-1.0F, 3600000.0F)
				.noLootTable()
				.noOcclusion();

		BLOCK = Registry.register(BuiltInRegistries.BLOCK, id, new GraveBlock(properties));
		BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id,
				FabricBlockEntityTypeBuilder.create(GraveBlockEntity::new, BLOCK).build());

		// Nobody else can break a grave, not even in creative mode.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
				!(blockEntity instanceof GraveBlockEntity grave)
						|| player instanceof ServerPlayer serverPlayer && grave.isOwner(serverPlayer));
	}
}
