package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Key H or /sbpgui: theme, bars and inventory, with a live preview. "New look: Off" brings the normal Minecraft look back. */
public final class SettingsScreen extends Screen {
	/** The sections of this page. Each one has a few buttons, so nothing is crowded. */
	private enum Tab {
		LOOK("Look"), BARS("Bars"), DUNGEONS("Dungeon"), FINDERS("Finders"), EXTRAS("Extras");
		final String label;
		Tab(String label) { this.label = label; }
	}
	private static final int W = 260, H = 244, TABS_Y = 84, CELLS_Y = 110;
	/** The section you had open last. */
	private static Tab tab = Tab.LOOK;
	private Bars.Look shown = GuiMod.look();
	private int left, top, cells;

	public SettingsScreen() { super(Component.literal("GUI settings")); }

	@Override
	protected void init() {
		Config c = GuiMod.config();
		left = width / 2 - W / 2; top = Math.max(10, height / 2 - H / 2);
		int[][] at = tabs();
		for (Tab t : Tab.values())
			addRenderableWidget(new SkinButton(at[t.ordinal()][0], top + TABS_Y, at[t.ordinal()][1], 18, () -> t.label, () -> { tab = t; rebuildWidgets(); }).lit(() -> tab == t));
		cells = 0;
		switch (tab) {
			case LOOK -> {
				cell(() -> "New look: " + (c.enabled ? "On" : "Off"), () -> c.enabled = !c.enabled, "Off brings the normal Minecraft look back. Key H opens this page again.");
				cell(() -> "Themes...", () -> minecraft.gui.setScreen(new ThemeScreen(this)), null);
				cell(() -> "Blur behind menus: " + (c.menuBlur ? "On" : "Off"), () -> c.menuBlur = !c.menuBlur, "With an inventory or a menu open, the world behind it is blurred a little, like behind the pause menu. How strong the blur is you set in Options > Accessibility Settings > Menu Background Blurriness.");
				cell(() -> "Character: " + (c.character ? "Shown" : "Hidden"), () -> c.character = !c.character, "Shows your character next to your armor in the inventory.");
				cell(() -> "Sidebar: " + (c.sidebar ? "Shown" : "Hidden"), () -> c.sidebar = !c.sidebar, "Hypixel's own list at the right edge. It also shows the date, slayer quests, events and dungeon info.");
				cell(() -> "Pickup list: " + (c.pickups ? "On" : "Off"), () -> c.pickups = !c.pickups, "The small list of items you just got or lost.");
				cell(() -> "Quest: " + c.quest.label, () -> c.quest = c.quest.next(), "How your tracked quest shows while you play. Box: with your place and coins. Bar: one long bar. Off: only Hypixel's own bar.");
				cell(() -> "Storage: " + (c.storeWindow ? "One window" : "Pages"), () -> c.storeWindow = !c.storeWindow, "One window: your ender chest pages and backpacks all together, each with its name, and the same for your sacks with how much is in them. The open one is bright; the others show what they held when you last opened them, and a click opens them. It is remembered on your PC only. Pages: one page at a time, as Hypixel shows them.");
				cell(() -> "NPC answers: " + (c.npcTalk ? "Window" : "Chat"), () -> c.npcTalk = !c.npcTalk, "When a character asks you to select an option: a window in the middle of the screen with your answers. Click one or press its number. Esc closes it and puts the line into the chat. Chat: like normal, you click the answer in the chat.");
				cell(() -> "Recipe window: " + (c.recipes ? "On" : "Off"), () -> c.recipes = !c.recipes, "In the crafting menu: a window with every SkyBlock item beside the grid. Click one and its recipe shows pale in your grid, with what is still missing; click it again and the recipe book opens at its page. It only shows: you put the items in yourself.");
				cell(() -> "Pause screen: " + (!c.pauseSigns ? "Normal" : c.pauseWind ? "Signs, wind" : "Signs"), () -> { if (c.pauseSigns && c.pauseWind) c.pauseWind = false; else if (c.pauseSigns) c.pauseSigns = false; else c.pauseSigns = c.pauseWind = true; }, "On SkyBlock the buttons of the pause screen can hang from chains as signs, in the look of your theme. Signs, wind: they sway a little. Signs: they hang still. Normal: the look of the game.");
				cell(() -> "Level up: " + LevelUp.NAMES[Math.clamp(c.levelUp, 0, 3)], () -> { c.levelUp = (Math.clamp(c.levelUp, 0, 3) + 1) % 4; LevelUp.example(false); }, "A calm little show under the compass when a skill, a collection or your SkyBlock level goes up. Ribbon, only the seal, or a small sign. Several levels at once show as one, different things one after the other. Close the settings to see an example.");
			}
			case BARS -> {
				cell(() -> "Bars: " + c.style.label, () -> c.style = c.style.next(), "Framed: your health is one long bar. Hearts: it is a row of ten hearts. Your mana always hangs from its end: a glass ball of water that fills and empties with it, in the metal of your theme.");
				cell(() -> "Length: " + c.length.label, () -> c.length = c.length.next(), null);
				cell(() -> "Defense: " + (c.defenseBar ? "Bar" : "Off"), () -> c.defenseBar = !c.defenseBar, "A slim bar under your health. Its strip shows how much damage your defense takes off. Its color tells the defense without a number: one color per hundred (grey, white, green, blue, purple, gold, pink, aqua, red, dark red) and one small pip on the frame per full thousand. Green with three pips is 3,200 to 3,299.");
				cell(() -> "Numbers: " + (c.numbers ? "Shown" : "Hover"), () -> c.numbers = !c.numbers, "Shown: the numbers are always on the bars. Hover: only when you point at them.");
				cell(() -> "Cracks from: " + c.fadeStart + "%", () -> c.fadeStart = c.fadeStart >= 90 ? 10 : c.fadeStart + 5, "Below this much health, your heart and its bar start to crack. Every click adds 5%; after 90% it starts again at 10%.");
				cell(() -> "Designs: " + (c.keepBestLook ? "Best" : "Current"), () -> { c.keepBestLook = !c.keepBestLook; shown = GuiMod.look(); },
					"More max health and mana give you new designs for the hearts and the water. Best: you keep the best one you ever unlocked, on all your profiles. Current: it follows the gear and the profile you are playing with.");
				cell(() -> "Preview: " + shown.label, () -> shown = Bars.Look.values()[(shown.ordinal() + 1) % Bars.Look.values().length], "Shows the next design at the top of this page. It changes nothing in the game.");
			}
			case DUNGEONS -> {
				cell(() -> "Team: " + (c.dungeonInfo ? "On" : "Off"), () -> c.dungeonInfo = !c.dungeonInfo, "In a dungeon run: who is alive or dead, the time, secrets, crypts, deaths and puzzles, under your bars. It is what Hypixel's sidebar and player list say.");
				cell(() -> "Map: " + (!c.dungeonMap ? "Off" : c.roundMap ? "Round" : "Square"), () -> { if (!c.dungeonMap) { c.dungeonMap = true; c.roundMap = true; } else if (c.roundMap) c.roundMap = false; else c.dungeonMap = false; },
					"Shows the map Hypixel gives you in every run (the one in your last hotbar slot) under your bars, with your head and your team's heads on it. Round: on a round plate that always shows every room found so far. Square: just as Hypixel draws it.");
				cell(() -> "Size: " + Dungeon.SIZE_NAMES[Math.clamp(c.plateSize, 0, 3)], () -> c.plateSize = (Math.clamp(c.plateSize, 0, 3) + 1) % 4, "How big the dungeon map is on your screen. When a big map leaves no room under it, your team stands to the left of it.");
				cell(() -> "Zoom: " + Dungeon.ZOOM_NAMES[Math.clamp(c.mapNear, 0, 3)], () -> c.mapNear = (Math.clamp(c.mapNear, 0, 3) + 1) % 4, "How close the round map looks. All rooms: every room found so far, as big as fits. Close, Closer and Closest: bigger rooms; the picture then follows you, and teammates further away wait at the rim in their direction.");
				cell(() -> "Turns: " + (c.mapTurn ? "With you" : "North up"), () -> c.mapTurn = !c.mapTurn, "With you: the round map turns, so the way you look is always up; a small red N on the rim shows north. North up: the map stays still.");
				cell(() -> "Rooms: " + Dungeon.LOOK_NAMES[Math.clamp(c.mapLook, 0, 2)], () -> c.mapLook = (Math.clamp(c.mapLook, 0, 2) + 1) % 3, "How the rooms and doors are drawn. Stone: brick floors, raised walls, doorways, locked doors as a gate of bars. Ink: drawn by hand on parchment, with a wobbly ink line, watercolor and hatching. As Hypixel: the map's own picture, just bigger (switch to this if something looks wrong).");
				cell(() -> "Score: " + (c.dungeonScore ? c.dungeonTips ? "With tips" : "On" : c.dungeonTips ? "Tips only" : "Off"), () -> { if (c.dungeonScore && c.dungeonTips) c.dungeonTips = false; else if (c.dungeonScore) { c.dungeonScore = false; c.dungeonTips = true; } else if (c.dungeonTips) c.dungeonTips = false; else c.dungeonScore = c.dungeonTips = true; }, "With tips: one more line says what the run needs next (find the key, open the door, clear the blood room, the boss), put together from what Hypixel told your team in the chat. A line under the run's numbers with the score the run stands at right now and its letter (S+ from 300, S from 270, A from 230). It is Hypixel's own sum, made from what the player list already shows: rooms done, secrets, time, crypts, deaths and puzzles. When the score first gets to S (270) and to S+ (300) you hear a ring and the line blinks, so you know when it is time for the boss. A second line says what still costs points (secrets under what the floor asks for, puzzles not solved, crypts under five, time over what the floor gives). Early in a run it can move by a few points, and a mimic only counts once a teammate's mod says so in party chat.");
				cell(() -> "S+ sign: " + (c.scoreSign ? "On" : "Off"), () -> { c.scoreSign = !c.scoreSign; if (c.scoreSign) LevelUp.rank(); }, "A sign with a golden S+ under the compass and a ring, the moment your run gets to a score of 300. It has the look you chose for Level up. The score is worked out from what Hypixel shows of the run, so now and then it can be a few points off.");
				cell(() -> "Dead tags: " + (c.hideDeadTags ? "Hidden" : "Shown"), () -> c.hideDeadTags = !c.hideDeadTags, "Hypixel sometimes leaves the name tag of a dead mob hanging in the air. Hidden: a tag with nothing alive under it is not drawn. Keys, chests and signs always stay.");
				cell(() -> "Livid: " + (c.livid() ? "On" : "Off"), () -> c.livid = c.livid() ? 0 : 1, "Floor V: a mask in his own color over the real Livid, as soon as the ceiling shows which one he is. The dungeon corner names his color too. Hypixel's allowed list does not cover this: your own risk.");
			}
			case FINDERS -> {
				String risk = " It only shows a marker; it never aims or clicks. Hypixel's rules don't say whether helpers like this are OK, so it stays off until you choose it. Use at your own risk.";
				cell(() -> "Secrets: " + (c.secretMarkers ? "Markers" : "Off"), () -> c.secretMarkers = !c.secretMarkers, "Needs the Secrets add-on. Every secret that is left in the rooms you have been in gets a marker on your screen with the picture of its kind (chest, item, bat, wither essence, lever, a wall to blow up, a way in...). The small number ties a lever or a way in to its secret. The nearest secret also shows at the edge of the screen when it is not in view. Hypixel's allowed list does not cover this: your own risk.");
				cell(() -> "Mobs: " + (!c.mobMarkers ? "Off" : c.mobsEverywhere ? "All rooms" : "Key rooms"), () -> { if (!c.mobMarkers) { c.mobMarkers = true; c.mobsEverywhere = false; } else if (!c.mobsEverywhere) c.mobsEverywhere = true; else c.mobMarkers = c.mobsEverywhere = false; }, "In a dungeon: a gold star over the mobs you must kill for the next key, and a skull when that is a mini-boss. Key rooms: only in the room next to the locked door, because the key drops there; once your team has the key, or all doors are open, there are none. All rooms: over every mob Hypixel marks with a star, which is every one you need to clear the whole floor. Every bat gets a bat in both. The nearest one also shows at the edge of the screen when it is not in view. Hypixel's allowed list does not cover this: your own risk.");
				cell(() -> "Doors: " + (c.doorMarkers ? "Markers" : "Off"), () -> c.doorMarkers = !c.doorMarkers, "In a dungeon: a gold lock over every wither door that is still shut and a red lock over the blood door, so you see where to bring the key. The places come from the map Hypixel gives you, so only doors next to a room your team has found are marked. A key that a mob dropped and that still lies on the ground gets a marker that says PICK UP. When your team has picked up the key, the door says KEY. The nearest door also shows at the edge of the screen when it is not in view. Hypixel's allowed list does not cover this: your own risk.");
				cell(() -> "Puzzles: " + (c.findPuzzles ? "On" : "Off"), () -> c.findPuzzles = !c.findPuzzles, "Dungeon puzzles. Blaze: a blaze marker in a green frame over the blaze to shoot next, a grey one over the blaze after it, and a line between them. Three Weirdos: a chest marker over the chest of the one who tells the truth. Tic Tac Toe: a marker on the square to take next. Creeper Beams: a colored line between every two lanterns that belong together. Teleport Maze: pads you have used turn red, the one that is left gets a marker. Ice Fill: the walk over every ice square. Boulder: the button to press next. With the Secrets add-on also Quiz (the right answer), Ice Path (the silverfish's way) and Water Board (when to pull which lever)." + risk);
				cell(() -> "Plants: " + (c.findPlants ? "On" : "Off"), () -> { c.findPlants = !c.findPlants; c.findMushrooms = c.findPlants; }, "Things to pick. Glowing Mushroom Cave: the mushrooms that glitter right now. Galatea: lushlilacs and fully grown sea lumies. Torrhus Canyon: ruby veilshrooms and honey hives that are full. Where the thing is an item of the game, the marker shows that item." + risk);
				cell(() -> "Critters: " + (c.findCritters ? "On" : "Off"), () -> { c.findCritters = !c.findCritters; c.findBugs = c.findCritters; }, "The shy animals you hunt. Galatea: hideonleaf, shellwise, coralot, and the place where an invisibug's sparks were seen last. Torrhus Canyon: hideonsun and blue jay. Safari: hideonfloor, sparkling critters, and in its haunted part duplicos and bloodbats. Each gets a marker with its own face." + risk);
				cell(() -> "Mining: " + (c.findMining ? "On" : "Off"), () -> c.findMining = !c.findMining, "The End: a marker on ender nodes, the blocks that let purple sparks rise. Glacite Mineshafts: a helmet marker over each corpse, in the color of its kind, but only once you have really seen the corpse; it goes away when the corpse is looted." + risk);
				cell(() -> "Eggs: " + (c.findEggs ? "On" : "Off"), () -> c.findEggs = !c.findEggs, "Hoppity's Hunt: a marker over the breakfast, lunch and dinner egg near you (gold, blue and green), until you have collected it." + risk);
				cell(() -> "Experiments: " + (c.experiments ? "Notes" : "Off"), () -> c.experiments = !c.experiments,
				"Notes for the three experiments of the Experimentation Table: the order of the notes, where the numbers were and the cards you already turned. It only shows them again; it never clicks. Hypixel's rules don't say whether helpers like this are OK, so it stays off until you choose it. Use at your own risk.");
				// helpers of the other Skyblock Progression mods that are installed (Fetchur's riddle of the QOL mod, for one): each hands over its own switch
				others("finder-cells");
				cell(() -> "Look: " + MarkerArt.LOOK_NAMES[Math.clamp(c.findLook, 0, MarkerArt.LOOKS - 1)], () -> c.findLook = (Math.clamp(c.findLook, 0, MarkerArt.LOOKS - 1) + 1) % MarkerArt.LOOKS, "How a marker looks. Pin: the picture on a dark plate with an arrow under it. Picture: the picture alone with a small arrow.");
				cell(() -> "Markers: " + (c.findEverywhere ? "Everywhere" : "In sight"), () -> c.findEverywhere = !c.findEverywhere, "Everywhere: you see the markers from anywhere, also through walls, and a thing that is not in view gets a marker at the edge of your screen that points the way. In sight: only things with nothing solid between you and them get a marker. Seeing through walls is closer to what Hypixel forbids, so this one is your call too.");
				cell(() -> "Beams: " + (c.markerBeams ? "On" : "Off"), () -> c.markerBeams = !c.markerBeams, "Every thing the finders know of gets a beam of light up into the sky, so you see its place from far away. Blocks in front of it hide it, like the light of a real beacon. Never in a dungeon. The beam goes out when you are within 10 blocks. A thing you walked away from keeps its beam. The mod only knows of a thing once Hypixel has sent it to you.");
				cell(() -> "Mythological: " + (c.findMyths ? "On" : "Off"), () -> c.findMyths = !c.findMyths, "A marker with a laurel wreath on every creature of the Mythological Ritual near you (Cretan Bull, Minotaur, Minos Inquisitor and the others), with its name. It only shows where they are.");
				cell(() -> "Beach ball: " + (c.findBall ? "On" : "Off"), () -> c.findBall = !c.findBall, "For the Bouncy Beach Ball of the Year of the Seal: a white line shows where the ball flies, and a ring on the ground shows where it comes down. An arrow on the ground leads from you to the ring. The ring is green when you stand under it. It only shows; you walk yourself. It helps in a game that pays Fishy Treats, so this one is your call.");
			}
			case EXTRAS -> {
				// the settings pages of the other Skyblock Progression mods that are installed, each with a button
				try {
					for (var other : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("skyblock-progression:settings", Runnable.class)) {
						String name = other.getProvider().getMetadata().getName().replace("Skyblock Progression ", "");
						cell(() -> name + " settings", () -> { onClose(); openOther(other); }, "Opens the settings page of the " + other.getProvider().getMetadata().getName() + " mod.");
					}
				} catch (RuntimeException e) { /* a mod that offers no page after all: no button */ }
				others("extra-cells");   // and their single switches (the quest book's "Help map roads")
			}
		}
		// The page never grows: a section with more buttons than fit gets a second page, and a button next to Done turns the pages.
		int pages = Math.max(1, (cells + PER_PAGE - 1) / PER_PAGE);
		if (page() >= pages) { PAGE[tab.ordinal()] = 0; rebuildWidgets(); return; }
		button(left + W / 2 - 50, top + CELLS_Y + 4 * 22 + 4, 100, () -> "Done", this::onClose);
		if (pages > 1) button(left + W / 2 + 54, top + CELLS_Y + 4 * 22 + 4, W / 2 - 54 - 12, () -> "Page " + (page() + 1) + "/" + pages, () -> { PAGE[tab.ordinal()] = (page() + 1) % pages; rebuildWidgets(); },
			"This section has more buttons than fit on one page. Click to see the next page.");
	}

