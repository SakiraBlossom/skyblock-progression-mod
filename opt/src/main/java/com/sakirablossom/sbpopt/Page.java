package com.sakirablossom.sbpopt;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A settings page in the look of the Skyblock Progression GUI mod: its panel, its buttons, and the theme you picked there (Wood when
 * that mod is not installed). Sections along the top, two columns of buttons under them; hover a button to read what it does.
 */
abstract class Page extends Screen {
	static final int W = 300;
	protected int left, top, cells, high;
	private final List<int[]> boxes = new ArrayList<>();

	/** The screen to go back to when this one closes (Mod Menu's list), or none. */
	net.minecraft.client.gui.screens.Screen back;

	Page(String title) { super(Component.literal(title)); }

	@Override public void onClose() { if (back != null) minecraft.gui.setScreen(back); else super.onClose(); }

	/** The names of the sections, the open one, and what happens when another is picked. */
	abstract String[] tabs();
	abstract int tab();
	abstract void pick(int tab);
	/** How many rows of buttons the open section needs (the page is as tall as that). */
	abstract int rows();
	/** How tall the open section is. A section with more than buttons says so itself. */
	int bodyHigh() { return rows() * 22; }
	/** Puts the buttons of the open section on the page. */
	abstract void build();

	/** The theme picked in the GUI mod, if that is installed. */
	private static void theme() {
		try {
			Path f = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui.json");
			if (Files.exists(f)) Skin.use(Skin.valueOf(JsonParser.parseString(Files.readString(f)).getAsJsonObject().get("skin").getAsString()));
		} catch (Exception e) { /* no theme picked yet: Wood */ }
	}

	@Override
	protected void init() {
		theme();
		String[] tabs = tabs();
		high = 26 + (tabs.length > 1 ? 24 : 0) + bodyHigh() + 30;
		left = width / 2 - W / 2; top = Math.max(6, height / 2 - high / 2);
		cells = 0;
		boxes.clear();
		if (tabs.length > 1) {
			int text = 0, x = left + 12;
			for (String t : tabs) text += font.width(t);
			int spare = Math.max(0, W - 24 - (tabs.length - 1) * 4 - text);
			for (int i = 0; i < tabs.length; i++) {
				int n = i, wide = font.width(tabs[i]) + spare / tabs.length;
				addRenderableWidget(new SkinButton(x, top + 20, wide, 18, () -> tabs[n], () -> { pick(n); rebuildWidgets(); }).lit(() -> tab() == n));
				x += wide + 4;
			}
		}
		build();
		addRenderableWidget(new SkinButton(left + W / 2 - 50, top + high - 26, 100, 20, () -> "Done", this::onClose));
	}

	/** Where the rows of the open section start. */
	protected int rowsTop() { return top + 20 + (tabs().length > 1 ? 24 : 0); }

	protected void cell(Supplier<String> label, Runnable click, String help) {
		int wide = (W - 24 - 4) / 2, i = cells++, x = left + 12 + i % 2 * (wide + 4), y = rowsTop() + i / 2 * 22;
		SkinButton b = new SkinButton(x, y, wide, 20, label, click);
		b.setTooltip(Tooltip.create(Component.literal(help)));
		addRenderableWidget(b);
	}

	/** A box to type in, in the dark look of the search boxes of the GUI mod. */
	protected void box(int x, int y, int wide, String value, String hint, Consumer<String> changed) {
		EditBox b = new EditBox(font, x + 4, y + 4, wide - 8, 10, Component.literal(hint));
		b.setBordered(false);
		b.setMaxLength(120);
		b.setTextColor(0xFFFFFFFF);
		b.setValue(value == null ? "" : value);
		b.setHint(Component.literal(hint).withColor(0x8C8494));
		b.setResponder(changed);
		addRenderableWidget(b);
		boxes.add(new int[]{x, y, wide});
	}

	/** Words on the panel, in the theme's quiet color. */
	protected void words(GuiGraphicsExtractor g, String text, int x, int y) { g.text(font, text, x, y, Skin.now().soft, Skin.now().dark); }

	/** For what a section wants to draw besides its buttons. */
	protected void extras(GuiGraphicsExtractor g) { }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Skin k = Skin.now();
		k.panel(g, left, top, W, high);
		int plate = Math.max(120, font.width(title) + 24);
		k.plate(g, width / 2 - plate / 2, top - 5, plate);
		g.text(font, title, width / 2 - font.width(title) / 2, top - 1, k.ribbonText(), false);
		if (tabs().length > 1) g.fill(left + 12, top + 40, left + W - 12, top + 41, 0x40000000 | k.soft & 0xFFFFFF);
		for (int[] b : boxes) { g.fill(b[0], b[1], b[0] + b[2], b[1] + 18, 0xFF000000 | k.soft & 0xFFFFFF); g.fill(b[0] + 1, b[1] + 1, b[0] + b[2] - 1, b[1] + 17, 0xFF1C1622); }
		extras(g);
	}
}
