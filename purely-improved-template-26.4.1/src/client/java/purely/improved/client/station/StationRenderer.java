package purely.improved.client.station;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import purely.improved.api.VisualWorkstations;
import purely.improved.client.api.StationLayouts;
import purely.improved.config.ModConfig;
import purely.improved.station.Stored;

import java.util.List;

/** Draws the stored items on the stations around the player. */
public final class StationRenderer {
	private static final int CHUNKS = 3;

	private StationRenderer() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(StationRenderer::render);
	}

	private static void render(LevelSubmitContext context) {
		Minecraft client = Minecraft.getInstance();
		ClientLevel level = client.level;

		if (level == null || client.player == null || !ModConfig.get().visualWorkstations) return;

		Vec3 camera = context.levelState().cameraRenderState.pos;
		int centreX = client.player.blockPosition().getX() >> 4;
		int centreZ = client.player.blockPosition().getZ() >> 4;

		for (int x = -CHUNKS; x <= CHUNKS; x++) {
			for (int z = -CHUNKS; z <= CHUNKS; z++) {
				List<Stored> list = level.getChunk(centreX + x, centreZ + z).getAttached(Stored.CHUNK);

				if (list == null) continue;

				for (Stored stored : list) {
					draw(context, client, level, camera, stored);
				}
			}
		}
	}

	private static void draw(LevelSubmitContext context, Minecraft client, ClientLevel level, Vec3 camera, Stored stored) {
		BlockPos pos = stored.pos();
		BlockState state = level.getBlockState(pos);
		VisualWorkstations.Station station = VisualWorkstations.of(state);

		if (station == null) return;

		StationLayouts.Layout layout = StationLayouts.of(station.id());

		if (layout == null) return;

		Direction viewer = Direction.from2DDataValue(stored.facing());
		// Lit by the air above the block.
		int light = level.getBrightness(LightLayer.BLOCK, pos.above()) << 4
				| level.getBrightness(LightLayer.SKY, pos.above()) << 20;
		PoseStack pose = context.poseStack();

		for (int slot = 0; slot < stored.items().size(); slot++) {
			ItemStack stack = stored.items().get(slot);

			if (stack.isEmpty()) continue;

			StationLayouts.Place place = layout.place(slot, state, viewer);
			ItemStackRenderState item = new ItemStackRenderState();
			client.getItemModelResolver().updateForLiving(item, stack, ItemDisplayContext.FIXED, client.player);
			// Blocks stand on the surface, flat items lie on it.
			boolean block = item.usesBlockLight();

			// The game draws block items at half size, which makes them tiny here.
			float scale = block ? place.scale() * 1.5F : place.scale();

			double x = place.x();
			double y = place.y();
			double z = place.z();
			float yaw = place.yaw();

			if (place.floating()) {
				double seconds = (System.currentTimeMillis() % 3_600_000L) / 1000.0;
				double turn = seconds * 0.8;
				double awayX = x - 0.5;
				double awayZ = z - 0.5;
				// Items away from the middle circle around it.
				x = 0.5 + awayX * Math.cos(turn) - awayZ * Math.sin(turn);
				z = 0.5 + awayX * Math.sin(turn) + awayZ * Math.cos(turn);
				y += Math.sin(seconds * 2.0) * 0.02;
				yaw += (float) (seconds * 45.0 % 360.0);
			}

			pose.pushPose();
			pose.translate(pos.getX() + x - camera.x, pos.getY() + y - camera.y, pos.getZ() + z - camera.z);
			pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(yaw)));

			if (block || place.upright()) {
				pose.translate(0.0, scale * (block ? 0.25 : 0.5), 0.0);
			} else {
				pose.translate(0.0, scale / 32.0 + 0.002, 0.0);
				pose.mulPose(new Matrix4f().rotationX((float) (-Math.PI / 2.0)));
			}

			pose.scale(scale, scale, scale);
			item.submit(pose, context.submitNodeCollector(), light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}
}
