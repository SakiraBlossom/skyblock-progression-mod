// Builds src/main/resources/sbp-rules.json from the website's tree-data.js.
//   node tools/make-rules.js path/to/tree-data.js
// The skill and collection thresholds match the website's Hypixel Sync (tracker.js), so both tick the same steps.
const fs = require("fs"), vm = require("vm"), path = require("path");
const src = process.argv[2];
if (!src) { console.error("usage: node tools/make-rules.js path/to/tree-data.js"); process.exit(1); }
const c = {}; c.window = c; vm.createContext(c);
vm.runInContext(fs.readFileSync(src, "utf8") + ";this.N=NODES;this.C=COLLECTION_LIST;this.M=MINION_LIST;", c);
const slug = s => s.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "").slice(0, 60);
const known = new Set(), titleOf = {};
for (const n of c.N) for (const s of n.it || []) { if (s[0] === "#") continue; const [t, , k] = s.split("|"); const id = n.id + ":" + (k || slug(t)); known.add(id); titleOf[id] = t; }
for (const x of c.C) known.add("col:" + x[0]);
const need = ids => { for (const id of ids) if (!known.has(id)) throw new Error("unknown step id " + id); return ids; };

const skills = [
  ["combat", 15, ["hub:combat-15"]], ["mining", 15, ["hub:mining-15"]], ["farming", 15, ["hub:farming-15"]], ["foraging", 12, ["hub:foraging-12"]],
  ["farming", 50, ["f6:farming-50"]], ["farming", 60, ["f6:farming-60", "z1:farming"]],
  ["mining", 20, ["m1:mining-20"]], ["mining", 50, ["m5:mining-50"]], ["mining", 60, ["m5:mining-60", "z1:mining"]],
  ["fishing", 25, ["w1:fishing-25"]], ["fishing", 50, ["w1:fishing-50", "z1:fishing"]],
  ["combat", 60, ["z1:combat"]], ["enchanting", 60, ["z1:enchanting"]], ["alchemy", 50, ["z1:alchemy"]], ["taming", 60, ["z1:taming"]],
  ["carpentry", 50, ["z1:carpentry"]], ["runecrafting", 25, ["z1:runecrafting"]], ["social", 25, ["z1:social"]]
].map(([skill, min, ids]) => ({ skill, min, ids: need(ids) }));
const skillAvg = [{ min: 15, ids: need(["hub:skill-average-15"]) }, { min: 20, ids: need(["hub:skill-average-20"]) }];

const collections = c.C.map(x => ({ key: x[0], name: x[1], cat: x[2], max: x[3] }));
const collRules = [];
for (const x of c.C) collRules.push({ key: x[0], min: x[3], ids: need(["col:" + x[0]]) });
for (const [k, id] of [["cobble", "start:unlock-cobblestone-collection-i"], ["wheat", "start:unlock-wheat-collection-i"], ["oak", "start:unlock-oak-wood-collection-i"], ["coal", "start:unlock-coal-collection-i"]]) {
  if (!c.C.some(x => x[0] === k)) throw new Error("no collection " + k);
  collRules.push({ key: k, min: 1, ids: need([id]) });
}
const collAll = [{ cat: "Farming", ids: need(["f6:every-farming-collection-maxed"]) }, { cat: "Mining", ids: need(["m5:every-mining-collection-maxed"]) }, { cat: "", ids: need(["z3:every-collection-maxed"]) }];

