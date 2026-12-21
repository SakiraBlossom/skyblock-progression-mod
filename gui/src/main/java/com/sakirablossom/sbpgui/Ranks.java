package com.sakirablossom.sbpgui;

import net.fabricmc.loader.api.FabricLoader;

import java.util.function.Supplier;

/** The same ranks as on the website. The chart mod tells us yours; every rank unlocks a theme. */
public final class Ranks {
	public static final String[] NAMES = {"Novice", "Apprentice", "Adept", "Skilled", "Expert", "Veteran", "Elite", "Master", "Grandmaster", "Superior"};
	/** Only used by the automatic screenshots. */
	public static int pretend = -1;

	private Ranks() {}

	/** Best rank so far, so a theme you unlocked stays yours. */
	@SuppressWarnings("unchecked")
	public static int now() {
		if (pretend >= 0) return pretend;
		Config c = GuiMod.config();
		var found = FabricLoader.getInstance().getEntrypoints("skyblock-progression:rank", Supplier.class);
		if (!found.isEmpty() && ((Supplier<Object>) found.getFirst()).get() instanceof Integer r && r > c.bestRank) { c.bestRank = Math.min(9, r); c.save(); }
		return c.bestRank;
	}

	public static boolean unlocked(Skin s) { return s.rank <= now(); }
}
