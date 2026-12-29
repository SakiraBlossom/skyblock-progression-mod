#!/bin/bash
# One zip per Minecraft version with the six mods and a short "how to install", for the Releases page. usage: make-release.sh <folder with all jars> <out folder>
set -e
IN=$(realpath "$1"); mkdir -p "$2"; OUT=$(realpath "$2")
for V in 26.2 26.3 26.4; do
  GAME=$V; [ $V = 26.4 ] && GAME="26.4.1 (or 26.4)"
  D=$(mktemp -d); N=0
  for M in skyblock-progression skyblock-progression-chart skyblock-progression-gui skyblock-progression-qol skyblock-progression-secrets skyblock-progression-optimizations; do
    F=$(ls "$IN"/$M-[0-9]*+mc$V.jar); [ "$(echo "$F" | wc -l)" = 1 ] || { echo "Not exactly one $M for $V: $F"; exit 1; }
    cp "$F" "$D"; N=$((N+1))
  done
  cat > "$D/How to install.txt" <<T
Skyblock Progression mods for Minecraft $GAME (Java Edition), public beta

1. Make a Fabric profile for Minecraft $GAME in your launcher (Modrinth App, Prism Launcher, or the Fabric installer from fabricmc.net).
2. Add the mod "Fabric API" for that version to it.
3. Put the six .jar files from this zip into the "mods" folder of that profile. Take all of them or only the ones you like (Secrets needs GUI).
4. Start the game and join Hypixel SkyBlock.

H opens the settings, J the quest book, M the map. You can change the keys in Minecraft under Options > Controls.

Something is broken? Tell us on Discord: https://discord.gg/SBTjQBHWwS
What every mod does: https://skyblockprogression.com/mods

As with every mod on Hypixel, you use them at your own risk.
Fan-made and free. Not affiliated with Hypixel or Mojang.
T
  sed -i 's/$/\r/' "$D/How to install.txt"
  (cd "$D"; rm -f "$OUT/Skyblock-Progression-Mods-for-$V.zip"; zip -q "$OUT/Skyblock-Progression-Mods-for-$V.zip" *)
  echo "$V: $N mods"
done
