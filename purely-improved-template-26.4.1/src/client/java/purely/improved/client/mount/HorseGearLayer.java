package purely.improved.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws the chest or banner on both flanks of a horse. */
public class HorseGearLayer extends RenderLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
	public HorseGearLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state,
			float limbAngle, float limbDistance) {
		HorseLook look = (HorseLook) state;

		if (look.purelyImproved$gear().isEmpty() || look.purelyImproved$isFaded()) return;

		for (int side = -1; side <= 1; side += 2) {
			poseStack.pushPose();
			// In model space down is positive and the tail is towards positive z.
			poseStack.translate(side * 0.40, 0.45, 0.30);
			poseStack.mulPose(new Matrix4f().rotationZ((float) Math.PI));
			poseStack.mulPose(new Matrix4f().rotationY(side * (float) Math.PI / 2.0F));
			poseStack.scale(0.8F, 0.8F, 0.8F);
			look.purelyImproved$gear().submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}
}
