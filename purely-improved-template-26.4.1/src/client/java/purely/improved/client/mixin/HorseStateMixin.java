package purely.improved.client.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import purely.improved.client.mount.HorseLook;

@Mixin(LivingEntityRenderState.class)
public class HorseStateMixin implements HorseLook {
	@Unique
	private boolean purelyImproved$faded;
	@Unique
	private final ItemStackRenderState purelyImproved$gearState = new ItemStackRenderState();

	@Override
	public boolean purelyImproved$isFaded() {
		return purelyImproved$faded;
	}

	@Override
	public void purelyImproved$setFaded(boolean faded) {
		purelyImproved$faded = faded;
	}

	@Override
	public ItemStackRenderState purelyImproved$gear() {
		return purelyImproved$gearState;
	}
}
