package purely.improved.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boats keep passengers looking forward; after seating the banner holder, turn it backwards. */
@Mixin(AbstractBoat.class)
public class BoatBannerRotationMixin {
	@Inject(method = "positionRider", at = @At("TAIL"), require = 0)
	private void purelyImproved$lookBack(CallbackInfo info, @Local(argsOnly = true) Entity passenger) {
		if (passenger instanceof ArmorStand stand) {
			// A banner worn on the head is drawn high up, so the holder sits low in the boat.
			double yaw = Math.toRadians(((AbstractBoat) (Object) this).getYRot());
			// 1.7 down to the floor of the boat, 0.22 further towards the back edge.
			stand.setPos(stand.getX() + Math.sin(yaw) * 0.22, stand.getY() - 1.7, stand.getZ() - Math.cos(yaw) * 0.22);
			float back = ((AbstractBoat) (Object) this).getYRot() + 180.0F;
			stand.setYRot(back);
			stand.setYHeadRot(back);
			stand.setYBodyRot(back);
		}
	}
}
