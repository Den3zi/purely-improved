package purely.improved.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.cooking.CampfireFood;

/** Puts cooked food back on the campfire instead of throwing it out. */
@Mixin(CampfireBlockEntity.class)
public class CampfireMixin {
	@Inject(method = "cookTick", at = @At("HEAD"), cancellable = true)
	private static void purelyImproved$burn(CallbackInfo info, @Local(argsOnly = true) ServerLevel level,
			@Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) CampfireBlockEntity campfire) {
		if (CampfireFood.enabled() && CampfireFood.tick(level, pos, campfire)) {
			info.cancel();
		}
	}

	@WrapOperation(method = "cookTick", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/Containers;dropItemStack(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V"))
	private static void purelyImproved$keep(Level level, double x, double y, double z, ItemStack result,
			Operation<Void> original, @Share("kept") LocalRef<ItemStack> kept) {
		if (CampfireFood.enabled()) {
			kept.set(CampfireFood.markReady(result, level.getGameTime()));
		} else {
			original.call(level, x, y, z, result);
		}
	}

	@WrapOperation(method = "cookTick", require = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/core/NonNullList;set(ILjava/lang/Object;)Ljava/lang/Object;"))
	private static Object purelyImproved$putBack(NonNullList<Object> items, int slot, Object value,
			Operation<Object> original, @Share("kept") LocalRef<ItemStack> kept) {
		ItemStack food = kept.get();
		kept.set(null);
		return original.call(items, slot, food != null ? food : value);
	}
}
