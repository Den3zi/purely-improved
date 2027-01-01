package purely.improved.api;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import purely.improved.fire.FireTypes;

import java.util.function.Predicate;

/** New kinds of fire, for example magic fire. */
public final class PurelyFire {
	private PurelyFire() {
	}

	/**
	 * id: any unique name. source: which blocks set this fire. smokeColour: 0xRRGGBB.
	 * texture: the flame texture without _0 and _1, for example "mymod:block/green_fire".
	 */
	public static void register(String id, Predicate<BlockState> source, ParticleOptions flame, int smokeColour, String texture) {
		FireTypes.register(new FireTypes.FireType(id, source, flame, smokeColour, texture));
	}
}
