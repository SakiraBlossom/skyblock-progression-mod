package com.sakirablossom.sbpgui.test;

/** For quick looks: with SBP_ONLY=recipes only that test plays, the others end right away. Without it all of them play. */
final class Only {
	private Only() {}
	static boolean not(String name) { String only = System.getenv("SBP_ONLY"); return only != null && !only.isBlank() && !only.equals(name); }
}