	/** How many buttons fit on a page (four rows of two), and the page that is open in each section. */
	private static final int PER_PAGE = 8;
	private static final int[] PAGE = new int[Tab.values().length];
	private int page() { return PAGE[tab.ordinal()]; }

	/** Where the button of every section is (x and width): as wide as its name needs, with the spare room shared out evenly. */
	private int[][] tabs() {
		Tab[] all = Tab.values();
		int text = 0, x = left + 12;
		for (Tab t : all) text += font.width(t.label);
		int spare = Math.max(0, W - 24 - (all.length - 1) * 4 - text);
		int[][] out = new int[all.length][];
		for (int i = 0; i < all.length; i++) {
			int w = font.width(all[i].label) + spare / all.length + (i < spare % all.length ? 1 : 0);
			out[i] = new int[]{x, w};
			x += w + 4;
		}
		return out;
	}

	/** Buttons that the other Skyblock Progression mods hand over: {text, what a click does, help}. */
	private void others(String which) {
		try {
			for (var other : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("skyblock-progression:" + which, Supplier.class))
				for (Object o : (java.util.List<?>) other.getEntrypoint().get()) { Object[] one = (Object[]) o; @SuppressWarnings("unchecked") Supplier<String> text = (Supplier<String>) one[0]; cell(text, (Runnable) one[1], (String) one[2]); }
		} catch (RuntimeException | LinkageError e) { GuiMod.LOG.warn("[Skyblock Progression GUI] a helper of another mod could not be listed", e); }
	}

