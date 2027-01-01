package purely.improved.client.mixin;

import purely.improved.client.api.MountGearOffsets;
import purely.improved.api.PurelyTags;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.client.mount.HorseFade;
import purely.improved.client.mount.HorseLook;
import purely.improved.config.ModConfig;
import purely.improved.mount.HorseGear;
import purely.improved.mount.Horses;

/** Looking down from a horse makes it see-through. */
@Mixin(LivingEntityRenderer.class)
public abstract class HorseSeeThroughMixin {
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
			+ "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
			+ "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("RETURN"))
	private void purelyImproved$fade(CallbackInfo info, @Local(argsOnly = true) LivingEntity entity,
			@Local(argsOnly = true) LivingEntityRenderState state) {
		Minecraft client = Minecraft.getInstance();
		HorseLook look = (HorseLook) state;
		boolean faded = client.player != null && client.player.getVehicle() == entity && client.player.getXRot() > 60
				&& Horses.isRiddenHorse(entity) && Horses.has(entity, PurelyTags.MOUNT_SEE_THROUGH);
		look.purelyImproved$setFaded(faded);

		if (faded) {
			// Invisible but still visible to this player is how the game draws things see-through.
			state.isInvisible = true;
			state.isInvisibleToPlayer = false;
		}

		ItemStack gear = Horses.isHorse(entity) && ModConfig.get().betterHorses ? HorseGear.get(entity) : ItemStack.EMPTY;

		look.purelyImproved$setGearOffset(MountGearOffsets.of(entity.getType()));
		look.purelyImproved$setGearColour(gear.getItem() instanceof BannerItem banner
				? 0xFF000000 | purelyImproved$rgb(banner.getColor().getSerializedName()) : 0);

		if (gear.isEmpty()) {
			look.purelyImproved$gear().clear();
		} else {
			client.getItemModelResolver().updateForLiving(look.purelyImproved$gear(), gear, ItemDisplayContext.FIXED, entity);
		}
	}

	// The sixteen dye colours.
	@Unique
	private static int purelyImproved$rgb(String dye) {
		return switch (dye) {
			case "orange" -> 0xF9801D;
			case "magenta" -> 0xC74EBD;
			case "light_blue" -> 0x3AB3DA;
			case "yellow" -> 0xFED83D;
			case "lime" -> 0x80C71F;
			case "pink" -> 0xF38BAA;
			case "gray" -> 0x474F52;
			case "light_gray" -> 0x9D9D97;
			case "cyan" -> 0x169C9C;
			case "purple" -> 0x8932B8;
			case "blue" -> 0x3C44AA;
			case "brown" -> 0x835432;
			case "green" -> 0x5E7C16;
			case "red" -> 0xB02E26;
			case "black" -> 0x1D1D21;
			default -> 0xF9FFFE;
		};
	}

	// The game draws see-through things at 15%; half is easier to read.
	@ModifyExpressionValue(method = "submit", require = 0, at = @At(value = "CONSTANT", args = "intValue=654311423"))
	private int purelyImproved$alpha(int original, @Local(argsOnly = true) LivingEntityRenderState state) {
		if (!((HorseLook) state).purelyImproved$isFaded()) return original;

		HorseFade.report("body");
		return HorseFade.ALPHA << 24 | 0x00FFFFFF;
	}

	@Inject(method = SUBMIT, at = @At("HEAD"))
	private void purelyImproved$start(CallbackInfo info, @Local(argsOnly = true) LivingEntityRenderState state) {
		HorseFade.drawing = ((HorseLook) state).purelyImproved$isFaded();
	}

	@Inject(method = SUBMIT, at = @At("RETURN"))
	private void purelyImproved$stop(CallbackInfo info) {
		HorseFade.drawing = false;
	}
}
