# Reeled

A cozy fantasy fishing overhaul for **Minecraft 1.20.1 / Fabric**, intended for public release. The fishing prototype uses line tension to wear fish out and a timed click to land them.

Read [AGENTS.md](AGENTS.md) for the agreed feature direction and coding principles.

Code-driven interfaces use **The Living Waters** palette from `guides/PIXEL_ART.md`, centralized in the client-only `ReeledTheme`. `FishRarityColors.color` supplies UI rarity accents; `effectColor` retains the existing particle and animated-glint palette. Layouts, opacity, timing, item artwork, and world rendering remain independent of the interface palette. Pixel-art textures are maintained separately.

## Fishing rods

The vanilla fishing rod is the basic rod. Hold any rod in your main hand and press **B** (configurable under Controls) to open Rod Setup before casting. It shows the rod, one bait slot, and Revelation/Fortune/Anomaly equipment slots. All artifacts are removable items, separate from enchantments. The rod icon shows the loaded bait and count. Casting without bait shows a persistent reminder above the HUD until bait is loaded in the bait menu or a baited rod is ready in that hand; it shows your configured bait key and reminds you to reel in first. Bait goes in the rod and is spent on a successful landing.

| Rod | Recipe | Effect |
| --- | --- | --- |
| Iron Fishing Rod | Use the vanilla three-stick/two-string shape, adding two iron nuggets in the top-left and top-middle slots. | 128 durability and up to 10% less fish stamina. |
| Copper Fishing Rod | Three sticks, two strings, and two copper ingots in the top-left and top-middle slots. | 128 durability and 12% less fish stamina. |
| Gold Fishing Rod | Three sticks, two strings, and two gold ingots in the top-left and top-middle slots. | 128 durability and 15% less fish stamina. |
| Diamond Fishing Rod | Three sticks, two strings, and two diamonds in the top-left and top-middle slots. | 128 durability and 20% less fish stamina. |
| Netherite Fishing Rod | Three Blaze Rods diagonally, one Netherite Ingot in the top-left slot, and two Gold Nuggets in the usual string slots. | 128 durability and 25% less fish stamina. |

All normal rods share the same catch eligibility and rarity weights. Their strength bonus only reduces fish stamina.
## Try the fishing prototype

1. Load bait into the fishing rod before casting. With an empty main hand, hold **R** (remappable) while looking at dirt, grass, mud, or lily pads to forage insects. Each cycle takes one second and grants one insect. Each block position has a randomly chosen lifetime supply of 2-7 insects, shared by all players and saved per dimension. Depleted positions cannot be swept again, even after reloading or replacing the block. A slow hand movement shows collection. Releasing the key or changing target cancels a partial cycle. Combine any three Worms, Crickets, or Grubs in any order to craft one ordinary Fishing Bait, with no trait or rarity bonus. Pick up bait where it drops from the target block. Cast into water. The bobber drifts around the cast point. A splash and two meters appear after a random 5-35 seconds in water. A hooked fish pulls the bobber within one to two blocks of that point, or up to three blocks for a very large, strong catch.
2. Hold **Attack** (left mouse button by default) to tire the fish and draw the line taut. Fish longer than **0.64 m** can pull you toward the bobber during the struggle. Epic and higher fish pull harder and can pull even at smaller sizes. **Crouch** to reduce the pull to a quarter. Two splashes signal a surge. Release Attack to lower tension and let the line sag, then hold again once the fish settles. Plant your feet while reeling. Moving stops the fish from tiring and makes tension climb faster. At full tension the meter turns red; the rod itself stays rigid. Release before the line snaps. Common fish give you 0.75 seconds at full tension, with 0.09 seconds less per rarity tier, rounded up to a server tick.
3. When the fish runs out of stamina, stand still, release the button, and click when the moving line is inside the active target. On a miss or timeout, the fish can surge and recover stamina. Tire it out again to retry.

