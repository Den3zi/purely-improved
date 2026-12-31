package purely.improved.client.mount;

import purely.improved.PurelyImproved;

/** Set while a faded horse is being drawn, so saddle and armor can fade with it. */
public final class HorseFade {
	/** How solid the faded horse is: 0x80 is half. */
	public static final int ALPHA = 0x80;
	public static boolean drawing;
	private static final java.util.Set<String> REPORTED = new java.util.HashSet<>();

	private HorseFade() {
	}

	/** Writes each working part to the log once, to see what did not attach. */
	public static void report(String part) {
		if (REPORTED.add(part)) PurelyImproved.LOGGER.info("horse fade works for: {}", part);
	}
}