	private void cell(Supplier<String> label, Runnable click, String help) {
		int w = (W - 24 - 4) / 2, n = cells++, i = n % PER_PAGE, x = left + 12 + i % 2 * (w + 4), y = top + CELLS_Y + i / 2 * 22;
		if (n / PER_PAGE != page()) return;                             // on another page of this section
		if (help == null) button(x, y, w, label, click); else button(x, y, w, label, click, help);
	}

	/** A few words under the buttons of a section that has room for them. */
	private String[] note() {
		return switch (tab) {
			case EXTRAS -> cells > 0 ? new String[0] : new String[]{"The settings of the QOL and Optimizations mods", "open from here once those mods are installed."};
			default -> new String[0];
		};
	}

	/** For the tests: open a section by its name. */
	public static void testTab(String name) { tab = Tab.valueOf(name); PAGE[tab.ordinal()] = 0; }
	/** For the tests: open a page of a section (0 is the first). */
	public static void testPage(String name, int page) { tab = Tab.valueOf(name); PAGE[tab.ordinal()] = page; }
	/** For the tests: the middle of the button with this text on the open page, or an empty list when there is no such button. */
	public static int[] testButton(net.minecraft.client.gui.screens.Screen screen, String text) {
		if (screen != null) for (var c : screen.children()) if (c instanceof SkinButton b && text.equals(b.text())) return new int[]{b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2};
		return new int[0];
	}
	/** For the tests: the open page, the open section, the mouse, and what is under it. */
	public static String testWhere(net.minecraft.client.Minecraft mc) {
		var screen = mc.gui.screen();
		double scale = mc.getWindow().getGuiScale(), mx = mc.mouseHandler.xpos() / scale, my = mc.mouseHandler.ypos() / scale;
		String under = "nothing";
		if (screen != null) for (var c : screen.children()) if (c.isMouseOver(mx, my)) under = c instanceof SkinButton b ? "'" + b.text() + "'" : c.getClass().getSimpleName();
		return (screen == null ? "no page" : screen.getClass().getSimpleName()) + " section " + tab + " mouse " + (int) mx + "," + (int) my + " over " + under + " scale " + scale;
	}
	/** For the tests: the texts of all buttons on the open page, each between two bars. */
	public static String testButtons(net.minecraft.client.gui.screens.Screen screen) {
		StringBuilder all = new StringBuilder("|");
		if (screen != null) for (var c : screen.children()) if (c instanceof SkinButton b) all.append(b.text()).append('|');
		return all.toString();
	}
	/** For the tests: how often a page had to be opened by its command because the mod's own hook failed. */
	public static int testFallbacks;

