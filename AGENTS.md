# Reeled — Project and Coding Guide

Read this file before planning, implementing, or reviewing changes in this project. Keep it accurate as the mod develops. More specific instructions in a subfolder apply to that part of the project.

Read [PIXEL_ART.md](../guides/PIXEL_ART.md) before creating or reviewing Reeled visual assets, including pixel art, interfaces, branding, particles, and model textures. It is the source of truth for the theme and visual palette.

## Project direction

**Reeled** is a Minecraft fishing mod that makes fishing fun, interesting, and rewarding to return to. Its planned foundations are fish rarity and a new fishing interaction, with room for more content and progression later.

Aim for understandable mechanics, responsive feedback, and satisfying variety. Each feature should improve the fishing experience in a way the player can recognize.

The visual theme is **The Living Waters**: cozy, natural, and slightly mysterious, drawing on rivers, deep oceans, weathered wood, and rare discoveries. Use the shared water, wood, parchment, and brass palette in the pixel art guide for general presentation; reserve brighter accents for feedback and special discoveries. Rarity colors are accents, not gameplay rules: keep labels and icons readable without relying on color alone. Apply the guide to new or revised work without automatically recoloring unrelated existing assets.

These are design goals, not a commitment to implement every possible fishing feature. Build one useful, playable slice at a time.

## Technical decisions

The following choices define the initial build. Keep them aligned with the working Gradle configuration when dependencies change, and verify version-specific APIs before writing platform code.

- Project name: **Reeled**.
- Mod ID and resource namespace: `reeled`.
- Minecraft version: **1.20.1** for the initial release. Port to other versions later; keep initial implementation focused on this target.
- Mod loader: **Fabric Loader 0.20.1**; Fabric API **0.92.13+1.20.1**.
- Java version: **17**; Yarn mappings **1.20.1+build.10**.
- Build tooling: **Gradle Wrapper 8.6**, **Fabric Loom 1.6.12** (keeps the build compatible with Java 17). All direct dependency versions are pinned.
- Java package: `reeled`; client-only code lives in `reeled.client` under `src/client/java`. Loom uses split environment source sets.
- Build and verification: `.\gradlew.bat build`; mapped source generation: `.\gradlew.bat genSources`; development launches: `.\gradlew.bat runClient` and `.\gradlew.bat runServer`. Run with JDK 17; see README.md for setup and server EULA instructions. Compilation and runtime verification are separate checks.
- Mod author metadata, public project links, and license remain undecided; do not invent them when preparing a release.

Use documentation and examples for the exact selected versions. Verify unfamiliar Minecraft and loader APIs against official documentation or the project's resolved dependencies. Avoid mixing APIs, mappings, or resource formats from different versions or loaders.

## Mod versioning

- Bump `mod_version` in `gradle.properties` once per completed mod update, including gameplay, assets, bug fixes, and runtime compatibility changes. Group related edits under one bump. Documentation-only and agent-instruction changes do not need a bump.
- Use a patch bump for fixes and a minor bump for new features. Keep the `-dev` suffix during development. Use a major bump when deliberately starting a new major release.
- Gradle uses `mod_version` for the JAR filename and Fabric metadata. Verify the new version in the built JAR and report it in the handoff. Keep any version-specific build instructions accurate.

## Confirmed product decisions

