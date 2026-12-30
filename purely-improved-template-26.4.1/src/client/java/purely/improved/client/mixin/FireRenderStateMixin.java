package purely.improved.client.mixin;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import purely.improved.client.fire.FireTyped;
import purely.improved.fire.FireTypes;

@Mixin(EntityRenderState.class)
public class FireRenderStateMixin implements FireTyped {
	@Unique
	private FireTypes.FireType purelyImproved$fireType = FireTypes.NORMAL;

	@Override
	public FireTypes.FireType purelyImproved$getFireType() {
		return purelyImproved$fireType;
	}

	@Override
	public void purelyImproved$setFireType(FireTypes.FireType type) {
		purelyImproved$fireType = type;
	}
}
