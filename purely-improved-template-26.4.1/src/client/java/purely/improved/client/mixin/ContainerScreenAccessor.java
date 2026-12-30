package purely.improved.client.mixin;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
	@Invoker("getHoveredSlot")
	SlotWidget purelyImproved$getHoveredSlot();

	@Invoker("slotClicked")
	void purelyImproved$slotClicked(SlotWidget widget, int slotId, int button, ContainerInput input);

	@Accessor("slotGroups")
	List<SlotGroup> purelyImproved$getSlotGroups();

	@Accessor("leftPos")
	int purelyImproved$getLeftPos();

	@Accessor("imageWidth")
	int purelyImproved$getImageWidth();

	@Accessor("topPos")
	int purelyImproved$getTopPos();
}