- Target a public mod release.
- Replace vanilla fishing entirely; the exact treatment of vanilla rods, enchantments, and loot still needs a decision.
- Include real and mythical fish, with individual size and weight.
- Assign rarity to species: Common, Uncommon, Rare, Epic, Legendary, Mythic, Wondrous. Wondrous is the extremely rare final tier.
- The fishing prototype has a struggle and a landing. Hold to tire the fish and draw the line taut. Release to ease tension and let the line sag before a surge. The fish pulls the player gently during the struggle, and crouching reduces the pull. Moving beyond that drift makes reeling build tension faster without tiring the fish. Plant your feet to land it. Once the fish is tired, land it with one click in a random target zone on the sweeping marker. Fish size, weight, and rarity will affect difficulty in a later milestone. Bracing by moving backward is planned.
- Progress entirely through catches and crafting materials, with better rods, bait, and crafted upgrades. No quests or fishing experience levels. A dedicated fishing tool block is planned, with its function undecided.
- Each player has a personal collection journal. The book lists each species once, in rarity order from Common to Wondrous. Its overview shows 16 large cells per grid page with local arrows; selecting a fish opens the existing record leaves. Returning from details retains the grid page. Journal snapshots are bounded by catalog size rather than 64 species. Breeding and tanks are future expansion ideas, outside the first milestone.
- Catch conditions use biome/water habitat and bait. Normal rod strength reduces fish stamina globally; rods do not change rarity weights. Specialty rods are removed.
- Only bait loaded into the rod can hook a fish. A successful landing spends one loaded bait. Fishing Bait is the only usable bait and has no effects or rarity bonus. Craft it from any three Worms, Crickets, or Grubs, gathered by holding the remappable R key with an empty main hand. Failure loses the fish and uses ordinary rod durability.
- The user supplies custom sounds, animations, and textures. Provide asset requirements and art direction when needed, and references when requested.
- First playable target: 10 species, three rod tiers, a few baits, one fishing workbench, a personal journal, and a new fishing mechanic. Prove the mechanic with placeholders first; plan the interaction with the user when implementation starts.
- Fish initially exist as caught items with custom visuals; swimming world entities are outside the initial scope.
- The starter item prototype uses Minnow, Salmon, Catfish, and Moon Jelly, with ordinary Fishing Bait as the single bait. Species define their habitat, bait preference, and food value. Each catch keeps its own length and weight.
- Common and Uncommon fish can stack and are edible. Rare fish are edible individual catches with a stack limit of one. Some fish have food effects. Tropical Fish and Pufferfish follow vanilla cooking restrictions. Epic through Wondrous fish are individual collection catches. Preserve each fish's measurements when implementing stacks that can combine different specimens.
- Abyssal Lanternfish and Stormfin are Legendary collection catches. Worldroot Koi is a Wondrous collection catch.
- The current catalog contains 95 species, including the planned ten Rare, five Epic, five Legendary, three Mythic, and one Wondrous additions. New Common, Uncommon, and Rare fish use raw hunger/saturation values of 1/0.2, 2/0.25, and 3/0.3 respectively, plus the existing cooked food bonuses. The latest 40 edible fish share at least two plausible water habitats each; earlier habitat assignments are preserved. Their models reference raw_<fish>.png and cooked_<fish>.png even while artwork is pending. All current species accept Fishing Bait. Mythical species use existing water habitats; there are no new sky or lava fishing conditions. Habitat and bait determine eligibility before catch weights are applied.
- Creative tabs separate Fish (Common to Wondrous, raw then cooked per species), Baits, Fishing Rods (basic vanilla rod and Reeled rods), and Equipment (journal and twelve artifacts). Leech, Firefly, and the Wooden Bug Net are removed. The Iron Bug Net, Iron Stick, and Reinforced String are removed. The iron rod uses three vanilla sticks, two strings, and two iron nuggets in the top-left and top-middle recipe slots. Creative sorting must not reorder the server catch catalog.
- Aim for a cozy style with its own identity; matching vanilla's style is not a requirement.
- The user has substantial Fabric modding experience. Comments should focus on general logic and design decisions rather than programming fundamentals.

Open decisions: fishing controls and accessibility beyond the prototype; compatibility policy; collection interface and persistence details; workbench function; size/weight gameplay effects; exact recipes and species; and asset specifications.

Recommendations discussed in chat remain proposals until accepted. Record accepted choices here without treating undecided ideas as implemented features.

## Implementation principles