// Accessories: the step title is the item's name. Owning a higher tier of a line (Ring, Artifact, Relic) also proves the lower ones.
const items = {}, TIERS = ["Talisman", "Ring", "Artifact", "Relic"];
for (const n of c.N) {
  if (n.b !== "acc") continue;
  const here = n.items ? null : (n.it || []).filter(s => s[0] !== "#").map(s => { const [t, , k] = s.split("|"); return { t, id: n.id + ":" + (k || slug(t)) }; });
  for (const { t, id } of here) {
    const key = t.toLowerCase();
    (items[key] = items[key] || []).push(id);
    const m = t.match(/^(.*) (Talisman|Ring|Artifact|Relic)$/);
    if (m) for (const lower of TIERS.slice(0, TIERS.indexOf(m[2]))) {
      const lo = here.find(x => x.t === m[1] + " " + lower);
      if (lo && !items[key].includes(lo.id)) items[key].push(lo.id);
    }
  }
}
// Facts with a number: slayer tiers and levels, dungeon floors and classes, SkyBlock level, places you have been.
// The IDs are the ones the website's Hypixel Sync ticks (tracker.js), plus the matching end goals.
const facts = [], F = (key, min, ids) => facts.push({ key, min, ids: need(ids) });
const SL = [["zombie", "s1", ["revenant-tier-i-cleared", "revenant-tier-ii-cleared", "revenant-tier-iii-cleared", "revenant-tier-iv-cleared", "tier-v-atoned-horror-cleared"], "zombie-slayer-level-9", "z2:revenant-slayer-9"],
  ["spider", "s2", ["tarantula-tier-i-cleared", "tarantula-tier-ii-cleared", "tarantula-tier-iii-cleared", "tarantula-tier-iv-cleared", "tier-v-primordial-broodfather-cleared"], "spider-slayer-level-9", "z2:tarantula-slayer-9"],
  ["wolf", "s3", ["sven-tier-i-cleared", "sven-tier-ii-cleared", "sven-tier-iii-cleared", "sven-tier-iv-cleared", "sven-tier-v-packmaster-soul-cleared"], "wolf-slayer-level-9", "z2:sven-slayer-9"],
  ["enderman", "s4", ["voidgloom-tier-i-cleared", "voidgloom-tier-ii-cleared", "voidgloom-tier-iii-cleared", "voidgloom-tier-iv-cleared"], "enderman-slayer-level-9", "z2:voidgloom-slayer-9"],
  ["blaze", "s6", ["inferno-demonlord-tier-i-cleared", "inferno-demonlord-tier-ii-cleared", "inferno-demonlord-tier-iii-cleared", "inferno-demonlord-tier-iv-cleared"], "blaze-slayer-level-9", "z2:blaze-slayer-9"]];
for (const [k, st, tiers, l9, goal] of SL) { tiers.forEach((id, i) => F("slayer." + k + ".tier", i + 1, [st + ":" + id])); F("slayer." + k + ".level", 9, [st + ":" + l9, goal]); }
F("slayer.vampire.tier", 1, ["r1:vampire-slayer-riftstalker-bloodfiend-cleared"]);
F("slayer.vampire.level", 5, ["r1:vampire-slayer-at-its-cap", "z2:vampire-slayer-at-its-cap"]);
F("slayer.started", 1, ["s1:start-a-quest-with-maddox-under-the-tavern"]);
F("dungeon.entered", 1, ["d1:enter-the-catacombs-from-the-dungeon-hub"]);
F("dungeon.class", 1, ["d1:pick-a-main-class"]);
["d1:f1-cleared-bonzo", "d1:f2-cleared-scarf", "d1:f3-cleared-the-professor", "d2:f4-cleared-thorn", "d2:f5-cleared-livid", "d2:f6-cleared-sadan", "d3:f7-cleared"].forEach((id, i) => F("dungeon.floor", i + 1, [id]));
for (let f = 1; f <= 7; f++) F("dungeon.master", f, f === 7 ? ["d4:m7-cleared", "z2:master-mode-floor-7-cleared"] : ["d4:m" + f + "-cleared"]);
const CLASSES = ["healer", "mage", "berserk", "archer", "tank"];
for (const cl of CLASSES) F("class." + cl, 50, ["d5:" + cl + "-50"]);
const factsAll = [{ keys: CLASSES.map(cl => "class." + cl), min: 50, ids: need(["z2:all-dungeon-classes-50"]) }];
for (const l of [3, 5, 6, 7, 10, 12, 25]) F("sblevel", l, ["hub:skyblock-level-" + l]);
for (const l of [40, 100, 200, 300, 400, 500]) F("sblevel", l, ["p3:skyblock-level-" + l]);
// Places, as the player list names them ("Area: Dwarven Mines").
for (const [area, id] of [["dwarven mines", "m1:reach-the-dwarven-mines-from-the-deep-caverns"], ["crystal hollows", "m3:enter-the-crystal-hollows"], ["garden", "f1:unlock-the-garden-and-visit-it-with-garden"],
  ["crimson isle", "s5:unlock-the-crimson-isle"], ["the rift", "r1:enter-the-rift"], ["galatea", "w2:reach-galatea-from-the-park-foraging-xii"]]) F("area." + area, 1, [id]);

