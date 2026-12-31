package purely.improved.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Seats are counted and arranged as if the banner holder was not there. */
@Mixin(AbstractBoat.class)
public class BoatSeatsMixin {
	@ModifyExpressionValue(method = {"canAddPassenger", "positionRider", "getPassengerAttachmentPoint"}, require = 0,
			at = @At(value = "INVOKE", target = "getPassengers()Ljava/util/List;"))
	private List<Entity> purelyImproved$withoutBanner(List<Entity> original, @Local(argsOnly = true) Entity passenger) {
		// The holder itself may always board; an armor stand can only be in a boat as a holder.
		if (passenger instanceof ArmorStand) return List.of();

		if (original.stream().noneMatch(entity -> entity instanceof ArmorStand)) return original;

		return original.stream().filter(entity -> !(entity instanceof ArmorStand)).toList();
	}
}