1. **Build the smallest complete solution.** Implement the requested behavior end to end, including cleanup and failure handling. Keep unrelated ideas out of the change.
2. **Make responsibilities clear.** Each class or module should have a focused purpose. Split code when separate responsibilities become difficult to understand or change.
3. **Keep dependencies understandable.** Gameplay rules should be callable without reaching through screens, rendering code, or unrelated global state.
4. **Add abstractions for demonstrated needs.** Use straightforward methods, enums, records, and classes where they fit. Introduce interfaces, factories, or inheritance when they solve an actual variation or testing problem.
5. **Use one source of truth.** Give each gameplay value, rule, and piece of state a clear owner. Derive other values when practical.
6. **Extend through stable boundaries.** Adding another fish or rarity should require changing its definition and the rules that genuinely depend on it, with minimal unrelated edits.
7. **Keep optimization proportional.** Avoid obvious waste, then measure before adding complex caching, pooling, or asynchronous processing.

Apply single responsibility, encapsulation, separation of concerns, and composition through these concrete rules. Keep the amount of architecture proportional to the feature.

## System boundaries

Organize code around the responsibilities the current feature actually needs:

| Responsibility | Owns |
| --- | --- |
| Fishing gameplay | Fishing rules, session state, valid transitions, and catch resolution. |
| Content definitions | Fish identities, rarity definitions, and configurable balancing values. |
| Minecraft integration | Registration, events, entities, items, and calls into Minecraft or loader APIs. |
| Client presentation | Input collection, screens, animation, sound, particles, and visual feedback. |
| State and synchronization | Necessary save data, network messages, and views of server-owned state. |

These are conceptual boundaries. Create packages and classes as the implementation needs them. A small feature can use a small number of files.
Java packages follow features. Keep `Reeled` and `client.ReeledClient` as the entrypoints and retain Loom's separate main/client source sets.

- Common packages: `fish` owns species, fish items, and specimen stacks; `fishing` owns fights and sessions; `rod` owns rod types, casting contracts, bait storage, and `RodSetupScreenHandler`; `foraging` owns insect gathering and saved stock. Keep artifacts in `artifact`, journal records and its item in `journal`, and favorable water in `spot`.
- `registry.ReeledItems` owns cross-feature item registration; `world.LoadedRaycast` provides bounded loaded-world queries; `debug.FishingPlaytest` holds the existing playtest override. Keep common mixins in `mixin`.
- Client packages mirror features: `client.fish`, `client.fishing`, `client.rod`, `client.foraging`, `client.journal`, and `client.spot`. Shared interface colors and frame helpers belong in `client.ui`, model-path resolution in `client.model`, and client mixins in `client.mixin`. The rod setup classes are `RodSetupClient` and `RodSetupScreen`.
- Mirror feature ownership under `src/test/java/reeled`. Integration tests that exercise package-private fight mechanics stay in `fishing`, including artifact and bait interactions. Expose only members needed across package boundaries; keep implementation details package-private. Package/class renames must preserve item, packet, screen-handler, resource, and saved-data identifiers. Update imports and any fully qualified references; update mixin configuration or Fabric entrypoints only when their declared classes move.

- Keep event handlers short: validate the event context and delegate meaningful gameplay work to a named method or focused class.
- Pass required values explicitly where practical. Keep mutable global state limited and lifecycle-managed.
- Prefer composition to deep inheritance trees.
- Use dependency injection through ordinary constructors or parameters when needed; a dependency injection framework is unnecessary by default.
- Use Minecraft's and the chosen loader's existing facilities before adding libraries or building equivalent systems.
- Keep pure calculations independent of world access where that makes the rules easier to understand and verify. Use Minecraft types when they are the clearest fit.

## Fishing behavior and state

- Define the success, failure, and cancellation paths before adding a mechanic.
- Give every active fishing session a clear owner and cleanup path. Use explicit state when the interaction has multiple phases, rather than combinations of unrelated booleans.
- Decide what happens when a player reels in, loses a catch, changes dimension, disconnects, dies, or loses the relevant fishing entity. Handle the cases relevant to the implemented mechanic.
- Resolve a catch and grant its rewards once. Repeated callbacks or repeated input must not grant duplicate rewards.
- Make randomness deliberate: document the meaning of each roll, weight, and modifier. Allow pure selection logic to accept a random source when useful for testing.
- Define rarity independently from display styling. Use stable identifiers for stored or transmitted values; avoid enum ordinals as persistent identities.
- Make probabilities and selection rules understandable. For weighted selection, define eligible entries and require a valid positive total weight before rolling.
- Start with the smallest useful content set. Add tuning options or data-driven definitions when real variation or iteration benefits from them.
- Keep the chosen rules in one place so tooltips, rewards, and gameplay behavior stay consistent.

