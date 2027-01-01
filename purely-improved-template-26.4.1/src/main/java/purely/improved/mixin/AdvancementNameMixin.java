package purely.improved.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import purely.improved.advancement.AdvancementLinks;
import purely.improved.config.ModConfig;

/** Makes the advancement name in chat clickable. */
@Mixin(Advancement.class)
public class AdvancementNameMixin {
	@ModifyReturnValue(method = "name(Lnet/minecraft/advancements/AdvancementHolder;)Lnet/minecraft/network/chat/Component;",
			require = 0, at = @At("RETURN"))
	private static Component purelyImproved$clickable(Component original, AdvancementHolder holder) {
		if (!ModConfig.get().advancementLinks) return original;

		return original.copy().withStyle(style -> style.withClickEvent(
				new ClickEvent.RunCommand("/" + AdvancementLinks.COMMAND + " " + holder.id())));
	}
}
