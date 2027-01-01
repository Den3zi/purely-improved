package purely.improved.client.mount;

import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Extra things a horse's render state has to remember. */
public interface HorseLook {
	boolean purelyImproved$isFaded();

	void purelyImproved$setFaded(boolean faded);

	ItemStackRenderState purelyImproved$gear();

	/** Colour of a banner, or 0 for a chest. Used while the horse is see-through. */
	int purelyImproved$gearColour();

	void purelyImproved$setGearColour(int colour);
}