Common through Rare fish can escape after 25 seconds. Each rarity has its own target color and a narrower target than the tier below it. Epic and higher fish alternate quick and slow sweeps and return to the struggle after every missed or expired landing without an overall time limit. Epic requires two hits, Legendary 3–5, Mythic 3–6, and Wondrous 5–7. Hit any visible target. The marker keeps sweeping as each hit replaces its target whenever more hits remain. A Legendary or higher catch adds a gentle first person zoom and small pulses of rarity colored particles for three seconds. Use the rod again during a fight to retract and let the fish go. A resolved fight uses one point of normal rod durability. When a fish is landed, it splashes out of the water and jumps toward the player.

This slice uses vanilla casting and bobber movement. Lure shortens bite waits and Luck of the Sea improves higher-rarity weights, stacking with eligible Fortune and spot effects. Use matching Reeled builds on the client and server for the fight HUD and input. Longer fish pull harder, and rarity adds a small bonus. A maximum-length Common Cod pulls at a quarter of the previous prototype strength.

| Fish | Rarity | Prototype habitat | Food |
| --- | --- | --- | --- |
| Raw Minnow | Common | Inland water, rivers, and swamps | 1 hunger |
| Raw Salmon | Rare | Rivers and oceans | 3 hunger |
| Raw Catfish | Uncommon | Rivers and swamps | 2 hunger |
| Moon Jelly | Epic | Deep oceans | Collection |
| Raw Bluegill | Common | Inland ponds, forest waters, and lush cave pools | 1 hunger |
| Raw Brook Trout | Uncommon | Frozen rivers and forest waters | 2 hunger |
| Raw Carp | Common | Rivers and swamps | 2 hunger |
| Raw Eel | Uncommon | Rivers and warm oceans | 2 hunger |
| Raw Oarfish | Rare | Deep oceans | 3 hunger, Night Vision for 20 seconds |
| Glimmer Koi | Epic | Lush cave pools | Collection |

The catch pool also includes vanilla Cod (Common), Tropical Fish (Uncommon), and Pufferfish (Rare). Reeled supplies the Salmon caught through its fishing mechanic.

Cook eligible catches in a furnace, smoker, or campfire. Tropical Fish and Pufferfish stay raw. Cooked fish keep their specimen measurements and food effects. Measured and unmeasured fish use separate output stacks, so clear the furnace or smoker output when switching between them.

Common fish are more likely to bite where they live, tend to be smaller, and tire sooner. Large Common catches are still possible.

Common and Uncommon catches of the same species can stack across different measurements. Rare catches are edible individual fish with a stack limit of one. The tooltip shows the stack's total weight, and the fish keep their individual measurements when separated. Unmeasured fish stack with other unmeasured fish. Epic and higher catches are inedible collection fish with a stack limit of one.

Hold **Shift** over a fish to see habitat, bait, and food effects. Epic tooltips have an animated frame. To use custom Epic corner art, add a transparent 16×16 PNG at `src/main/resources/assets/reeled/textures/gui/tooltip/epic_corners.png`. Lay out four 8×8 sprites in top-left, top-right, bottom-left, and bottom-right order.

Inventory fish have a frame that gets brighter and more ornate with rarity. To supply your own frames, put transparent 18×18 PNGs in `src/main/resources/assets/reeled/textures/gui/fish_slots/`. Name them after the tier (`common.png`, `uncommon.png`, `rare.png`, `epic.png`, `legendary.png`, `mythic.png`, or `wondrous.png`). Keep the central 16×16 area clear for the item icon.

Item sprites live in `src/main/resources/assets/reeled/textures/item/`. Use `raw_<fish>.png` for raw Reeled fish and `cooked_<fish>.png` for cooked sprites. The collection fish use `moon_jelly.png` and `glimmer_koi.png`.

## Toolchain

| Component | Pinned version |
| --- | --- |
| Minecraft | 1.20.1 |
| Java JDK | 17 |
| Gradle Wrapper | 8.6 |
| Fabric Loom | 1.6.12 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.92.13+1.20.1 |
| Yarn mappings | 1.20.1+build.10 |

