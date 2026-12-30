package purely.improved.client.fire;

import purely.improved.fire.FireTypes;

/** Lets the render state of an entity remember which fire it burns with. */
public interface FireTyped {
	FireTypes.FireType purelyImproved$getFireType();

	void purelyImproved$setFireType(FireTypes.FireType type);
}
