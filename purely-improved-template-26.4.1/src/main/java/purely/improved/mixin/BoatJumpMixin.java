package purely.improved.mixin;

import purely.improved.api.PurelyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import purely.improved.config.ModConfig;

/** Makes a boat jumpable the way a horse is, so the game shows and charges its own jump bar. */
@Mixin(AbstractBoat.class)
public class BoatJumpMixin implements PlayerRideableJumping {
	// Upward speed that lifts a boat by one block. Tune this if the hop is too low or too high.
	@Unique
	private static final double PURELY_ONE_BLOCK = 0.38;
	// The last two notches of the bar give the full height.
	@Unique
	private static final int PURELY_FULL_FROM = 89;

	@Override
	public void onPlayerJump(int power) {
		AbstractBoat boat = (AbstractBoat) (Object) this;
		boolean onWater = boat.isInWater()
				|| !boat.level().getFluidState(BlockPos.containing(boat.getX(), boat.getY() - 0.1, boat.getZ())).isEmpty();

		if (!onWater || power <= 0) return;

		double strength = power >= PURELY_FULL_FROM ? 1.0 : Math.sqrt(power / (double) PURELY_FULL_FROM);
		Vec3 movement = boat.getDeltaMovement();
		boat.setDeltaMovement(movement.x, PURELY_ONE_BLOCK * strength, movement.z);
	}

	@Override
	public boolean canJump() {
		return ModConfig.get().boatJump && !PurelyTags.is((AbstractBoat) (Object) this, PurelyTags.BOAT_JUMP_DISABLED);
	}

	@Override
	public void handleStartJump(int power) {
	}

	@Override
	public void handleStopJump() {
	}
}