## Client, server, and networking

Design gameplay to work in singleplayer and on dedicated servers.

- The server owns authoritative fishing state, eligibility checks, random outcomes, inventory changes, and rewards.
- The client collects player intent and presents feedback. Validate client requests on the server using current player and session state.
- Only accept actions that are valid for that player and the current fishing phase. Apply reasonable bounds to client-supplied values and input frequency where relevant.
- Synchronize only the state the client needs, at the frequency the mechanic needs.
- Keep client-only classes out of common code paths so a dedicated server can load the mod.
- Run world and entity mutations on the correct game thread. Follow the selected loader's networking and scheduling rules.
- Use platform facilities for connection and player identity. Keep packet handling small and route actions through the same gameplay rules used elsewhere.

## Data, saves, configuration, and resources

- Persist only information that must survive a reload. Keep temporary fishing-session state transient unless resuming it is an intentional feature.
- Save and configuration formats should have clear defaults and validation. Introduce schema versions and migrations when persistent formats actually evolve.
- Preserve existing saved data and registered identifiers when changing released content. Plan compatibility before renaming or removing them.
- Separate gameplay state, balancing settings, and presentation resources according to their purpose.
- Use translation keys for player-facing text and stable namespaced identifiers for resources.
- Keep resource paths and registration consistent with `reeled` and the selected platform's conventions.
- Organize item models and textures by family: `item/fish/raw`, `item/fish/cooked`, `item/fish/special`, `item/bait` (plain bait and insect ingredients), `item/artifacts`, `item/rods` (including rod materials), and `item/journal`. Use `special` for collection fish without ordinary edible raw/cooked registrations; rarity remains code metadata, never a runtime folder. Keep existing texture sharing and item IDs unchanged. `ItemResourceModels` maps stable item model IDs to nested model paths on the client; update it when adding an item family.
- Place fish cooking recipes in `data/reeled/recipes/fish/smelting`, `fish/smoking`, or `fish/campfire` according to recipe type, and crafting recipes in `recipes/equipment`. Recipe IDs include these relative folders; update any callers when moving them, while preserving ingredient/result item IDs and gameplay values.
- Keep bobber textures in `textures/entity/bobber`, GUI textures in `textures/gui`, and audio in `sounds/fishing`. Keep languages and Minecraft namespace overrides in their existing standard roots.
- Keep editable GIF animation sources in `art-references/animations/fish/`, outside runtime resources. Preserve artwork; Minecraft animated textures use PNG sprite sheets with adjacent `.png.mcmeta` files. Keep static PNGs for journal silhouettes alongside the corresponding runtime fish textures.
- Prefer existing Minecraft assets while proving a mechanic unless custom assets are part of the requested work.
- Validate external definitions when loaded. Report actionable errors with the affected identifier or setting.
- Make the behavior of invalid or missing data explicit: use a safe default when appropriate, and fail clearly when continuing would make the feature incorrect.

## Performance and lifecycle

- Scope work to active players, fishing sessions, or relevant events. Avoid scanning all entities or all players every tick for a local mechanic.
- Use tick updates only for behavior that needs ongoing updates. Keep each update small and predictable.
- Reuse loaded definitions. Keep disk access, repeated parsing, and expensive collection work out of hot paths.
- Clean up sessions, listeners, references, and temporary state at the appropriate lifecycle boundary.
- Keep diagnostics useful. Avoid logging every tick or every routine input.
- Add concurrency only when there is a demonstrated need and the platform supports the intended access safely.

## Code style and explanatory comments

The user wants to understand the implementation. Write code and comments that explain each meaningful part of a feature.

