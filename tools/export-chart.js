// Turns the website's tree-data.js into the chart mod's chart.json (same step IDs, same rank rule).
const fs=require("fs");const site=process.argv[2],out=process.argv[3];
const html=fs.readFileSync(site+"/index.html","utf8").split("\n"),line=p=>html.find(l=>l.startsWith(p));
const slug=s=>s.toLowerCase().replace(/[^a-z0-9]+/g,"-").replace(/^-|-$/g,"").slice(0,60);
eval(fs.readFileSync(site+"/tree-data.js","utf8")+";globalThis.D={BR,NODES,QUEST_LIST,ISLANDS,RADIAL,REQUIREMENTS,AREA_ENTRY,LEGACY_SPLITS,SYNC_ALIASES,PROVES}");
const {BR,NODES,QUEST_LIST,ISLANDS,RADIAL,REQUIREMENTS,AREA_ENTRY,LEGACY_SPLITS,SYNC_ALIASES,PROVES}=D;
eval(line("const RANKS=").replace("const RANKS","globalThis.RANKS"));eval(line("const COL=").replace("const COL","globalThis.COL"));
for(const n of NODES){n.items=[];let g="";for(const s of n.it){if(s[0]==="#"){g=s.slice(1);continue}const [t,note,keep]=s.split("|");n.items.push({id:n.id+":"+(keep||slug(t)),t,note:note||"",g})}}
eval(line("SYNC_ALIASES.push("));
for(const i of QUEST_LIST){if(REQUIREMENTS[i.id]?.length)continue;const p=ISLANDS.filter(s=>s.groups.some(g=>g.ids.includes(i.id))).map(s=>s.place);if(p.length===1&&AREA_ENTRY[p[0]]&&!i.optional)REQUIREMENTS[i.id]=[AREA_ENTRY[p[0]]]}
const dup=new Set(SYNC_ALIASES.map(p=>p[1]));
const step=i=>({id:i.id,t:i.t,n:i.note||"",g:i.g||"",r:REQUIREMENTS[i.id]||[],...(i.optional?{o:true}:{})});
// Quests without a person to talk to: the first pin the website has for them gives the trail a place ("Name (x, y, z)").
const PINS={};for(const m of html.join("\n").matchAll(/([a-z_0-9]+)\s*:\s*\["(\w+)","([^"]*)",(-?[\d.]+),(-?[\d.]+),(-?[\d.]+)/g))PINS[m[1]]??=[m[3],m[4],m[5],m[6]];
const where=(i,w)=>{const p=(i.pins||[]).map(k=>PINS[k]).find(Boolean);return /\(-?[\d.]+, ?-?[\d.]+, ?-?[\d.]+\)/.test(w+" "+(i.note||""))||!p||i.retired||place[i.id]?.[3]||(i.pins||[]).length>3?w:(w?w+" ":"")+p[0].replace(/\s*\([^)]*\)\s*$/,"")+" ("+p[1]+", "+p[2]+", "+p[3]+")"};
const place={};for(const s of ISLANDS)for(const g of s.groups)for(const id of g.ids)place[id]??=[s.place,g.name,g.where||"",!!g.npc];
const names={hub:"Hub",barn:"The Barn",mushroom:"Mushroom Desert",park:"The Park",spider:"Spider's Den",end:"The End",crimson:"Crimson Isle",gold:"Gold Mine",deep:"Deep Caverns",mines:"Dwarven Mines",ch:"Crystal Hollows",garden:"The Garden",rift:"The Rift",galatea:"Galatea",dungeon:"Dungeon Hub",dungeons:"Dungeon Hub",jerry:"Jerry's Workshop",lotus:"Lotus Atoll",backwater:"Backwater Bayou",bayou:"Backwater Bayou",events:"Events",other:"Other",island:"Private Island"};
console.log("places",ISLANDS.map(i=>i.place+(names[i.place]?"":"?")).join(" "));
const J={ranks:RANKS.map(r=>[r[0],r[1],r[2]]),branches:Object.entries(BR).map(([id,b])=>({id,name:b.n,color:COL[id]})),
 stages:NODES.map(n=>({id:n.id,b:n.b,name:n.n,title:RADIAL[n.id]?.title||n.n,d:n.d||"",tier:RADIAL[n.id]?.tier??1,angle:RADIAL[n.id]?.angle??0,steps:n.items.map(step)})),
 quests:QUEST_LIST.map(i=>({...step(i),p:names[place[i.id]?.[0]]||({desert:"Mushroom Desert"})[place[i.id]?.[0]]||place[i.id]?.[0]||"Other",npc:place[i.id]?.[1]||i.g||"",w:where(i,place[i.id]?.[2]||"")})),
 count:[...new Map(NODES.flatMap(n=>n.items).filter(i=>!i.optional&&!dup.has(i.id)).map(i=>[i.id,1])).keys()],aliases:SYNC_ALIASES,legacy:LEGACY_SPLITS,proves:PROVES};
const known=new Set([...J.stages.flatMap(s=>s.steps),...J.quests].map(s=>s.id));
const miss=new Set([...J.stages.flatMap(s=>s.steps),...J.quests].flatMap(s=>s.r).filter(r=>!known.has(r)));
fs.writeFileSync(out,JSON.stringify(J));console.log(J.stages.length,"stages",known.size,"steps",J.count.length,"count for the rank; unknown requirements:",[...miss]);
