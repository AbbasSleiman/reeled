# Reeled

A cozy fantasy fishing overhaul for **Minecraft 1.20.1 / Fabric**, intended for public release. The fishing prototype uses line tension to wear fish out and a timed click to land them.

Read [AGENTS.md](AGENTS.md) for the agreed feature direction and coding principles.

## Try the fishing prototype

1. Cast a vanilla fishing rod into water. A splash and two meters appear after about two to four seconds in water.
2. Hold **Attack** (left mouse button by default) to tire the fish and draw the line taut. The fish pulls you toward the bobber throughout the struggle. **Crouch** to reduce the pull to a quarter. Two splashes signal a surge. Release Attack to lower tension and let the line sag, then hold again once the fish settles. The line snaps if tension fills.
3. When the fish runs out of stamina, release the button and click once while the moving line is inside the highlighted target. A missed or expired landing lets the fish make one more surge and recover a little stamina. Tire it out again for a final chance.

The fish escapes if the fight lasts 25 seconds. Use the rod again during a fight to retract and let the fish go. A resolved fight uses one point of normal rod durability.

This slice uses vanilla casting and bobber movement with a placeholder cod reward. Lure and Luck of the Sea have no effect on the prototype. Both the client and the server need Reeled for the fight HUD and input. Difficulty based on fish size, weight, and rarity is planned.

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

The installable mod is `build/libs/reeled-0.1.0-dev.jar`. The `-sources.jar` is for source inspection. The build includes tests for the timing and catch rules.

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