- Use descriptive names and straightforward control flow. Prefer early returns for invalid conditions when they improve readability.
- Follow the repository's established formatting, language, and package conventions. Introduce a consistent convention when setting up the project.
- Give each new class or substantial module a short responsibility comment, including which side owns it when client/server ownership matters.
- Introduce each substantial logical section with a concise comment explaining its purpose. Several obvious statements can share one explanation.
- Explain non-obvious calculations, state transitions, balancing choices, synchronization, and lifecycle cleanup close to the relevant code.
- Document public or shared methods when callers need to know input constraints, side effects, thread requirements, or failure behavior.
- Explain Minecraft or loader workarounds with enough context to revisit them later.
- Keep comments accurate when changing code. Prefer meaningful explanations over comments that merely repeat a method name or statement.
- Replace magic gameplay numbers with named values or a focused configuration field, with units and valid bounds where relevant.
- Keep methods small enough to read comfortably, while preserving a coherent operation in one place.

Useful comment style:

```java
// Resolve the catch on the server so every player sees the same outcome.
// Mark the session complete before granting rewards to prevent duplicate grants.
// Drop the session reference when its fishing entity disappears.
```

Comments should help the user understand the design as well as the individual operation. Keep explanations concise and specific to the surrounding code.

## Working on a change

1. Read this guide, applicable local instructions, and the relevant existing code.
2. Identify the requested player behavior, affected systems, state owner, and smallest complete implementation.
3. Resolve missing information that materially affects correctness. Use established project choices for routine implementation details.
4. State important assumptions briefly. Confirm uncertain version-specific APIs before depending on them.
5. Implement a focused vertical slice, including the relevant resources, registration, state cleanup, and comments.
6. Check that failure paths and repeated actions behave sensibly. Review the diff for unnecessary abstractions and unrelated changes.
7. Run the available build and the checks appropriate to the change. Record actual results and any checks that could not be run.
8. Explain what changed, why it matters, and how it was verified in plain language.

Update this guide when a lasting project decision changes. Record significant design decisions near the affected system, including the reason for the choice. Keep documentation proportional to the decision.

## Verification and completion

Verification should match the risk and behavior being changed.

- Run the relevant build or compilation checks for code changes when the toolchain is available.
- Add focused automated tests for meaningful gameplay rules such as weighted selection, state transitions, and duplicate-reward prevention when those rules are introduced or changed.
- Test observable behavior and important edge cases. Avoid tests that only repeat implementation details or require a testing framework for a trivial reversible edit.
- Use development-client checks for input, feedback, timing, and resource loading when those areas change.
- Check dedicated-server loading when changing registration, networking, side-specific code, or platform dependencies.
- Exercise cancellation and cleanup paths for new session-based behavior.
- Assess save compatibility when persistent data or released identifiers change.

A change is complete when the requested behavior works, the relevant failure paths are handled, the code and comments are understandable, and appropriate verification has been performed or its limitations are clearly reported. Distinguish implemented behavior from behavior actually exercised in Minecraft.

## Scope discipline

Keep each change centered on the user's current request. Propose additional mechanics when useful, and implement them when requested or necessary for the agreed feature. Keep planned ideas separate from completed behavior.

Choose simple implementations with clear ownership and focused extension points. Let actual gameplay requirements drive the next layer of structure.

Held fish visuals: measured catches of every rarity scale from 90% to 150% of normal size, averaging their length and weight positions within their species ranges. The largest measured fish gain 30 percentage points over the former 120% cap; the smallest shrink only 10%. Unmeasured fish retain their existing baselines (Wondrous 130%, Legendary 125%, Mythic 120%, other tiers 100%); stacks display the next individual specimen, not total weight. This applies in first and third person hands only. The basic vanilla rod uses the vanilla red-and-white float with enlarged bobber motion, hook bait, and bite dip like the other rods.

Hold R (remappable) with an empty main hand to forage from the same dirt, grass, mud, and lily-pad targets. Each 20-tick cycle grants one insect. The saved 2-7 supply per block position is shared by players and retained across reloads/block replacement. Partial cycles consume nothing; reach, protection, matching target/state, held-input leases, menus, and player lifecycle are checked on the server. A slow hand animation replaces net UI. The original reeled_insect_stock save identity is retained. Wooden Bug Net registration, model, recipe, texture, and handlers are removed. Rod bending and sprite compression are completely removed, and default bite waits stay 5-35 seconds (Lure subtracts five seconds per level, minimum one second).

