# Reeled

A cozy fantasy fishing overhaul for **Minecraft 1.20.1 / Fabric**, intended for public release. The fishing prototype uses line tension to wear fish out and a timed click to land them.

Read [AGENTS.md](AGENTS.md) for the agreed feature direction and coding principles.

## Try the fishing prototype

1. Hold a fishing rod in one hand and Worm bait in the other. Reeled gives the existing Minecraft rod a wooden model and a GeckoLib cast animation. Get worms and fish samples from the **Reeled** creative tab, or get bait with `/give @s reeled:worm 16`. Cast into water. A splash and two meters appear after about two to four seconds in water, and the bite uses one worm in Survival.
2. Hold **Attack** (left mouse button by default) to tire the fish and draw the line taut. Fish longer than **0.80 m** can pull you toward the bobber during the struggle. **Crouch** to reduce the pull to a quarter. Two splashes signal a surge. Release Attack to lower tension and let the line sag, then hold again once the fish settles. Plant your feet while reeling. Moving stops the fish from tiring and makes tension climb faster. The line snaps if tension fills.
3. When the fish runs out of stamina, stand still, release the button, and click once while the moving line is inside the highlighted target. A missed or expired landing lets the fish make one more surge and recover a little stamina. Tire it out again for a final chance.

The fish escapes if the fight lasts 25 seconds. Use the rod again during a fight to retract and let the fish go. A resolved fight uses one point of normal rod durability.

This slice uses vanilla casting and bobber movement. Lure and Luck of the Sea have no effect on the prototype. Use matching Reeled builds on the client and server for the fight HUD and input. Longer fish pull harder, and rarity adds a small bonus. A maximum-length Common Cod pulls at a quarter of the previous prototype strength.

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

Common, Uncommon, and Rare catches of the same species can stack across different measurements. The tooltip shows the stack's total weight, and the fish keep their individual measurements when separated. Unmeasured fish stack with other unmeasured fish. Epic and higher catches have a stack limit of one.

Hold **Shift** over a fish to see habitat, bait, and food effects. Epic tooltips have an animated frame. To use custom Epic corner art, add a transparent 16×16 PNG at `src/main/resources/assets/reeled/textures/gui/tooltip/epic_corners.png`. Lay out four 8×8 sprites in top-left, top-right, bottom-left, and bottom-right order.

Inventory fish have a frame that gets brighter and more ornate with rarity. To supply your own frames, put transparent 18×18 PNGs in `src/main/resources/assets/reeled/textures/gui/fish_slots/`. Name them after the tier (`common.png`, `uncommon.png`, `rare.png`, `epic.png`, `legendary.png`, `mythic.png`, or `wondrous.png`). Keep the central 16×16 area clear for the item icon.

Item sprites live in `src/main/resources/assets/reeled/textures/item/`. Use `raw_<fish>.png` for raw Reeled fish and `cooked_<fish>.png` for cooked sprites. The collection fish use `moon_jelly.png` and `glimmer_koi.png`.

## Make a custom fishing line in Blockbench

1. Open the wooden rod project. Put an empty group named `line_tip` under the animated `tip` bone and set its pivot at the center of the top eye where the line exits. The game reads that pivot as the attachment point. Keep the bone in the rod geometry export.
2. In a separate **GeckoLib Animated Model** project, make a straight, repeatable piece of twine. Create a `line_segment` bone at `(0, 0, 0)` and lay the segment along **+Y**, from `Y = 0` to `Y = 16`. Keep the cross section centered on `X = 0` and `Z = 0`. A thin square cross section around **0.2 model units** wide is a starting point. Paint the wrap on one PNG and make the pattern meet cleanly at each end so it can repeat.
3. For authored cast motion, preview a short stretch of loose line coming off the tip in a copy of the rod scene. Synchronize the first outward flick with the rod’s forward snap. If you add a payout clip, save it as a one-shot named `line_unspool`, with the last pose settling toward the direction of the cast.
4. Share the editable `.bbmodel`, **Export GeckoLib Model** geometry (`.geo.json`), the PNG, and **Export GeckoLib Animations** output (`.animation.json`) if you made the payout clip. The segment will be fitted along a curve between the animated tip and the live bobber. The optional clip can supply the short release motion, while the live curve handles distance, sag, and reeling.

## Toolchain

| Component | Pinned version |
| --- | --- |
| Minecraft | 1.20.1 |
| Java JDK | 17 |
| Gradle Wrapper | 8.6 |
| Fabric Loom | 1.6.12 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.92.13+1.20.1 |
| GeckoLib | 4.4.9 |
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

The installable mod is `build/libs/reeled-0.1.0-dev.jar`. The `-sources.jar` is for source inspection. The build includes tests for the timing and catch rules.

For a normal Minecraft installation, use Minecraft 1.20.1 with Fabric Loader and put the Reeled, Fabric API, and GeckoLib 4.4.9 Fabric JARs in its `mods/` folder. Development runs supply these dependencies automatically.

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

- `src/main/java/reeled/`: common initialization, server fishing sessions and rules, and vanilla integration.
- `src/client/java/reeled/client/`: client input and the fight HUD.
- `src/test/java/reeled/fishing/`: tests for the fight rules.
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
