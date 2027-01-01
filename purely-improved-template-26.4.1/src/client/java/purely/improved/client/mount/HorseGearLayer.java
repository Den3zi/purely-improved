package purely.improved.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Draws the chest or banner on both flanks of a horse. */
public class HorseGearLayer extends RenderLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
	public HorseGearLayer(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state,
			float limbAngle, float limbDistance) {
		HorseLook look = (HorseLook) state;

		if (look.purelyImproved$gear().isEmpty()) return;

		boolean banner = look.purelyImproved$gearColour() != 0;
		int alpha = look.purelyImproved$isFaded() ? HorseFade.ALPHA : 0xFF;

		for (int side = -1; side <= 1; side += 2) {
			if (banner) drawPole(poseStack, collector, light, alpha, side);

			poseStack.pushPose();
			// In model space down is positive and the tail is towards positive z.
			float[] offset = look.purelyImproved$gearOffset();
			poseStack.translate(side * offset[0], offset[1], offset[2]);

			if (look.purelyImproved$isFaded()) {
				drawFaded(poseStack, collector, light, look.purelyImproved$gearColour(), side);
				poseStack.popPose();
				continue;
			}

			poseStack.mulPose(new Matrix4f().rotationZ((float) Math.PI));
			poseStack.mulPose(new Matrix4f().rotationY(side * (float) Math.PI / 2.0F));
			poseStack.scale(0.8F, 0.8F, 0.8F);
			look.purelyImproved$gear().submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
	}

	// Items cannot be drawn see-through, so a see-through copy of the shape stands in for them.
	private static void drawFaded(PoseStack poseStack, SubmitNodeCollector collector, int light, int colour, int side) {
		if (colour != 0) {
			int argb = HorseFade.ALPHA << 24 | colour & 0x00FFFFFF;
			box(poseStack, collector, light, argb, "textures/block/white_wool.png", -0.02F, -0.36F, -0.18F, 0.02F, 0.34F, 0.18F);
			return;
		}

		int argb = HorseFade.ALPHA << 24 | 0x00FFFFFF;
		// The parts of a real chest, one texture pixel being 0.025. Down is positive here.
		chestPart(poseStack, collector, light, argb, side, -0.175F, -0.075F, -0.175F, 0.175F, 0.175F, 0.175F, 0, 19, 14, 10, 14);
		chestPart(poseStack, collector, light, argb, side, -0.176F, -0.175F, -0.176F, 0.176F, -0.050F, 0.176F, 0, 0, 14, 5, 14);
		float inner = side * 0.176F;
		float outer = side * 0.201F;
		chestPart(poseStack, collector, light, argb, side, Math.min(inner, outer), -0.100F, -0.025F,
				Math.max(inner, outer), 0.000F, 0.025F, 0, 0, 2, 4, 1);
	}

	/**
	 * A box textured from the chest picture. u, v, w, h, d describe it the way the chest model does;
	 * the front with the lock points away from the horse.
	 */
	private static void chestPart(PoseStack poseStack, SubmitNodeCollector collector, int light, int argb, int side,
			float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int w, int h, int d) {
		Identifier texture = Identifier.withDefaultNamespace("textures/entity/chest/normal.png");
		float out = side > 0 ? x1 : x0;
		float in = side > 0 ? x0 : x1;

		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
			// The chest picture is stored upside down, so the lower edge comes first in it.
			int low = v + d;
			int high = v + d + h;
			face(pose, buffer, light, argb, u + 2 * d + w, high, u + 2 * d + 2 * w, low,
					out, y0, z0, out, y1, z0, out, y1, z1, out, y0, z1);
			face(pose, buffer, light, argb, u + d, high, u + d + w, low,
					in, y0, z0, in, y1, z0, in, y1, z1, in, y0, z1);
			face(pose, buffer, light, argb, u, high, u + d, low,
					x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
			face(pose, buffer, light, argb, u + d + w, high, u + 2 * d + w, low,
					x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1);
			// Top and bottom.
			face(pose, buffer, light, argb, u + d + w, v, u + d + 2 * w, v + d,
					x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
			face(pose, buffer, light, argb, u + d, v, u + d + w, v + d,
					x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
		});
	}

	// Four corners, given as top left, bottom left, bottom right, top right of the picture area.
	private static void face(PoseStack.Pose pose, VertexConsumer buffer, int light, int argb, int u0, int top, int u1, int bottom,
			float... corners) {
		int[][] picture = {{u0, top}, {u0, bottom}, {u1, bottom}, {u1, top}};

		for (int i = 0; i < 4; i++) {
			Vector3f point = pose.pose().transformPosition(corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2], new Vector3f());
			buffer.addVertex(point.x(), point.y(), point.z(), argb, picture[i][0] / 64.0F, picture[i][1] / 64.0F,
					OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
		}
	}

	/** The wooden pole and the bar the cloth hangs from. */
	private static void drawPole(PoseStack poseStack, SubmitNodeCollector collector, int light, int alpha, int side) {
		int argb = alpha << 24 | 0x00FFFFFF;
		float x = side * 0.43F;
		String wood = "textures/block/oak_log.png";

		poseStack.pushPose();
		poseStack.translate(0.0F, 0.45F, 0.30F);
		box(poseStack, collector, light, argb, wood, x - 0.02F, -0.40F, -0.025F, x + 0.02F, 0.45F, 0.025F);
		box(poseStack, collector, light, argb, wood, x - 0.025F, -0.42F, -0.22F, x + 0.025F, -0.37F, 0.22F);
		poseStack.popPose();
	}

	private static void box(PoseStack poseStack, SubmitNodeCollector collector, int light, int argb, String path,
			float x0, float y0, float z0, float x1, float y1, float z1) {
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(Identifier.withDefaultNamespace(path)), (pose, buffer) -> {
			float[][][] faces = {
					{{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}},
					{{x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}, {x0, y0, z1}},
					{{x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {x0, y0, z0}},
					{{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}},
					{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}},
					{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}};
			float[][] corners = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};

			for (float[][] face : faces) {
				for (int i = 0; i < 4; i++) {
					Vector3f point = pose.pose().transformPosition(face[i][0], face[i][1], face[i][2], new Vector3f());
					buffer.addVertex(point.x(), point.y(), point.z(), argb, corners[i][0], corners[i][1],
							OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
				}
			}
		});
	}
}
