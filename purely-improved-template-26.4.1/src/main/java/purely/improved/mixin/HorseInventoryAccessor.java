package purely.improved.mixin;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractHorse.class)
public interface HorseInventoryAccessor {
	@Accessor("inventory")
	SimpleContainer purelyImproved$getInventory();

	@Accessor("inventory")
	void purelyImproved$setInventory(SimpleContainer inventory);
}