Normal rod progression is Basic, Iron (+10% strength), Copper (+12%), Gold (+15%), Diamond (+20%), and Netherite (+25%). Strength reduces fish stamina globally using the existing Iron calculation; all custom normal tiers retain 128 durability. Rainforest, Riverwood, and Deepwater specialty rods are removed from registration, recipes, creative tabs, and runtime resources. Unknown tracked rod IDs fall back to Basic. Copper, Gold, and Diamond use the Iron recipe layout with two matching ingots/gems replacing the iron nuggets. Netherite uses three Blaze Rods diagonally, one Netherite Ingot in the top-left slot, and two Gold Nuggets in the usual string slots, with no string. Casting without bait triggers a persistent client reminder above the HUD showing the bound bait key; it clears when bait is loaded in the menu, a baited rod is readied in the casting hand, or on death/disconnect. Upgraded tiers use the supplied art/rods sprites and a shared bobber silhouette recolored for their materials; Basic retains the vanilla red-and-white bobber. All ordinary rods use gray-white string line colors. Netherite has an orange/gold blaze line at 1.65 times the ordinary width. Editable bobber assets and PNG exports live in art/rods/bobbers.

## Rod setup, artifacts, and favorable water (first wave)

B opens the existing rod setup handler for a main-hand rod or, if there is none, an off-hand rod. Display the held rod's actual sprite on the left and one Fishing Bait slot plus Revelation, Fortune, and Anomaly slots on the right. Empty slots use subdued category silhouettes. Artifact stacks are removable equipment, saved separately from bait and vanilla enchantments in rod NBT; they are not permanent rod parts. Slots accept one artifact of the correct category only. Equipment and remaining bait are returned if normal rod durability breaks the rod. Existing loaded insect bait migrates to ordinary Fishing Bait without creating another stack.