Versions live in `gradle.properties`, with Gradle itself pinned in `gradle/wrapper/gradle-wrapper.properties`. Loom 1.6 keeps this older Minecraft target's build on Java 17. The wrapper verifies the downloaded Gradle distribution's SHA-256 checksum. A separate Gradle installation is unnecessary.

## Build

Open PowerShell in this folder. Select a JDK 17 for the current terminal if it is not already your default; this path is installed on the original development machine:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\gradlew.bat build
```

Use your own JDK 17 installation path on another machine. The environment assignment affects only the current terminal. The first build downloads Gradle, Minecraft, and dependencies, so it needs internet access.

On macOS/Linux, set `JAVA_HOME` to JDK 17 and run `sh ./gradlew build`.

The installable mod is `build/libs/reeled-0.14.5-dev.jar`. The `-sources.jar` is for source inspection. The build includes tests for the timing and catch rules.

For a normal Minecraft installation, use Minecraft 1.20.1 with Fabric Loader and put both the mod JAR and the matching Fabric API JAR in its `mods/` folder. Development runs supply these dependencies automatically.

## IDE and development runs

Open the root folder or `build.gradle` in IntelliJ IDEA and import it as a Gradle project. Select **JDK 17** for both the project SDK and Gradle JVM, and use the project's Gradle Wrapper. Let the Gradle import complete.

```powershell
# Generate mapped Minecraft sources for browsing in the IDE.
.\gradlew.bat genSources

# Launch the development client.
.\gradlew.bat runClient