	/**
	 * Opens the settings page of another Skyblock Progression mod. If that mod's hook fails, its own command opens the same page
	 * (one command for this one click, and it never leaves your game: the mod itself answers it).
	 */
	private static void openOther(net.fabricmc.loader.api.entrypoint.EntrypointContainer<Runnable> other) {
		try { other.getEntrypoint().run(); }
		catch (RuntimeException | LinkageError e) {
			String id = other.getProvider().getMetadata().getId();
			String command = id.equals("skyblock-progression-qol") ? "sbpqol" : id.equals("skyblock-progression-optimizations") ? "sbpopt" : null;
			GuiMod.LOG.warn("[Skyblock Progression GUI] the settings hook of {} failed{}", id, command == null ? "" : ", using /" + command, e);
			var me = net.minecraft.client.Minecraft.getInstance().player;
			if (command != null && me != null) { testFallbacks++; me.connection.sendCommand(command); }
		}
	}

	/** The preview shows the health and mana looks of the same rank together. */
	private Bars.ManaLook manaShown() { return Bars.ManaLook.values()[shown.ordinal()]; }

	private void button(int x, int y, int w, Supplier<String> label, Runnable click, String help) {
		SkinButton b = new SkinButton(x, y, w, 20, label, click);
		b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(help)));
		addRenderableWidget(b);
	}
	private void button(int x, int y, int w, Supplier<String> label, Runnable click) { addRenderableWidget(new SkinButton(x, y, w, 20, label, click)); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		Config c = GuiMod.config();
		if (c.menuBlur && minecraft != null && minecraft.level != null) extractBlurredBackground(g);
		Skin k = Skin.now();
		k.panel(g, left, top, W, H - 14);
		k.plate(g, width / 2 - 60, top - 5, 120);
		int mid = width / 2;
		g.text(font, title, mid - font.width(title) / 2, top - 1, k.ribbonText(), false);
		// The preview slowly loses and regains health, so the fade is easy to see.
		float part = .52f + .48f * (float) Math.cos(System.currentTimeMillis() / 1500.0);
		boolean hearts = c.style.hearts();
		int seg = Bars.fit(c.length, W - 20), bx = mid - Bars.width(seg) / 2, words = hearts ? mid - 81 : bx + 6;
		// the vat empties and fills while the health does the opposite, so both are easy to see
		float manaPart = .5f - .5f * (float) Math.cos(System.currentTimeMillis() / 1500.0);
		if (hearts) Bars.hearts(g, mid - 92, top + 6, shown, part, manaShown(), manaPart);
		else Bars.withVat(g, bx - 2, top + 9, seg, shown, part, c.fadeStart, manaShown(), manaPart);
		// a few words under it, to the left of the glass
		g.text(font, shown.label + " and " + manaShown().label, words, top + 42, k.soft, k.dark);
		g.text(font, Math.round(part * 100) + "% health, " + Math.round(manaPart * 100) + "% mana", words, top + 54, k.soft, k.dark);
		// the open section: a line under its name, and a few words where there is room
		int[] here = tabs()[tab.ordinal()];
		g.fill(here[0] + 4, top + TABS_Y + 19, here[0] + here[1] - 4, top + TABS_Y + 21, k.accent);
		String[] note = note();
		for (int i = 0; i < note.length; i++) center(g, note[i], mid, top + CELLS_Y + 30 + (cells > 1 ? 14 : 0) + i * 11, k.soft, k.dark);
	}

	private void center(GuiGraphicsExtractor g, String t, int x, int y, int color, boolean shadow) { g.text(font, t, x - font.width(t) / 2, y, color, shadow); }

	/** The screen to go back to when this one closes (Mod Menu's list), or none. */
	public net.minecraft.client.gui.screens.Screen back;

	@Override public void onClose() { GuiMod.config().save(); if (back != null) minecraft.gui.setScreen(back); else super.onClose(); }
	@Override public boolean isPauseScreen() { return false; }
}