Exactly twelve artifacts are implemented: Revelation (Old Angler's Map, Watersight Lens, Tide Reader, Specimen Whisperer), Fortune (Gilded Scale, Starfall Bead, Fortune Knot, Nightglass Charm), Anomaly (Twin Current Idol, Stillwater Hourglass, Second Chance Token, Borrowed Moment). Other previously discussed concepts remain future ideas. First three per category have recipes; fourth artifacts have a shared 1% successful-fishing reward roll and a shared 4% extra pool in dungeon, mineshaft, shipwreck-treasure, and buried-treasure chests. Existing chest loot is appended to, never replaced.

ArtifactBalance is the source of truth: Gilded +20% non-Common weight; Starfall +15% Epic+ weight; Knot +2% per successful catch below Rare, capped +30%, reset on Rare+; Nightglass +25% non-Common weight at night. Luck of the Sea adds +10% non-Common weight per level and multiplies with Fortune and spot bonuses after habitat eligibility. Bait adds no bonus. Lure only changes bite timing, and Unbreaking retains vanilla durability handling. These values are relative selection weights, not percentage-point catch chances.

Twin Current has a 20% bite roll for a second separately measured fish of the same species, awarded only on landing; bait and durability are spent once. Hourglass automatically lands a hooked fish after one second when its two-minute cooldown is ready. Second Chance prevents an otherwise terminal landing miss, grants ten seconds of extra fight time, and starts a three-minute cooldown. Borrowed Moment pauses a warning/surge for two seconds on a 90-second cooldown. Cooldowns and Knot streaks belong to the player, persist in the overworld save, and use monotonic overworld time; switching rods, dimensions, or reconnecting does not reset them.

Favorable water searches within three chunks of Overworld spawn when the server starts and within three chunks of active players as they explore. A chunk gets one shared 7.5% roll per Minecraft daylight day after finding usable water and can hold one spot. The placement budget is two chunks per dimension per tick. It uses only available full chunks and checks at most 256 heightmap columns per chunk. A minimum patch needs a clear 3x3 area of level, still water at least two blocks deep. Larger patches must fit their full footprint, including across already-loaded chunk boundaries, and stay separated from other patches. New spots have a 1.8-block radius, with a 30% chance to grow to 2.34 blocks if water allows. Narrow water falls back to 1.25 blocks. Daylight advances expire the previous day's patches, including when players wake after sleeping. The current day's rolls and yesterday's centers survive a reload, so rejoining cannot reroll a chunk or repeat yesterday's center. Legacy placement records are replaced on first load. Neither placement nor visibility requires a held rod.

A spot gives +25% non-Common weight and lifts both specimen measurements 15% of their remaining distance to the species maximum. Eligibility is unchanged, Fortune stacks multiplicatively, and measured bounds are never exceeded.

One-second, bounded server snapshots drive Revelation and nearby rendering. While a rod equipped with Old Angler's Map is held, a HUD arrow rotates relative to the player's facing direction and points toward the nearest active spot in the current dimension. The map arrow and active-bobber clue use their 16 x 16 PNGs without text. Lens opens a non-pausing five-row scrollable species panel with a remappable V key while equipped and targeting valid water; Escape or the same key closes it, Tide reports habitat/night/rain/open sky, and Whisperer shows approximate species length ranges. Water targeting is sixteen blocks and refuses unloaded ray-path chunks. Clients draw the existing animated water textures within 64 blocks and in the frustum. The block atlas plays their frame strips, and the renderer batches the surface with up to five rising bubble quads per patch within 32 blocks. Custom bubble art loads from textures/environment/favorable_water_bubble/bubble.png with vanilla bubble art as a fallback. The translucent tint, broken rim, and animated bubbles blend over the biome water. The layer disables depth writes and preserves framebuffer alpha. The matching editable art lives in art/artifacts and art/water. Fishing Bait initially reuses the existing Grub sprite.
Water Insight protocol v6 adds the targeted block position and includes the Minecraft daylight day, a bounded list of centers and radii, a bobber-bound bonus indicator and remaining Hourglass cooldown ticks. The overlay sits above the rendered water surface. Before a bite, being inside the spot shows bonuses ready; after a bite it shows only the bonus actually captured for the specimen, retaining the applied clue if the fish later moves or the spot expires. Retrieval, a new bobber, and dimension changes cannot inherit stale clues. RodBend and FishingRodItemRendererMixin are deleted; no custom rod vertex deformation remains.

Rod Setup's empty bait slot uses the actual bait silhouette and a hover-only Bait label; it contains no bait crafting instruction. The bait journal section shows only Fishing Bait, while the existing any-three-insect recipe and foraging rules remain unchanged. The journal has a simple Artifacts tab with twelve selectable icons, effects, synchronized shapeless recipes for craftable items, and loot sources for the other three. Lens uses the complete server-provided eligible list, localized names, and real fish item sprites in its 192 x 160 panel. Wheel input scrolls one row and never changes the hotbar; target changes reset scrolling, and invalid water or unequipping closes the panel. The Map icon appears only while it has an active spot to point to.

Hourglass cooldown is 2,400 ticks (two minutes). Show its remaining m:ss beneath the equipped icon in the HUD and setup screen, using one-second server snapshots with local interpolation. Existing unversioned five-minute deadlines are shortened once by 3,600 ticks, preserving activation time; versioned snapshots prevent repeat migration. Gameplay cooldown ownership remains per player in monotonic overworld time.

Pull tuning: ordinary length cutoff 64 cm (formerly 80), acceleration 0.024 blocks/tick squared and speed cap 0.060 blocks/tick (both +20%); rarity minimums, limits, and crouching reduction stay unchanged. Full-tension snap grace is 750 ms minus 90 ms per rarity tier, rounded up to server ticks. Release still clears consecutive full-tension time.

FishingParticles registers the existing reeled:fishing_pull resource on both sides. FishingPullParticle is client-only and reuses the twelve supplied frames for 24 ticks at native colors. Emit at most two ankle-level puffs per six ticks only when authoritative fight pull actually adds local velocity on the ground; decreased/minimal particle settings throttle/disable emission. No new networking, gameplay changes, or redrawn assets are needed.
