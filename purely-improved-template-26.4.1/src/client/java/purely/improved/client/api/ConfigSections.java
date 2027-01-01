package purely.improved.client.api;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Lets an add-on show its own switches in the Purely Improved settings screen. */
public final class ConfigSections {
	/** sectionKey and labelKey are translation keys; save writes your own config file. */
	public record Toggle(String sectionKey, String labelKey, BooleanSupplier get, Consumer<Boolean> set, Runnable save) {
	}

	private static final List<Toggle> TOGGLES = new ArrayList<>();

	private ConfigSections() {
	}

	public static void add(Toggle toggle) {
		TOGGLES.add(toggle);
	}

	public static List<Toggle> all() {
		return TOGGLES;
	}
}
