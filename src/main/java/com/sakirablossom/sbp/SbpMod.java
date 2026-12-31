package com.sakirablossom.sbp;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;

/**
 * Skyblock Progression mod: ticks steps on skyblockprogression.com while you play Hypixel SkyBlock Ironman.
 *
 * It only reads what the game shows you (chat lines, the sidebar, the tab list, menus you open yourself).
 * It never clicks, moves, sends chat or commands, or plays for you. It only sends step IDs to the website.
 */
public final class SbpMod implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("skyblock-progression");
	public static final String VERSION = FabricLoader.getInstance().getModContainer("skyblock-progression")
		.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");

	private static Store store;
	private static Rules rules;

	// What we know right now (not saved)
	private static boolean onHypixel, onSkyblock, ironmanSeen;
	private static String profileId = "", cute = "";
	private static int tick = 0;
	private static boolean inFlight = false, idHint = false;
	private static int skyblockSeconds = 0;
	private static long nextSendAt = 0;
	private static final Set<String> unlinkedTold = new HashSet<>();
	private static final Set<String> seenUnknown = new HashSet<>();

	// A slayer quest and a dungeon floor, as the sidebar showed them last
	private static String questBoss = "", floorNow = "";
	private static int questTier = 0;
	private static long questSeen = 0, floorSeen = 0;
	private static boolean levelLineNext = false;

	// Sign-in in progress
	private static String loginRequest = "", loginSecret = "";
	private static long loginUntil = 0, loginNextPoll = 0;
	private static boolean loginPolling = false;

	@Override
	public void onInitializeClient() {
		store = Store.load();
		rules = Rules.load();
		Game.trackScreens();

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			try { onChat(message.getString()); } catch (Throwable t) { once("chat", t); }
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			try { onTick(mc); } catch (Throwable t) { once("tick", t); }
		});
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> { profileId = ""; cute = ""; ironmanSeen = false; skyblockSeconds = 0; questTier = 0; floorNow = ""; levelLineNext = false; });
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> { onSkyblock = false; profileId = ""; cute = ""; store.saveIfDirty(); });
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> store.saveIfDirty());

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> dispatcher.register(
			ClientCommands.literal("sbp")
				.executes(c -> { status(); return Command.SINGLE_SUCCESS; })
				.then(ClientCommands.literal("login").executes(c -> { login(); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("logout").executes(c -> { logout(); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("debug").executes(c -> {
					store.debug = !store.debug; store.markDirty();
					say(text("Debug messages " + (store.debug ? "on: the mod tells you everything it recognizes." : "off."), ChatFormatting.GRAY));
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("resend").executes(c -> { resend(); return Command.SINGLE_SUCCESS; }))
				.then(ClientCommands.literal("reset").executes(c -> { askReset(); return Command.SINGLE_SUCCESS; })
					.then(ClientCommands.literal("yes").executes(c -> { reset(); return Command.SINGLE_SUCCESS; }))
					.then(ClientCommands.literal("undo").executes(c -> { undoReset(); return Command.SINGLE_SUCCESS; })))
				.then(ClientCommands.literal("sidebar").executes(c -> { showSidebar(); return Command.SINGLE_SUCCESS; }))
		));
		LOG.info("[Skyblock Progression] mod {} ready", VERSION);
	}

	// ---------------------------------------------------------------- game reading
	private static void onTick(Minecraft mc) {
		tick++;
		if (loginPolling) pollLogin();
		if (mc.player == null || mc.level == null) return;

		if (tick % 20 == 0) {                                   // once a second: where are we?
			onHypixel = Game.onHypixel(mc);
			List<String> side = onHypixel ? Game.sidebar(mc) : List.of();
			onSkyblock = !side.isEmpty() && side.get(0).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
			if (onSkyblock) {
				String tab = Game.tabProfileLine(mc);
				if (side.stream().anyMatch(s -> s.contains(Game.IRONMAN)) || tab.contains(Game.IRONMAN)) ironmanSeen = true;
				if (!tab.isEmpty()) {
					String name = tab.substring(9).replace(Game.IRONMAN, "").replaceAll("[^A-Za-z0-9 ]", "").trim();
					if (!name.isEmpty() && !name.equalsIgnoreCase(cute)) {
						cute = name;
						String known = store.cuteToId.get(me(mc)[0] + "|" + cute.toLowerCase(Locale.ROOT));
						if (known != null && !known.equals(profileId)) switchProfile(known);
					}
				}
				if (!profileId.isEmpty()) { markProfile(mc); checkLeftIsland(side); readSidebar(side); }
				else if (++skyblockSeconds == 20 && !idHint) {
					idHint = true;
					say(text("Type ", ChatFormatting.WHITE).append(text("/profileid", ChatFormatting.AQUA)).append(text(" once so the mod learns which SkyBlock profile this is.", ChatFormatting.WHITE)));
				}
				if (!store.greeted && store.token.isEmpty() && current() != null && current().ironman) {      // once ever, and never needed: everything works without an account
					store.greeted = true; store.markDirty();
					say(text("Ready! Your steps are ticked while you play" + (FabricLoader.getInstance().isModLoaded("skyblock-progression-chart") ? ", in the quest book" : " and kept on this PC") + ". You don't need an account. If you also want the ticks on your chart on the website: ", ChatFormatting.WHITE)
						.append(button("[Sign in]", "/sbp login", "Optional. Gives you a link to skyblockprogression.com")));
				}
			}
		}
		if (!onSkyblock || profileId.isEmpty()) return;

		if (tick % 10 == 5) readMenu(mc);                        // menus you have open
		if (tick % 40 == 15) readTab(mc);                        // the player list: your dungeon class, your minions, where you are
		if (tick % 60 == 50) readItems(Game.inventoryNames(mc), "inventory");
		if (tick % 40 == 0) store.saveIfDirty();
		if (tick % 100 == 0) maybeSend();
	}

	private static void onChat(String raw) {
		Minecraft mc = Minecraft.getInstance();
		for (String line : Game.strip(raw).split("\n")) {
			Matcher m = Parse.PROFILE_MSG.matcher(line.trim());
			if (m.matches()) {
				cute = m.group(1);
				ironmanSeen = m.group(2).toLowerCase(Locale.ROOT).contains("ironman") || m.group(2).contains(Game.IRONMAN);
				continue;
			}
			m = Parse.PROFILE_ID.matcher(line.trim());
			if (m.matches()) {
				switchProfile(m.group(1).replace("-", "").toLowerCase(Locale.ROOT));
				markProfile(mc);
				continue;
			}
			if (profileId.isEmpty()) continue;
			Object[] s = Parse.skillLevelUp(line);
			if (s != null) { setSkill((String) s[0], (Integer) s[1], "chat"); continue; }
			Object[] c = Parse.collectionLevelUp(line);
			if (c != null) { setColl((String) c[0], (Integer) c[1], "chat"); continue; }
			readEvents(line);
		}
	}

	private static void switchProfile(String id) {
		if (id.equals(profileId)) return;
		profileId = id;
		Store.Profile p = store.profile(id);
		if (!p.cute.isEmpty() && cute.isEmpty()) cute = p.cute;
		recheck(p, "levels already known");
		if (store.debug) say(text("Profile " + (cute.isEmpty() ? id : cute) + (p.ironman ? " (Ironman)" : ""), ChatFormatting.GRAY));
	}

	/** Remembers name, owner and Ironman status of the current profile. */
	private static void markProfile(Minecraft mc) {
		Store.Profile p = store.profile(profileId);
		String[] who = me(mc);
		boolean change = false;
		if (!cute.isEmpty() && !cute.equals(p.cute)) { p.cute = cute; change = true; }
		if (!who[0].equals(p.mcUuid) || !who[1].equals(p.mcName)) { p.mcUuid = who[0]; p.mcName = who[1]; change = true; }
		String now = p.cute.isEmpty() ? "Profile" : p.cute;                       // the same name the quest book uses
		if (!now.equals(store.playing)) { store.playing = now; change = true; }
		if (ironmanSeen && !p.ironman) { p.ironman = true; change = true; recheck(p, "ironman"); }
		if (!cute.isEmpty()) {
			String key = who[0] + "|" + cute.toLowerCase(Locale.ROOT);
			if (!profileId.equals(store.cuteToId.get(key))) { store.cuteToId.put(key, profileId); change = true; }
		}
		if (change) store.markDirty();
	}

	/** Location icons Hypixel puts in front of the area line: the old "⏣" and the newer custom font icons. */
	private static final String AREA_ICONS = "\u23E3\uE067\uE020";
	private static String areaLine(List<String> side) {
		for (String s : side) for (char c : AREA_ICONS.toCharArray()) if (s.indexOf(c) >= 0) return s.replaceAll("[" + AREA_ICONS + "]", "").trim();
		return "";
	}

	/** The sidebar shows "<icon> <area>". Anywhere other than "Your Island" means the island tutorial is done. */
	private static void checkLeftIsland(List<String> side) {
		Store.Profile p = current();
		if (p == null || rules.leftIsland.isEmpty() || p.sent.containsAll(rules.leftIsland)) return;
		String area = areaLine(side);
		if (area.isEmpty() || area.contains("Your Island")) return;
		queue(p, rules.leftIsland, "left your island: " + area);
	}

	/** /sbp sidebar: shows what the mod reads from the sidebar (for fixing detection problems). */
	private static void showSidebar() {
		List<String> side = Game.sidebar(Minecraft.getInstance());
		if (side.isEmpty()) { say(text("The mod can't read a sidebar right now.", ChatFormatting.YELLOW)); return; }
		say(text("Sidebar as the mod reads it (area: " + (areaLine(side).isEmpty() ? "not found" : areaLine(side)) + "):", ChatFormatting.GRAY));
		for (String s : side) {
			StringBuilder codes = new StringBuilder();
			for (char c : s.toCharArray()) if (c > 0x2000) codes.append(String.format(" U+%04X", (int) c));
			say(text(" " + s + (codes.length() > 0 ? "   [" + codes.toString().trim() + "]" : ""), ChatFormatting.DARK_GRAY));
		}
	}

	private static Store.Profile current() { return profileId.isEmpty() ? null : store.profiles.get(profileId); }

	private static void readMenu(Minecraft mc) {
		Game.Menu menu = Game.openMenu(mc);
		if (menu == null) return;
		String t = menu.title();
		if (t.contains("Skill")) for (String n : menu.names()) { Object[] s = Parse.skillItem(n); if (s != null) setSkill((String) s[0], (Integer) s[1], "Skills menu"); }
		if (t.endsWith("Collections")) for (String n : menu.names()) { Object[] c = Parse.collectionItem(n); if (c != null) setColl((String) c[0], (Integer) c[1], "Collections menu"); }
		if (t.startsWith("SkyBlock Menu")) for (Game.Item it : Game.openItems(mc)) for (String l : it.lore()) { int sb = Parse.menuLevel(l); if (sb > 0) setFact("sblevel", sb, "SkyBlock Menu"); }
		if (Game.isStorage(t)) readItems(menu.names(), t);
		// the Pets menu: every pet you own, its level, and whether it is a mythic one
		if (t.equals("Pets") || t.endsWith(") Pets")) for (Game.Item it : Game.openItems(mc)) {
			Object[] pet = Parse.petItem(it.name());
			if (pet != null) setPet((String) pet[0], (Integer) pet[1], Parse.mythic(it.lore()), "Pets menu");
		}
	}

	private static void setPet(String gameName, int level, boolean mythic, String where) {
		String key = rules.petKey(gameName);
		if (key == null) return;
		setFact("pet." + key, level, where);
		if (mythic) setFact("petm." + key, 1, where);
	}

	// ---------------------------------------------------------------- slayers, dungeons, level, minions, places
	/** The sidebar names your slayer quest ("Revenant Horror IV") and your dungeon floor ("The Catacombs (F3)"). */
	private static void readSidebar(List<String> side) {
		long now = System.currentTimeMillis();
		for (String line : side) {
			Object[] q = Parse.slayerQuest(line);
			if (q != null) { questBoss = (String) q[0]; questTier = (Integer) q[1]; questSeen = now; continue; }
			String f = Parse.floor(line);
			if (!f.isEmpty()) { floorNow = f; floorSeen = now; setFact("dungeon.entered", 1, "in The Catacombs"); }
		}
	}

	private static void readTab(Minecraft mc) {
		String name = me(mc)[1];
		for (String line : Game.tabLines(mc)) {
			int sb = Parse.tabLevel(line, name);
			if (sb > 0) setFact("sblevel", sb, "player list");
			Object[] cl = Parse.classLine(line, name);
			if (cl != null) { setFact("class." + cl[0], (Integer) cl[1], "player list"); setFact("dungeon.class", 1, "player list"); continue; }
			Object[] mi = Parse.minionTab(line);
			if (mi != null) { setMinion((String) mi[0], (Integer) mi[1], "minions on your island"); continue; }
			String area = Parse.area(line);
			if (!area.isEmpty()) setFact("area." + area.toLowerCase(Locale.ROOT), 1, "player list");
		}
	}

	/** Chat lines of the game itself (each must be the whole line, so nobody can fake them by typing). */
	private static void readEvents(String line) {
		long now = System.currentTimeMillis();
		String ev = Parse.slayerEvent(line);
		if (ev.equals("started")) setFact("slayer.started", 1, "chat");
		if (ev.equals("slain") && questTier > 0 && now - questSeen < 15 * 60000L) setFact("slayer." + questBoss + ".tier", questTier, "slayer boss slain");
		Object[] sl = Parse.slayerLevel(line);
		if (sl != null) setFact("slayer." + sl[0] + ".level", (Integer) sl[1], "chat");
		int floor = Parse.floorCleared(line);
		if (floor > 0) {
			// master mode only opens after Floor 7, and every floor only after the one before it
			if (floorNow.startsWith("M") && now - floorSeen < 120000L) { setFact("dungeon.master", floor, "run finished"); setFact("dungeon.floor", 7, "run finished"); }
			else setFact("dungeon.floor", floor, "run finished");
		}
		if (levelLineNext && !line.isBlank()) {
			levelLineNext = false;
			int lvl = Parse.skyblockLevel(line);
			if (lvl > 0) setFact("sblevel", lvl, "chat");
		}
		if (line.trim().equals("SKYBLOCK LEVEL UP")) levelLineNext = true;
	}

	private static void setFact(String key, int value, String where) {
		Store.Profile p = current();
		if (p == null || p.facts.getOrDefault(key, 0) >= value) return;
		p.facts.put(key, value);
		if (store.debug) say(text("Saw (" + where + "): " + key + " " + value, ChatFormatting.DARK_GRAY));
		store.markDirty();
		recheck(p, where + ": " + key + " " + value);
	}

	private static void setMinion(String gameName, int tier, String where) {
		String key = rules.minionKey(gameName);
		if (key != null) setFact("min." + key, Math.min(tier, rules.minionMax(key)), where);
	}

	private static void setSkill(String skill, int lvl, String where) {
		Store.Profile p = current();
		if (p == null || p.skills.getOrDefault(skill, -1) >= lvl) return;
		p.skills.put(skill, lvl);
		if (store.debug) say(text("Saw (" + where + "): " + skill + " " + lvl, ChatFormatting.DARK_GRAY));
		store.markDirty();
		recheck(p, where + ": " + skill + " " + lvl);
	}

	private static void setColl(String gameName, int tier, String where) {
		Store.Profile p = current();
		String key = rules.collectionKey(gameName);
		if (p == null) return;
		if (key == null) { if (store.debug && seenUnknown.add(gameName)) say(text("Saw (" + where + "): " + gameName + " " + tier + " (not a collection on the site)", ChatFormatting.DARK_GRAY)); return; }
		if (p.colls.getOrDefault(key, -1) >= tier) return;
		p.colls.put(key, tier);
		if (store.debug) say(text("Saw (" + where + "): " + gameName + " " + tier, ChatFormatting.DARK_GRAY));
		store.markDirty();
		recheck(p, where + ": " + gameName + " " + tier);
	}

	private static void readItems(List<String> names, String where) {
		Store.Profile p = current();
		if (p == null) return;
		List<String> ids = new ArrayList<>();
		for (String n : names) {
			ids.addAll(rules.itemSteps(n));
			Object[] pet = Parse.petItem(n);                      // a pet kept as an item is yours too
			if (pet != null) setPet((String) pet[0], (Integer) pet[1], false, where);
			Object[] mi = Parse.minionItem(n);                    // a minion you hold was crafted on this profile
			if (mi != null) setMinion((String) mi[0], (Integer) mi[1], where);
		}
		if (!ids.isEmpty()) queue(p, ids, where);
	}

	/** Re-evaluate skill/collection rules after a new fact. */
	private static void recheck(Store.Profile p, String why) { queue(p, rules.fromFacts(p), why); }

	private static void queue(Store.Profile p, Iterable<String> ids, String why) {
		List<String> added = new ArrayList<>();
		for (String id : ids) if (!p.sent.contains(id) && p.queue.add(id)) added.add(id);
		if (added.isEmpty()) return;
		store.markDirty();
		if (store.debug) say(text("Recognized (" + why + "): " + String.join(", ", added), ChatFormatting.GRAY));
		if (nextSendAt == 0 || nextSendAt > System.currentTimeMillis() + 5000) nextSendAt = System.currentTimeMillis() + 3000;
	}

	// ---------------------------------------------------------------- sending ticks
	private static void maybeSend() {
		Store.Profile p = current();
		if (p == null || !p.ironman || p.queue.isEmpty() || store.token.isEmpty() || inFlight) return;
		if (System.currentTimeMillis() < nextSendAt || p.mcUuid.isEmpty()) return;
		final String id = profileId;
		List<String> batch = new ArrayList<>(p.queue).subList(0, Math.min(250, p.queue.size()));
		inFlight = true;
		Api.ticks(store.token, p.mcUuid, p.mcName, id, p.cute, batch).thenAccept(r -> Minecraft.getInstance().execute(() -> {
			inFlight = false;
			Store.Profile q = store.profiles.get(id);
			if (q == null) return;
			if (r.status() == 401) { signedOut(); return; }
			if (!r.ok()) { nextSendAt = System.currentTimeMillis() + (r.status() == 429 ? 60000 : 30000); return; }
			switch (r.str("status")) {
				case "saved" -> {
					batch.forEach(q.queue::remove);
					q.sent.addAll(batch);
					store.markDirty();
					int n = r.num("added");
					if (n > 0) say(text("Ticked " + n + " step" + (n == 1 ? "" : "s") + " on your chart.", ChatFormatting.GREEN));
					nextSendAt = q.queue.isEmpty() ? 0 : System.currentTimeMillis() + 2000;
				}
				case "unlinked" -> {
					nextSendAt = System.currentTimeMillis() + 60000;
					if (unlinkedTold.add(id)) say(text("New profile " + (q.cute.isEmpty() ? "" : q.cute + " ") + "found! Pick a chart for it in your ", ChatFormatting.WHITE)
						.append(link("Inbox on the website", Api.SITE)).append(text(". Your ticks wait until then.", ChatFormatting.WHITE)));
				}
				default -> nextSendAt = System.currentTimeMillis() + 30000;
			}
		}));
	}

	/** Sends everything again (e.g. after the player cleared a chart on the website). */
	private static void resend() {
		Store.Profile p = current();
		if (p == null) { say(text("Join SkyBlock first, so the mod knows your profile.", ChatFormatting.YELLOW)); return; }
		if (store.token.isEmpty()) { say(text("You're not signed in, so there is nothing to send. Your steps are kept on this PC.", ChatFormatting.GRAY)); return; }
		p.queue.addAll(p.sent);
		p.sent.clear();
		store.markDirty();
		nextSendAt = System.currentTimeMillis();
		say(text("Sending all " + p.queue.size() + " known steps again.", ChatFormatting.GRAY));
	}

	// ---------------------------------------------------------------- sign in with browser
	private static void login() {
		Minecraft mc = Minecraft.getInstance();
		if (loginPolling) { say(text("Sign-in is already waiting for you in the browser.", ChatFormatting.YELLOW)); return; }
		String[] who = me(mc);
		if (who[0].isEmpty()) { say(text("Join a world or server first.", ChatFormatting.YELLOW)); return; }
		Api.start(who[0], who[1]).thenAccept(r -> mc.execute(() -> {
			if (!r.ok()) { say(text(r.status() == 0 ? "Couldn't reach skyblockprogression.com. Check your internet and try again." : "The website said no: " + r.str("message"), ChatFormatting.RED)); return; }
			loginRequest = r.str("request"); loginSecret = r.str("secret");
			loginUntil = System.currentTimeMillis() + Math.max(60, r.num("expires_in")) * 1000L;
			loginNextPoll = System.currentTimeMillis() + 3000;
			loginPolling = true;
			String url = r.str("url");
			say(text("Click ", ChatFormatting.WHITE).append(link("[Open skyblockprogression.com]", url))
				.append(text(", then click ", ChatFormatting.WHITE)).append(text("Allow", ChatFormatting.GREEN)).append(text(" in your browser. The link works for 10 minutes.", ChatFormatting.WHITE)));
		}));
	}

	private static void pollLogin() {
		long now = System.currentTimeMillis();
		if (now < loginNextPoll) return;
		if (now > loginUntil) { loginPolling = false; say(text("Sign-in timed out. Type /sbp login to try again.", ChatFormatting.YELLOW)); return; }
		loginNextPoll = Long.MAX_VALUE;   // one request at a time
		Api.finish(loginRequest, loginSecret).thenAccept(r -> Minecraft.getInstance().execute(() -> {
			if (!loginPolling) return;
			String st = r.ok() ? r.str("status") : "";
			if ("done".equals(st) && r.str("token").startsWith("sbp_")) {
				loginPolling = false;
				store.token = r.str("token"); store.signedInAs = r.str("mc_name"); store.markDirty(); store.saveIfDirty();
				unlinkedTold.clear();
				say(text("Signed in! The mod now ticks steps on your chart while you play.", ChatFormatting.GREEN));
				nextSendAt = System.currentTimeMillis();
			} else if ("gone".equals(st)) {
				loginPolling = false;
				say(text("That sign-in ran out. Type /sbp login to try again.", ChatFormatting.YELLOW));
			} else {
				loginNextPoll = System.currentTimeMillis() + (r.status() == 429 ? 15000 : 3000);
			}
		}));
	}

	private static void logout() {
		if (store.token.isEmpty()) { say(text("You're not signed in.", ChatFormatting.GRAY)); return; }
		Api.signout(store.token);
		store.token = ""; store.signedInAs = ""; store.markDirty(); store.saveIfDirty();
		say(text("Signed out on this PC. Your ticks on the website stay.", ChatFormatting.GRAY));
	}

	private static void signedOut() {
		store.token = ""; store.markDirty();
		say(text("This PC was unlinked on the website. ", ChatFormatting.YELLOW).append(button("[Sign in again]", "/sbp login", "Gives you a link to skyblockprogression.com")));
	}

	private static void status() {
		Store.Profile p = current();
		say(text("Skyblock Progression mod " + VERSION, ChatFormatting.AQUA));
		say(store.token.isEmpty() ? text(" No account needed: your steps are kept on this PC. Want them on the website too? ", ChatFormatting.GREEN).append(button("[Sign in]", "/sbp login", "Optional. Gives you a link to skyblockprogression.com"))
			: text(" Signed in" + (store.signedInAs.isEmpty() ? "" : " (Minecraft account " + store.signedInAs + ")") + ". ", ChatFormatting.GREEN).append(button("[Sign out]", "/sbp logout", "Stop ticking from this PC")));
		if (!onSkyblock) { say(text(" Not on Hypixel SkyBlock right now.", ChatFormatting.GRAY)); return; }
		if (p == null) { say(text(" Profile not recognized yet. Type /profileid once so the mod learns it.", ChatFormatting.YELLOW)); return; }
		say(text(" Profile: " + (p.cute.isEmpty() ? "?" : p.cute) + (p.ironman ? " (Ironman)" : " (not Ironman: nothing is sent to the website)"), p.ironman ? ChatFormatting.WHITE : ChatFormatting.YELLOW));
		say(text((store.token.isEmpty() ? " Steps found: " + (p.queue.size() + p.sent.size()) : " Waiting to send: " + p.queue.size() + " · Sent: " + p.sent.size()) + " · Skills known: " + p.skills.size() + " · Collections known: " + p.colls.size(), ChatFormatting.GRAY));
		say(text(" Slayers, dungeons, minions and places known: " + p.facts.size(), ChatFormatting.GRAY));
		if (!p.ironman) say(text(" Only Ironman profiles get ticks for now.", ChatFormatting.YELLOW));
		say(text(p.colls.isEmpty() ? " Tip: in Collections, open every page once (Farming, Mining, Combat and so on). Your tiers are only shown there. Do the same with Skills and your Accessory Bag."
			: " Tip: open your Skills menu, every page in Collections and your Accessory Bag once, so the mod can read them.", ChatFormatting.GRAY));
	}

	// ---------------------------------------------------------------- start over
	private static boolean noProfile() {
		if (current() != null) return false;
		say(text("Join SkyBlock first, so the mod knows your profile. If you are on it already, type /profileid once.", ChatFormatting.YELLOW));
		return true;
	}
	private static String book() { return FabricLoader.getInstance().isModLoaded("skyblock-progression-chart") ? " and your ticks in the quest book" : ""; }

	/** /sbp reset: asks first. */
	private static void askReset() {
		if (noProfile()) return;
		Store.Profile p = current();
		say(text("Start " + (p.cute.isEmpty() ? "this profile" : p.cute) + " over? Everything the mod found (" + (p.queue.size() + p.sent.size()) + " steps)" + book() + " go back to zero. ", ChatFormatting.WHITE)
			.append(button("[Yes, start over]", "/sbp reset yes", "You can undo it with /sbp reset undo")));
		say(text(" You can undo it. Nothing changes in SkyBlock itself, and your chart on the website stays as it is. The mod ticks what it sees again while you play.", ChatFormatting.GRAY));
		if (p.before != null) say(text(" You started over before. ", ChatFormatting.GRAY).append(button("[Bring my old progress back]", "/sbp reset undo", "Adds back what you had before you started over")));
	}
	private static void reset() {
		if (noProfile()) return;
		current().startOver();
		nextSendAt = 0;
		store.markDirty(); store.saveIfDirty();
		say(text("Your chart starts from zero. ", ChatFormatting.GREEN).append(button("[Undo]", "/sbp reset undo", "Brings your old progress back")));
	}
	private static void undoReset() {
		if (noProfile()) return;
		if (!current().undo()) { say(text("There is nothing to bring back: you did not start this profile over.", ChatFormatting.YELLOW)); return; }
		if (!current().queue.isEmpty()) nextSendAt = System.currentTimeMillis() + 3000;
		store.markDirty(); store.saveIfDirty();
		say(text("Your old progress is back, with everything you found since then.", ChatFormatting.GREEN));
	}

	// ---------------------------------------------------------------- helpers
	/** Your Minecraft name and ID, read from your player in the world (never from the login session). */
	private static String[] me(Minecraft mc) {
		try {
			if (mc.player == null) return new String[]{"", ""};
			return new String[]{mc.player.getUUID().toString().replace("-", "").toLowerCase(Locale.ROOT), mc.player.getName().getString()};
		} catch (Throwable t) { once("player", t); return new String[]{"", ""}; }
	}

	private static final Set<String> told = new HashSet<>();
	/** Logs a problem once per part, so a game update that breaks one part doesn't spam the log. */
	public static void once(String part, Throwable t) { if (told.add(part)) LOG.warn("[Skyblock Progression] '{}' doesn't work on this game version", part, t); }

	// ---------- for the tests ----------
	public static void testOn(boolean on) { Game.pretend = on ? List.of("SKYBLOCK", "\u2672 Ironman") : null; }
	public static void testChat(String line) { onChat(line); }
	/** Your own line in the player list; %s is your name. */
	public static void testTab(String... lines) { String me = me(Minecraft.getInstance())[1]; Game.pretendTab = java.util.Arrays.stream(lines).map(l -> l.replace("%s", me)).toList(); }
	public static String testKnown() { Store.Profile p = current(); return p == null ? "no profile" : (p.ironman ? "ironman" : "normal") + " skills " + new java.util.TreeMap<>(p.skills) + " collections " + new java.util.TreeMap<>(p.colls) + " facts " + new java.util.TreeMap<>(p.facts); }
	public static void testStatus() { status(); }
	public static void testReset(String what) { switch (what) { case "yes" -> reset(); case "undo" -> undoReset(); default -> askReset(); } }

	private static MutableComponent text(String s, ChatFormatting color) { return Component.literal(s).withStyle(color); }
	private static MutableComponent button(String label, String command, String hover) {
		return Component.literal(label).withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent.RunCommand(command)).withHoverEvent(new HoverEvent.ShowText(Component.literal(hover))));
	}
	private static MutableComponent link(String label, String url) {
		return Component.literal(label).withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
			.withClickEvent(new ClickEvent.OpenUrl(URI.create(url))).withHoverEvent(new HoverEvent.ShowText(Component.literal(url))));
	}
	private static void say(Component msg) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		try { mc.player.sendSystemMessage(Component.literal("[SBP] ").withStyle(ChatFormatting.DARK_AQUA).append(msg)); }
		catch (Throwable t) { once("chat output", t); }
	}
}
