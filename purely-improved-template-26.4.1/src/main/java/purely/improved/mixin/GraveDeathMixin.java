package purely.improved.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import purely.improved.grave.GraveCreator;

/** Moves the items to a grave just before the game would drop them. */
@Mixin(LivingEntity.class)
public abstract class GraveDeathMixin {
	@Inject(method = "dropAllDeathLoot", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;dropEquipment(Lnet/minecraft/server/level/ServerLevel;)V"))
	private void purelyImproved$makeGrave(ServerLevel level, DamageSource source, CallbackInfo info) {
		if ((Object) this instanceof ServerPlayer player) {
			GraveCreator.onDeath(player, level, source);
		}
	}
}
