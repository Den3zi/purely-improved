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
			// A banner worn on the head is drawn high up, so the holder sits low. The place is measured
			// from the boat itself, so it is the same with and without a player in the boat.
			AbstractBoat boat = (AbstractBoat) (Object) this;
			double yaw = Math.toRadians(boat.getYRot());
			// 1.825 down to the floor, 1.0 from the middle of the boat to its back edge.
			stand.setPos(boat.getX() + Math.sin(yaw), stand.getY() - 1.825, boat.getZ() - Math.cos(yaw));
			float back = ((AbstractBoat) (Object) this).getYRot() + 180.0F;
			stand.setYRot(back);
			stand.setYHeadRot(back);
			stand.setYBodyRot(back);
		}
	}
}
