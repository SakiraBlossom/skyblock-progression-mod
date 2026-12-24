package com.sakirablossom.sbpqol;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** /sbpqol: every part of the mod with a button to switch it, in sections. Hover a button to read what it does. */
public final class QolScreen extends Screen {
	private static final double[] TIMES = {2, 3, 4, 6, 8, 10};
	private static final String[] TABS = {"General", "Chat", "Shortcuts", "HUD"};
	/** The open section. Kept while the game runs, so the page comes back where you left it. For the tests it can be set. */
	public static int tab;
	private int cells;

	public QolScreen() { super(Component.literal("Skyblock Progression QOL")); }

	@Override
	protected void init() {
		Config c = QolMod.config();
		cells = 0;
		tab = Math.clamp(tab, 0, TABS.length - 1);
		int tw = 74, tx = width / 2 - (TABS.length * (tw + 4) - 4) / 2;
		for (int i = 0; i < TABS.length; i++) {
			int n = i;
			Button b = Button.builder(Component.literal(TABS[i]), x -> { tab = n; rebuildWidgets(); }).bounds(tx + i * (tw + 4), 22, tw, 18).build();
			b.active = i != tab;
			addRenderableWidget(b);
		}
		switch (tab) {
			case 0 -> {
				cell(() -> "Zoom: " + (c.zoom ? "On" : "Off"), () -> c.zoom = !c.zoom, "Hold the zoom key (" + Zoom.key.getTranslatedKeyMessage().getString() + ", change it in Options > Controls) and the world comes closer. The mouse wheel brings it closer still or lets it go back.");
				cell(() -> "Zoom starts at: " + (int) c.zoomTimes + "x", () -> { int i = 0; for (int k = 0; k < TIMES.length; k++) if (TIMES[k] <= c.zoomTimes) i = k; c.zoomTimes = TIMES[(i + 1) % TIMES.length]; }, "How much closer things are the moment you press the zoom key.");
				cell(() -> "Levels on slots: " + (c.slotLevels ? "On" : "Off"), () -> c.slotLevels = !c.slotLevels, "In menus, in SkyBlock: a small number on everything that has a level in its name. A pet shows its level, a minion its tier, a skill or collection its level, a potion and an enchanted book theirs.");
				cell(() -> "Full brightness: " + (c.bright ? "On" : "Off"), () -> c.bright = !c.bright, "Dark places are lit as if you had drunk a Night Vision potion. Only the light of your picture changes. Hypixel lists brightness changes as allowed.");
				cell(() -> "Wiki key: " + (c.wiki ? "On" : "Off"), () -> c.wiki = !c.wiki, "In menus, in SkyBlock: point at an item and press " + Wiki.key.getTranslatedKeyMessage().getString() + " (change it in Options > Controls). A link to the item in the SkyBlock wiki appears in your chat. The mod never opens your browser by itself: you click the link.");
			}
			case 1 -> {
				cell(() -> "Chat buttons: " + (c.chatButtons ? "On" : "Off"), () -> { c.chatButtons = !c.chatButtons; ChatSwitch.reset(); }, "All, Party and Co-op over the chat box, on Hypixel. Click one and what you type goes to that chat until you click another. Your message is sent with Hypixel's own /pc or /cc in front; nothing is sent when you only click.");
				cell(() -> "Chat keeps: " + c.chatLines + " lines", () -> c.chatLines = c.chatLines >= 2000 ? 100 : c.chatLines >= 1000 ? 2000 : c.chatLines >= 500 ? 1000 : 500, "How far back you can scroll in the chat. The game alone keeps 100 lines.");
				cell(() -> "Repeats: " + (c.chatFold ? "Folded" : "Shown"), () -> c.chatFold = !c.chatFold, "Folded: a line that says exactly what the line before it says is not written again; the one that is there gets a count, like (x3).");
				for (Tidy.Kind k : Tidy.KINDS.values())
					cell(() -> k.label() + ": " + (Tidy.hidden(k) ? "Hidden" : "Shown"), () -> Tidy.flip(k), "Chat tidy-up, in SkyBlock. " + k.help());
			}
			case 3 -> {
				cell(() -> "Commissions: " + (c.noteCommissions ? "On" : "Off"), () -> c.noteCommissions = !c.noteCommissions, "In the mining islands: your commissions and how far each one is, in a small list at the left edge. It is the same list Hypixel shows when you hold Tab.");
				cell(() -> "Slayer quest: " + (c.noteSlayer ? "On" : "Off"), () -> c.noteSlayer = !c.noteSlayer, "While a slayer quest runs: the boss and your progress, in the small list at the left edge. It is what the board at the right edge says.");
				cell(() -> "List sits: " + (c.notePlace == 1 ? "Top left" : c.notePlace == 2 ? "Right" : "Free side"), () -> c.notePlace = (Math.clamp(c.notePlace, 0, 2) + 1) % 3, "Where the small list is drawn. Free side: at the right edge under your bars when the Skyblock Progression GUI mod is there, in the top left corner without it.");
				cell(() -> "Yaw and pitch: " + (c.noteAngles ? "On" : "Off"), () -> c.noteAngles = !c.noteAngles, "A line with the way you look, as two numbers. Handy to set up a farm. The mouse lock key (Options > Controls) keeps your view still while you farm; the list says Mouse locked while it is on.");
				cell(() -> "Places from chat: " + (c.spots ? "On" : "Off"), () -> c.spots = !c.spots, "When someone writes a place in the chat as x: 12, y: 80, z: -340, a small pin shows where it is for two minutes, with their name and how far it is. Your own key for it (Options > Controls) writes your place into the chat you talk in, once per press.");
				cell(() -> "Fishing timer: " + (c.noteFishing ? "On" : "Off"), () -> c.noteFishing = !c.noteFishing, "While your fishing line is out: how long it has been out, in the small list at the left edge. It turns gold after 20 seconds. When Hypixel shows its !!! over the bobber, the line says so and you hear a short ring. It never reels in for you.");
			}
			default -> {
				cell(() -> "Shortcuts: " + (c.shortcuts ? "On" : "Off"), () -> c.shortcuts = !c.shortcuts, "On Hypixel. Short commands: type the short one and the long one goes out in its place. Command keys: press a key you bound in Options > Controls and its command goes out once. Nothing is ever sent without you typing or pressing.");
				int left = width / 2 - 166, right = width / 2 + 8, y = top() + 38;
				for (int i = 0; i < Shortcuts.COMMANDS; i++) {
					int n = i;
					box(left, y + i * 20, 44, c.shortFrom[i], "/short", s -> c.shortFrom[n] = s);
					box(left + 48, y + i * 20, 116, c.shortTo[i], "/the full command", s -> c.shortTo[n] = s);
				}
				for (int i = 0; i < Shortcuts.KEYS; i++) {
					int n = i;
					box(right + 36, y + i * 20, 120, c.keyCommand[i], "/command", s -> c.keyCommand[n] = s);
				}
			}
		}
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 50, height - 24, 100, 20).build());
	}

	private int top() { return 44; }

	private void cell(Supplier<String> label, Runnable click, String help) {
		int w = 150, i = cells++, x = width / 2 - w - 2 + i % 2 * (w + 4), y = top() + i / 2 * 24;
		addRenderableWidget(Button.builder(Component.literal(label.get()), b -> { click.run(); b.setMessage(Component.literal(label.get())); })
			.bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(help))).build());
	}

	private void box(int x, int y, int w, String value, String hint, Consumer<String> changed) {
		EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint));
		b.setMaxLength(120);
		b.setValue(value == null ? "" : value);
		b.setHint(Component.literal(hint).withColor(0x808088));
		b.setResponder(changed);
		addRenderableWidget(b);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		g.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
		if (tab == 2 && QolMod.config() != null) {
			int left = width / 2 - 166, right = width / 2 + 8, y = top() + 38;
			g.text(font, "You type", left, y - 11, 0xFFB8B8C4, false);
			g.text(font, "and this goes out", left + 48, y - 11, 0xFFB8B8C4, false);
			g.text(font, "Command keys", right, y - 11, 0xFFB8B8C4, false);
			for (int i = 0; i < Shortcuts.KEYS; i++) g.text(font, "Key " + (i + 1), right, y + i * 20 + 5, 0xFFFFFFFF, false);
			g.text(font, "Bind the keys in", right, y + Shortcuts.KEYS * 20 + 4, 0xFF8C8C98, false);
			g.text(font, "Options > Controls.", right, y + Shortcuts.KEYS * 20 + 14, 0xFF8C8C98, false);
		}
	}

	@Override
	public void removed() { QolMod.config().save(); super.removed(); }
}
