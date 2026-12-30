package com.sakirablossom.sbpqol;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** /sbpqol: every part of the mod with a button to switch it, in sections. Hover a button to read what it does. */
public final class QolScreen extends Page {
	private static final double[] TIMES = {2, 3, 4, 6, 8, 10};
	private static final String[] TABS = {"General", "Chat", "Tidy", "Shortcuts", "HUD"};
	/** The open section. Kept while the game runs, so the page comes back where you left it. For the tests it can be set. */
	public static int tab;

	public QolScreen() { super("Skyblock Progression QOL"); }

	@Override String[] tabs() { return TABS; }
	@Override int tab() { return tab = Math.clamp(tab, 0, TABS.length - 1); }
	@Override void pick(int t) { tab = t; }
	@Override int rows() { return 4; }
	/** One height for every section, so the page never changes its size and Done always stays in the same place. */
	@Override int bodyHigh() { return Math.max(super.bodyHigh(), 34 + Shortcuts.COMMANDS * 19); }

	@Override
	void build() {
		Config c = QolMod.config();
		switch (tab()) {
			case 0 -> {
				cell(() -> "Zoom: " + (c.zoom ? "On" : "Off"), () -> c.zoom = !c.zoom, "Hold the zoom key (" + Zoom.key.getTranslatedKeyMessage().getString() + ", change it in Options > Controls) and the world comes closer. The mouse wheel brings it closer still or lets it go back.");
				cell(() -> "Zooms in: " + (c.zoomTimes % 1 < .05 ? String.valueOf((int) c.zoomTimes) : String.format(java.util.Locale.ROOT, "%.1f", c.zoomTimes)) + "x", () -> { int i = 0; for (int k = 0; k < TIMES.length; k++) if (TIMES[k] <= c.zoomTimes) i = k; c.zoomTimes = TIMES[(i + 1) % TIMES.length]; }, "How much closer things are the moment you press the zoom key. With Remember scroll on, what you scroll to is kept here for the next time.");
				cell(() -> "Remember scroll: " + (c.zoomKeeps ? "On" : "Off"), () -> c.zoomKeeps = !c.zoomKeeps, "On: the next zoom is as close as you scrolled the last one. Off: every zoom starts the same, at the number beside Zooms in. You can still scroll while you zoom; it just is not remembered.");
				cell(() -> "Levels on slots: " + (c.slotLevels ? "On" : "Off"), () -> c.slotLevels = !c.slotLevels, "In menus, in SkyBlock: a small number on everything that has a level in its name. A pet shows its level, a minion its tier, a skill or collection its level, a potion and an enchanted book theirs.");
				cell(() -> "Full brightness: " + (c.bright ? "On" : "Off"), () -> c.bright = !c.bright, "Dark places are lit as if you had drunk a Night Vision potion. Only the light of your picture changes. Hypixel lists brightness changes as allowed.");
				cell(() -> "Wiki key: " + (c.wiki ? "On" : "Off"), () -> c.wiki = !c.wiki, "In menus, in SkyBlock: point at an item and press " + Wiki.key.getTranslatedKeyMessage().getString() + " (change it in Options > Controls). A link to the item in the SkyBlock wiki appears in your chat. The mod never opens your browser by itself: you click the link.");
				cell(() -> "Item locks: " + (c.locks ? "On" : "Off") + (c.locked.isEmpty() ? "" : " (" + c.locked.size() + ")"), () -> c.locks = !c.locks, "In menus, in SkyBlock: point at an item and press " + Locks.key.getTranslatedKeyMessage().getString() + " (change it in Options > Controls). It gets a small padlock. A locked item cannot be dropped, thrown out of a menu, sold to an NPC, salvaged, traded, auctioned or left in a dungeon chest. Press the key on it again to unlock, or type /sbpqol unlock to take every lock off. A lock only stops your own click; the mod never clicks. In dungeons the drop key stays free, because Hypixel uses it for class abilities.");
				cell(() -> "Prices: " + (c.prices ? "On" : "Off"), () -> c.prices = !c.prices, "In SkyBlock: under an item's text you see what it costs at the Bazaar (buy and sell at once) and what an NPC pays for it. An item the Bazaar doesn't have shows the lowest Buy It Now price of the Auction House. All of it comes from Hypixel's own public lists and is loaded while you look at items: the Bazaar at most every five minutes, the auction prices once an hour from a small list this mod's GitHub page makes of Hypixel's big one.");
				cell(() -> "Chest profit: " + (c.chestProfit ? "On" : "Off"), () -> c.chestProfit = !c.chestProfit, "The reward chests after a dungeon boss: what is inside is worth, minus what the chest costs. Looking inside is free: open a chest once, its menu shows the profit, and then it also stands over the chest. The best one so far gets a crown. The prices are the same as under the items.");
				cell(() -> "Cursor: " + (c.cursor ? "Stays" : "To the middle"), () -> c.cursor = !c.cursor, "Stays: when you click through menus, the cursor stays where it is when one menu closes and the next one opens. To the middle: the game puts it in the middle of the window each time.");
				cell(() -> "Bag click: " + (c.accessoryClick ? "On" : "Off"), () -> c.accessoryClick = !c.accessoryClick, "In SkyBlock: press the mouse wheel on an item in your inventory and its bag opens: accessories, arrows, potions, bait, sacks and what goes into them. Without the Cookie Buff, Hypixel only opens Your Bags, and the right bag gets the frame there. A bright frame shows what to shift-click. The mod only opens the bag; it never clicks for you.");
				cell(() -> "Obtained date: " + (c.obtained ? "On" : "Off"), () -> c.obtained = !c.obtained, "In SkyBlock: under an item's text you see the day it was made, from the item's own data.");
			}
			case 1 -> {
				cell(() -> "Chat buttons: " + (c.chatButtons ? "On" : "Off"), () -> { c.chatButtons = !c.chatButtons; ChatSwitch.reset(); }, "All, Party and Co-op over the chat box, on Hypixel. Click one and what you type goes to that chat until you click another. Your message is sent with Hypixel's own /pc or /cc in front; nothing is sent when you only click.");
				cell(() -> "Show and Hide: " + (c.chatView ? "On" : "Off"), () -> { c.chatView = !c.chatView; ChatView.check(); }, "A button beside the chat buttons that picks which chat you READ: All, Party, Co-op, Guild or Private. While one is picked, only its lines show, and a small tag by the chat says so for a few seconds. No line is thrown away: back on All everything is there again. Right click the button to go straight back to All. Beside it, Hide chat takes the whole chat off the screen until you open the chat box; there is a key for it in Options > Controls, too.");
				cell(() -> "Chat keeps: " + c.chatLines + " lines", () -> c.chatLines = c.chatLines >= 2000 ? 100 : c.chatLines >= 1000 ? 2000 : c.chatLines >= 500 ? 1000 : 500, "How far back you can scroll in the chat. The game alone keeps 100 lines.");
				cell(() -> "Repeats: " + (c.chatFold ? "Folded" : "Shown"), () -> c.chatFold = !c.chatFold, "Folded: a line that says exactly what the line before it says is not written again; the one that is there gets a count, like (x3).");
				// with the GUI mod installed this switch sits in its Finders page (H), next to the other helpers
				if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyblock-progression-gui")) cell(() -> "Fetchur's riddle: " + (c.fetchur ? "Answered" : "Off"), () -> c.fetchur = !c.fetchur, QolMod.FETCHUR_HELP);
			}
			case 2 -> {
				for (Tidy.Kind k : Tidy.KINDS.values())
					cell(() -> k.label() + ": " + (Tidy.hidden(k) ? "Hidden" : "Shown"), () -> Tidy.flip(k), "Chat tidy-up, in SkyBlock. " + k.help());
			}
			case 3 -> {
				cell(() -> "Shortcuts: " + (c.shortcuts ? "On" : "Off"), () -> c.shortcuts = !c.shortcuts, "On Hypixel. Short commands: type the short one and the long one goes out in its place. Command keys: press a key you bound in Options > Controls and its command goes out once. Nothing is ever sent without you typing or pressing.");
				int x = left + 12, y = rowsTop() + 34;
				for (int i = 0; i < Shortcuts.COMMANDS; i++) {
					int n = i;
					box(x, y + i * 19, 40, c.shortFrom[i], "/dh", s -> c.shortFrom[n] = s);
					box(x + 44, y + i * 19, 112, c.shortTo[i], "/full command", s -> c.shortTo[n] = s);
				}
				for (int i = 0; i < Shortcuts.KEYS; i++) {
					int n = i;
					box(x + 164 + 30, y + i * 19, 82, c.keyCommand[i], "/command", s -> c.keyCommand[n] = s);
				}
			}
			default -> {
				cell(() -> "Commissions: " + (c.noteCommissions ? "On" : "Off"), () -> c.noteCommissions = !c.noteCommissions, "In the mining islands: your commissions and how far each one is, in a small list. It is the same list Hypixel shows when you hold Tab.");
				cell(() -> "Slayer quest: " + (c.noteSlayer ? "On" : "Off"), () -> c.noteSlayer = !c.noteSlayer, "While a slayer quest runs: the boss and your progress, in the small list. It is what the board at the right edge says. The boss fight is timed, and when Hypixel's chat says a mini-boss has spawned, the list says so for a few seconds, with a ring.");
				cell(() -> "Fishing timer: " + (c.noteFishing ? "On" : "Off"), () -> c.noteFishing = !c.noteFishing, "While your fishing line is out: how long it has been out, in the small list. It turns gold after 20 seconds. When Hypixel shows its !!! over the bobber, the line says so and you hear a short ring. It never reels in for you.");
				cell(() -> "Events: " + (c.noteEvents >= 2 ? "All" : c.noteEvents == 1 ? "Yearly" : "Off"), () -> c.noteEvents = (Math.clamp(c.noteEvents, 0, 2) + 1) % 3, "The SkyBlock calendar in the small list (not in dungeons). Yearly: a line appears an hour before a yearly event (Traveling Zoo, Spooky Festival, Season of Jerry, New Year, Hoppity's Hunt, Harvest Feast, the election) and while it runs. All: Jacob's Contest and the Dark Auction with their countdown as well, and the next two yearly events all the time. It is counted from your computer's clock, the same dates Hypixel's Calendar menu shows. Events that only run under a certain mayor are not in it.");
				cell(() -> "Date and time: " + (c.noteClock ? "On" : "Off"), () -> c.noteClock = !c.noteClock, "A line in the small list with the SkyBlock date and the time of day, like the board at the side shows them. Handy when that board is hidden. It is counted from your computer's clock.");
				cell(() -> "Yaw and pitch: " + (c.noteAngles ? "On" : "Off"), () -> c.noteAngles = !c.noteAngles, "A line with the way you look, as two numbers. Handy to set up a farm. The mouse lock key (Options > Controls) keeps your view still while you farm; the list says Mouse locked while it is on.");
				cell(() -> "List sits: " + (c.notePlace == 1 ? "Top left" : c.notePlace == 2 ? "Right" : "Free side"), () -> c.notePlace = (Math.clamp(c.notePlace, 0, 2) + 1) % 3, "Where the small list is drawn. Free side: at the right edge under your bars when the Skyblock Progression GUI mod is there (in a dungeon at the left edge, so it does not cover the map), in the top left corner without it.");
				cell(() -> "Places from chat: " + (c.spots ? "On" : "Off"), () -> c.spots = !c.spots, "When someone writes a place in the chat as x: 12, y: 80, z: -340, a small pin shows where it is for two minutes, with their name and how far it is. Your own key for it (Options > Controls) writes your place into the chat you talk in, once per press.");
			}
		}
	}

	@Override
	protected void extras(GuiGraphicsExtractor g) {
		if (tab() != 3) return;
		int x = left + 12, y = rowsTop() + 34;
		words(g, "Short", x, y - 10);
		words(g, "What goes out", x + 44, y - 10);
		words(g, "Command keys", x + 164, y - 10);
		for (int i = 0; i < Shortcuts.KEYS; i++) words(g, "Key " + (i + 1), x + 164, y + i * 19 + 5);
		words(g, "Bind the keys in", x + 164, y + Shortcuts.KEYS * 19 + 4);
		words(g, "Options > Controls.", x + 164, y + Shortcuts.KEYS * 19 + 14);
	}

	@Override
	public void removed() { QolMod.config().save(); super.removed(); }
}