# Launch a local development server without its GUI.
.\gradlew.bat runServer
```

Loom also provides Minecraft client/server run configurations to IntelliJ. Development worlds, configuration, and logs live under the ignored `run/` directory. Gradle and Loom cache downloaded dependencies and game assets separately.

If an IntelliJ launch fails with `IllegalAccessError` during Minecraft startup after moving the checkout, check that `fabric.dli.config` in the launch profile points to `.gradle/loom-cache/launch.cfg` in the current project. Run `.\gradlew.bat configureClientLaunch` to regenerate the launch metadata, or launch directly with the Gradle tasks above.

The server's first launch writes `run/eula.txt` and stops until you review the Minecraft EULA and accept it there. This setup does not accept it automatically. After acceptance, rerun `runServer`; use `stop` in its console to shut it down cleanly.

Look for `Reeled initialized.` on either side and `Reeled client initialized.` in the client log. A complete smoke check reaches the client title screen, opens a development world, and starts the dedicated server successfully. Compilation alone does not verify those runtime steps.

The development client uses an offline test identity, so authentication and Realms warnings can appear during a normal local launch.

## Source layout

- `src/main/java/reeled/`: feature packages for fish, fishing, rods, foraging, artifacts, journal, and spots; shared registry/world helpers and common mixins.
- `src/client/java/reeled/client/`: matching feature packages for input and rendering, shared UI/model helpers, and client mixins.
- `src/test/java/reeled/`: tests grouped under the feature they verify.
- `src/main/resources/fabric.mod.json`: mod metadata, entrypoints, and runtime requirements. Gradle expands version placeholders when building.

Loom separates common and client compilation so common code cannot import client-only classes.

## Release decisions still open

The author identity, project links, and Reeled license have not been chosen, so they are omitted from mod metadata. Choose them before publishing. The Gradle Wrapper retains its upstream license at `gradle/wrapper/LICENSE`; it does not determine Reeled's license.

## Toolchain references

- [Fabric's Minecraft 1.20 / 1.20.1 notes](https://fabricmc.net/2023/05/25/120.html)
- [Stable loader metadata for 1.20.1](https://meta.fabricmc.net/v2/versions/loader/1.20.1)
- [Fabric API artifacts for 1.20.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.92.13+1.20.1/)
- [Yarn mapping documentation](https://maven.fabricmc.net/docs/yarn-1.20.1+build.10/)
- [Loom 1.6's Gradle 8.6 wrapper configuration](https://github.com/FabricMC/fabric-loom/blob/1.6/gradle/wrapper/gradle-wrapper.properties)

The catalog now includes 95 species. The ten added Rare fish cook in a furnace, smoker, or campfire; the fourteen added Epic and higher fish have no cooking forms. Species eligibility remains habitat-aware and accepts the existing Fishing Bait and insect ingredients. Legendary, Mythic, and Wondrous additions use their supplied animated sprites and static journal silhouettes. Rare and Epic additions without supplied textures share existing fish artwork until their sprites are provided.

The journal overview keeps a large 4-by-4 grid. Use its arrows (or Left/Right and Page Up/Page Down) to browse 16 fish at a time. Click a fish for its existing record view; returning to the overview keeps your grid page. The newest 40 fish share overlapping freshwater or ocean habitats and use the existing Fishing Bait and insect ingredients, food rules, and cooking methods. Pending artwork can be added directly as `textures/item/fish/raw/raw_<fish>.png` and `textures/item/fish/cooked/cooked_<fish>.png` under `assets/reeled/`. Missing PNGs currently use Minecraft's missing-texture visual; they do not prevent item registration or fishing.

Creative inventory tabs: **Reeled: Fish** lists species from Common to Wondrous, with cooked forms beside their raw fish (including cataloged vanilla fish). **Reeled: Baits** contains the Fishing Bait and insect ingredients. **Reeled: Fishing Rods** contains the basic vanilla rod and all Reeled rods. **Reeled: Equipment** contains the Fish Journal and twelve artifacts. Leech, Firefly, and the Wooden Bug Net are removed. Iron Bug Nets, Iron Sticks, and Reinforced String have been removed.

Held fish visuals: measured catches of every rarity scale from 90% to 150% of normal size, averaging their length and weight positions within their species ranges. The largest measured fish gain 30 percentage points over the former 120% cap; the smallest shrink only 10%. Unmeasured fish retain their existing baselines (Wondrous 130%, Legendary 125%, Mythic 120%, other tiers 100%); stacks display the next individual specimen, not total weight. This applies in first and third person hands only. The basic vanilla rod uses the vanilla red-and-white float with enlarged bobber motion, hook bait, and bite dip like the other rods.

The three specialty rods (Rainforest, Riverwood, Deepwater) are removed. Iron, Copper, Gold, Diamond, and Netherite use one shared float silhouette with matching material palettes. All ordinary rods use gray-white string lines. Netherite uses a blaze-orange/gold line with 65% more width. Editable bobbers and PNG exports live in art/rods/bobbers.

## First-wave artifacts

Equip one artifact in each category through **B**. The first three entries in each row are craftable from existing materials; the last is found through successful fishing (1% shared extra roll) or dungeon, mineshaft, shipwreck treasure, and buried treasure chests (4% shared extra pool). Existing chest rewards are preserved.

| Category | Artifact | Effect |
| --- | --- | --- |
| Revelation | Old Angler's Map | A rotating HUD arrow and distance to the closest active spot in this dimension, while holding the equipped rod. |
| Revelation | Watersight Lens | Compact left-side strip of fish sprites possible in targeted water, rotating when needed. |
| Revelation | Tide Reader | Target water's habitat, day/night, rain, and sky exposure. |
| Revelation | Specimen Whisperer | Approximate possible length ranges. Loot only. |
| Fortune | Gilded Scale | +20% higher-rarity selection weight. |
| Fortune | Starfall Bead | +15% Epic-or-higher selection weight. |
| Fortune | Fortune Knot | +2% per catch below Rare, up to +30%; Rare+ resets the streak. |
| Fortune | Nightglass Charm | +25% higher-rarity selection weight at night. Loot only. |
| Anomaly | Twin Current Idol | 20% chance for two separately measured fish of the same species; both require a successful landing. |
| Anomaly | Stillwater Hourglass | Automatically lands one hooked fish after one second; two-minute cooldown. |
| Anomaly | Second Chance Token | Prevents one otherwise losing landing miss, with ten seconds of extra fight time; three-minute cooldown. |
| Anomaly | Borrowed Moment | Pauses warning/surge struggle for two seconds; 90-second cooldown. Loot only. |

Cooldowns/streaks are saved per player and cannot be reset by swapping rods or relogging. Luck of the Sea adds 10% higher-rarity weight per level and stacks with Fortune. Lure subtracts five seconds per level from bite waits (minimum one second). Unbreaking's normal durability behavior is unchanged. Every effect still respects habitat eligibility. No additional planned artifact concepts are implemented in this wave.

## Favorable water spots

Each patch gently pulses in teal or aqua, with a rippling edge and drifting ivory bubbles. The original water color and animation remain visible underneath. Fishing inside gives **+25% higher-rarity selection weight** and improves both length and weight by **15% of their remaining distance to the species maximum**. Fortune and Luck can combine with this; species limits and habitats remain unchanged.

Each successful roll targets two to four non-overlapping spots per dimension, with random radii of 1.25 to 2.75 blocks. Limited water can yield fewer spots or none. When an active player needs a refresh, each 24,000-tick day interval gets one 70% spawn roll. Only sixteen candidate surface positions in that player's currently loaded chunk are tried, with nine local water checks each. No other loaded chunks are searched or force-loaded. Spots expire after 12,000 ticks or at the next interval, whichever comes first; failed/omitted intervals are not rerolled as players move. Clients render only nearby, visible patches (64-block range), using a faint color-only feathered overlay and three to six small bubble outlines per spot without continuous particle spawning. The layer preserves depth and framebuffer alpha, avoiding see-through holes in water. Artifact/spot tuning is named in ArtifactBalance and SpotRules.
Spots spawn and remain visible near active players even without a fishing rod. A held rod equipped with Old Angler's Map shows a directional arrow at the top of the HUD. When the bobber enters a spot, a compact cue shows bonuses ready; once the fish has bitten with those bonuses, the cue confirms rarity and quality were boosted. Rod bending and compression animations are removed completely.

## Setup and journal refinements

The bait slot in Rod Setup uses a subdued Fishing Bait silhouette and shows **Bait** only on hover. The bait journal page contains only ordinary Fishing Bait and its effect-free description; insect ingredients and crafting instructions are omitted from both interfaces. The existing shapeless three-insect crafting recipe is unchanged. A simple **Artifacts** journal tab lists all twelve artifacts, their effects, and either their synchronized recipe ingredients or fishing/chest sources.

Stillwater Hourglass has a two-minute cooldown, shown beneath its icon in Rod Setup and on the held-rod HUD. Existing five-minute cooldown saves are shortened once while preserving the original activation time. Old Angler's Map suppresses its no-spot message while a bobber is cast.

Pull acceleration and speed caps are 20% stronger. Lowering the ordinary pull cutoff from 80 cm to 64 cm lets more specimens pull; high-tier minimums and crouching's quarter-strength modifier remain unchanged. Snap grace is 25% shorter, with the same rarity progression and release-to-recover behavior.

Spot spawning waits until an active player stands over or looks at exposed, two-block-deep surface water in their current loaded chunk before consuming the daily roll. Dry logins no longer use up the day. Placement tries that observed water first, then a bounded coverage grid: at most sixteen candidates, without scanning other chunks or loading terrain. After an actual search or a failed chance roll, the interval remains consumed. Legacy empty spot saves get one migration reset; saved patches and subsequent omissions retain their schedule.

While an active fish pull adds velocity to a grounded player, the supplied twelve-frame fishing_pull animation appears at their feet. Two small local puffs can spawn every six ticks (twelve with decreased particles, none with minimal particles). They finish within 24 ticks after pulling stops; flight, landing, pauses, and cancelled fights do not emit them. Existing artwork is unchanged.
