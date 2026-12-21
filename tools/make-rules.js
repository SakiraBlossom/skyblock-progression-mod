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
// Leaving your own island means the island tutorial is done (user's rule).
const leftIsland = need(["start:finish-the-island-tutorial-quests"]);
const out = { v: 1, made: new Date().toISOString().slice(0, 10), skills, skillAvg, collections, collRules, collAll, items, leftIsland, chat: [] };
const dest = path.join(__dirname, "..", "src", "main", "resources", "sbp-rules.json");
fs.writeFileSync(dest, JSON.stringify(out));
console.log("wrote", dest, "items:", Object.keys(items).length, "collections:", collections.length, "bytes:", fs.statSync(dest).size);