// Minions: the tier you hold or have placed proves every tier below it. Same counting as the website's Sync.
const minions = c.M.map(m => ({ key: m[0], name: m[1].replace(/ Minion$/, ""), cat: m[2], max: m[3] }));
const mk = k => { if (!minions.some(m => m.key === k)) throw new Error("no minion " + k); return k; };
const minionRules = [[mk("cobble"), 4, "start:cobblestone-minion-i-to-iv"], [mk("wheat"), 4, "start:wheat-minion-i-to-iv"], [mk("oak"), 4, "start:oak-minion-i-to-iv"],
  [mk("coal"), 1, "start:coal-minion"], [mk("potato"), 1, "start:potato-minion"], [mk("carrot"), 1, "start:carrot-minion"]].map(([key, min, id]) => ({ key, min, ids: need([id]) }));
const minionUnique = [{ min: 5, ids: need(["start:unlock-extra-minion-slots-by-crafting-unique-minions"]) }];
const minionAll = [{ cat: "", ids: need(["z3:every-minion-crafted-at-its-top-tier"]) }, { cat: "Mining", ids: need(["m5:every-mining-minion-at-max-tier"]) }];

// Pets: the same steps the website's Sync ticks (tracker.js). The key is the pet's name as the game shows it, as a slug ("Mooshroom Cow" -> "mooshroom-cow").
// Owning a pet in any rarity ticks its step; a mythic one also ticks the "(Mythic)" step; one at level 100 ticks "a <skill> pet at level 100".
const pets = {}, SKILL_OF_STAGE = { pt1: "farming", pt2: "mining", pt3: "combat", pt4: "combat", pt5: "foraging", pt6: "fishing" };
const pet = k => (pets[k] = pets[k] || { ids: [], mythic: [], skill: "" });
for (const n of c.N) {
  if (!n.it || !/^pt\d$/.test(n.id)) continue;
  for (const s of n.it) {
    if (s[0] === "#") continue;
    const [t, , k] = s.split("|"), key = k || slug(t), m = key.match(/^(.*?)(-mythic)?$/);
    if (!/pet|dragon|golem|fish|crab|ferret|whale|yeti/i.test(t) || /cap/i.test(key)) continue;
    const e = pet(m[1]);
    (m[2] ? e.mythic : e.ids).push(need([n.id + ":" + key])[0]);
    if (SKILL_OF_STAGE[n.id] && !e.skill) e.skill = SKILL_OF_STAGE[n.id];
  }
}
for (const id of ["hub:silverfish-pet", "hub:chicken-pet", "hub:griffin-pet", "hub:ocelot-pet", "hub:squid-pet", "f4:elephant-pet", "f4:mooshroom-cow-pet", "f4:rabbit-pet", "m3:scatha-pet", "m3:bal-pet",
  "d2:spirit-pet", "w1:flying-fish-pet", "w1:ammonite-pet", "r1:montezuma-pet", "e1:ender-dragon-pet"]) pet(id.split(":")[1].replace(/-pet$/, "")).ids.push(need([id])[0]);
const pet100 = {};
for (const s of ["mining", "farming", "combat", "fishing", "foraging"]) pet100[s] = need(["p2:a-" + s + "-pet-at-level-100"]);

// Leaving your own island means the island tutorial is done (user's rule).
const leftIsland = need(["start:finish-the-island-tutorial-quests"]);
const out = { v: 3, made: new Date().toISOString().slice(0, 10), skills, skillAvg, collections, collRules, collAll, items, leftIsland, facts, factsAll, minions, minionRules, minionUnique, minionAll, pets, pet100 };
const dest = path.join(__dirname, "..", "src", "main", "resources", "sbp-rules.json");
fs.writeFileSync(dest, JSON.stringify(out));
console.log("wrote", dest, "items:", Object.keys(items).length, "collections:", collections.length, "facts:", facts.length, "minions:", minions.length, "pets:", Object.keys(pets).length, "bytes:", fs.statSync(dest).size);
