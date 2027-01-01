package purely.improved.api;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Rules for armor against thorns, for cases the item tags cannot express (set bonuses and the like).
 * Simple exceptions belong in the tags thorn_pierced_armor and thorn_proof_armor.
 */
public final class ThornArmor {
	public enum Result {
		PASS, PROTECTS, PIERCED
	}

	@FunctionalInterface
	public interface Rule {
		Result test(Player player, EquipmentSlot slot, ItemStack stack, boolean cactus);
	}

	private static final List<Rule> RULES = new ArrayList<>();

	private ThornArmor() {
	}

	public static void register(Rule rule) {
		RULES.add(rule);
	}

	/** The first rule with an opinion wins. */
	public static Result ask(Player player, EquipmentSlot slot, ItemStack stack, boolean cactus) {
		for (Rule rule : RULES) {
			Result result = rule.test(player, slot, stack, cactus);
			if (result != Result.PASS) return result;
		}

		return Result.PASS;
	}
}
