package purely.improved.client.mount;

import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Extra things a horse's render state has to remember. */
public interface HorseLook {
	boolean purelyImproved$isFaded();

	void purelyImproved$setFaded(boolean faded);

	ItemStackRenderState purelyImproved$gear();
}
