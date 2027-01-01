package purely.improved.api;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import purely.improved.leaves.LeafPileBlock;
import purely.improved.leaves.LeafPiles;

/** Leaf piles for the trees of other mods. Call while your mod is starting. */
public final class LeafPileApi {
	private LeafPileApi() {
	}

	/**
	 * Registers a pile block and its item under your id and ties it to your leaves. Your mod brings
	 * the blockstate, models, names and (for grey textures) the block colour.
	 */
	public static LeafPileBlock create(Identifier id, Block leaves) {
		return LeafPiles.create(id, leaves);
	}

	/** Makes the given leaves fall as an already registered pile. */
	public static void link(Block leaves, LeafPileBlock pile) {
		LeafPiles.link(leaves, pile);
	}
}
