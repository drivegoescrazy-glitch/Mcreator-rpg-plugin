# Testing and verification report

This report lists what was executed for version 1.3.0 and what could not be executed in the build environment. The environment is a headless Linux container (no X display, no Xvfb), so no MCreator window, no browser window and no Minecraft client window could be opened.

## Summary

| Check | Result |
| --- | --- |
| Plugin Java sources compile against MCreator 2026.3 libraries (`--release 21`) and zip 1.3.0 is built | Pass (`dist/rpg-stats-plugin-1.3.0.zip`, 185,070 bytes) |
| Designer/config/validator/generator logic checks (`DesignerLogicTest`) | Pass (232 checks) |
| HTML weapon designer checks in Node.js 24 with jsdom 25 | Pass (159 checks) |
| Real MCreator 2026.3 `PluginLoader` loads plugin zip 1.3.0 without failures | Pass |
| Headless real MCreator import test with a lore/ability/reforgeable design | Pass (122 checks) |
| NeoForge 21.1.265 dedicated server runtime test with generated runtime files and example config | Pass (`RESULT: PASS (144 checks)`, server exit 0) |
| Interactive Swing editor UI, real browser view of the HTML designer, click-through of **Import weapon design...** in a running MCreator window | Not run (no display) |
| Minecraft client in-game view of tooltips, creative inventory tooltip and vanilla textures | Not run (no display); tooltip lines, colours and the creative tab line filter were verified on the dedicated server JVM |

## 1. Plugin build

`tools/build_plugin.sh` compiled all plugin sources and built `dist/rpg-stats-plugin-1.3.0.zip` (185,070 bytes). The archive contains `plugin.json` (version 1.3.0), the `net/mcreator/rpgstats/*` classes, `designer/weapon-designer.html` (81,506 bytes, identical to `dist/rpg-weapon-designer.html`) and the runtime templates, including `neoforge-1.21.1/templates/rpgstats/rpgstats_data.java.ftl` with `SHOW_REFORGEABLE_LINE` and the `lore`/ability fields of `ItemDef`.

The JavaScript of `designer/weapon-designer.html` passes `node --check`.

## 2. Designer and import logic (232 checks)

Executed with the compiled plugin classes and the MCreator libraries:

- **Defaults:** `showRarityLine`, `showReforgeLine` and `showReforgeableLine` are true; the default `attack_speed` stat has name `Attack Speed`, symbol `⚔`, colour `#FFFF55`, percent flag and order 45; the example `minecraft:bow` has the Terminator values (damage 310, strength 50, crit damage 250, attack speed 40, 6 lore lines including `{gold}Shortbow: Instantly shoots!`, ability `Salvation` / `LEFT CLICK`, 3 description lines, cost `Soulflow Cost` / `1⸎`, cooldown `0.25s`, reforgeable true); the example `minecraft:nether_star` is not reforgeable; `ItemDefinition.copy()` copies the new fields.
- **Validator:** lore capped at 20 lines and 200 characters per line, blank lines removed and lines trimmed; ability name 64, activation 32, description 20 lines × 200 characters, cost label and value 48, cooldown 32 characters; null lore/ability values become empty lists and strings; `reforgeable` is kept. An old 1.2.0 configuration (without the new tooltip toggle, lore, ability or reforgeable fields) loads with `showRarityLine = true`, `showReforgeableLine = true`, empty lore/ability and `reforgeable = true`. The example configuration validates without errors.
- **Config store:** an empty workspace creates the default configuration; a configuration with lore, ability fields and `reforgeable = false` survives a save/load roundtrip; the saved JSON contains `showReforgeableLine`, `showRarityLine`, `lore`, `abilityName` and `reforgeable`.
- **`WeaponDesign.parse`:** parses lore arrays and newline-separated lore strings, ability objects with list or string descriptions, `reforgeable`, string and object rarities, textures (normalized to lowercase without `minecraft:`/`item/`), stat values as numbers or strings; old design files without the new fields get `reforgeable = true` and empty lore/ability; `parseLines` caps at 20 lines × 200 characters; empty text, bad JSON, wrong format, future version and missing/empty items are rejected with `IllegalArgumentException`.
- **`DesignApplier.apply`:** adds the `mana_regen` stat and `MYTHIC_PLUS` rarity, creates `testmod:frost_bow` / `FrostBow` with category `BOW`, rarity `MYTHIC_PLUS`, stats, all lore/ability fields and `reforgeable = false`; the normalized spec keeps the texture `diamond_sword`; re-applying warns that the definition was updated and adds no duplicates; an unknown default reforge and an invalid texture produce warnings and are ignored; an item with an invalid rarity is rejected; long lore and ability values are capped.
- **`RpgDataGenerator`:** generates `RpgStatsData.java` from the example configuration, compiles it together with `RpgStatFormat.java` with the JDK compiler, loads the classes and checks: `SHOW_RARITY_LINE = true`, `SHOW_REFORGEABLE_LINE = true`, `SHOW_REFORGE_LINE = true`, `SHOW_ZERO_STATS = false`; stat order contains `attack_speed` between `crit_damage` and `defense`; `minecraft:bow` has all stats, 6 lore lines, ability fields and `reforgeable = true`; `minecraft:nether_star` has `reforgeable = false`; `minecraft:diamond_sword` keeps `reforgeable = true` and an empty lore list; `RpgStatFormat.buildStatLine` returns `❁ Damage: +310`, `☠ Crit Damage: +250%`, `⚔ Attack Speed: +40%` and `❁ Damage: +149` (148.5 rounded); `formatSignedValue` returns `-25` for negative and `+0` for zero; `quote` escapes quotes, backslashes, newlines and non-ASCII characters.

## 3. HTML weapon designer (159 checks)

The script and markup of `designer/weapon-designer.html` were loaded with jsdom 25 in Node.js 24 and exercised through the DOM (no console or script errors during the whole run):

- **Defaults:** the page opens with the Terminator example: name `Terminator`, registry `terminator`, category `BOW`, rarity `LEGENDARY` (`#ffaa00`), texture `minecraft:bow`, damage 310, strength 50, crit damage 250, attack speed 40, 6 lore lines, ability `Salvation` / `LEFT CLICK` / 3 description lines / `Soulflow Cost` `1⸎` / `0.25s`, reforgeable true; `crit_chance` is disabled and not exported; the exported `stats` array contains the `Attack Speed` (`⚔`) definition.
- **Preview:** the live preview produces exactly these lines in order: `Terminator`, `❁ Damage: +310`, `❁ Strength: +50`, `☠ Crit Damage: +250%`, `⚔ Attack Speed: +40%`, the 6 lore lines, `Ability: Salvation LEFT CLICK`, the 3 description lines, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`, `This item can be reforged!`, an empty spacer line and `LEGENDARY BOW`. Colour checks: ability header gold `#ffaa00`, activation bold yellow `#ffff55`, cost value dark aqua `#00aaaa`, cooldown green `#55ff55`, reforgeable line dark gray `#555555`, rarity line bold gold, gray stat label with stat-coloured signed value, lore markup segments (`{dark_gray}`/`{green}`, `{red}`, `{gray}`/`{aqua}`).
- **Markup parser:** named colours, `{bold}`, `{reset}`, `{#rrggbb}` and unknown tags kept as plain text.
- **Weapon, texture and rarity controls:** the registry name follows the weapon name until it is edited manually; the element badge follows the registry name; generated vs vanilla texture toggle hides/shows the vanilla panel and exports `""` or `minecraft:<name>`; the selected texture, custom texture ID and hint update; rarity chips select a rarity, the rarity editor changes name and colour, the active chip colour updates, a new rarity can be added and selected, a rarity can be deleted and **Reset** restores `LEGENDARY`.
- **Statistics:** enabling `crit_chance` adds it to the export and preview (`☣ Crit Chance: +15%`); the options panel opens, edits name/symbol/colour/decimals/order and the preview shows `✦ Base Damage: +12.3` in the new colour; a new stat `Mana Regen` (`✎`, percent) is added, shown as `✎ Mana Regen: +13%` and removed.
- **Lore, ability and reforgeable:** lore text is trimmed and blank lines removed; an empty ability name hides the ability block; the activation is upper-cased; an empty cost label hides the cost line; unchecking **Reforgeable** hides `This item can be reforged!` and exports `false`; the colour-tag button inserts `{aqua}` into the lore textarea.
- **Export and load:** the export button starts one download named `<registryName>.rpgstats.json` and shows the success status; the top and mobile export buttons also work; a complete design (`Frost Bow`, custom texture `minecraft:feather`, rarity `EPIC`, lore, ability, `reforgeable = false`, custom stat `mana_regen` with decimals 1) loads into every field and round-trips through export; an old design without lore/ability/reforgeable/texture loads with empty lore/ability, `reforgeable = true` and the generated icon; invalid format and empty items throw.
- **Mobile and reset:** the mobile **Preview** button opens the bottom sheet (`body.preview-open`, `aria-expanded = true`), the backdrop and the close button close it; **Reset** restores the Terminator example; the page contains the two mobile media queries (`980px`, `640px`), `viewport-fit=cover`, the mobile bar styles and 16px input font size, and no external URLs.

The page layout and the mobile look were not viewed in a real browser (no browser binary or display in the environment).

## 4. Real MCreator 2026.3 plugin loading and import (122 checks)

A headless harness started MCreator 2026.3.51715's own classes (`PluginLoader`, `PreferencesManager`, `L10N`, `BlocklyLoader`, `ModElementTypeLoader`, `GeneratorConfiguration`) with `MCREATOR_PLUGINS_FOLDER` pointing to the built zip 1.3.0:

```text
failed plugins: []
ok: plugin loaded without failures
rpg_stats version: 1.3.0
generator loaded: neoforge-1.21.1 (Minecraft 1.21.1, buildfileversion 21.1.265)
item mod element type loaded
```

A new workspace was created with `Workspace.createWorkspace` (`testmod.mcreator`, mod ID `testmod`, package `com.example.testmod`, generator `neoforge-1.21.1`), the example configuration was copied to `<workspace>/rpgstats/config.json` and loaded without warnings or recovery.

Design imported: **Storm Bow**, registry `storm_bow`, category `BOW`, rarity `LEGENDARY`, texture `minecraft:bow`, `reforgeable: false`, 2 lore lines (`{dark_gray}Shot Cooldown: {green}0.5s`, `{red}☠ Requires Enderman Slayer 7.`), ability `Salvation` / `LEFT CLICK` with one description line, `Soulflow Cost` `1⸎`, cooldown `0.25s`, damage 310 and a new `mana_regen` stat (5).

- `WeaponDesign.parse` and `DesignApplier.apply` returned no errors and no warnings; the item definition `testmod:storm_bow` was saved to `rpgstats/config.json` with the lore lines, all ability fields and `reforgeable = false`, and loaded back from disk with the same values; the `mana_regen` stat was added.
- `McItemCreator.create(null, workspace, imported)` returned `generated = true`, an empty note and `textureName = minecraft:bow`; no PNG texture file was created.
- The mod element `StormBow` exists in the workspace (type `item`, registry name `storm_bow`), `getMCItems()` returns `CUSTOM:StormBow`, and the element loads back as `net.mcreator.element.types.Item` with name `Storm Bow`, texture `minecraft:bow`, model `Normal`, creative tab `COMBAT`, attack damage 2.0 and attack speed 1.5.
- The real MCreator generator produced `StormBowItem.java`, `assets/testmod/models/item/storm_bow.json` (parent `item/generated`, layer0 `minecraft:item/bow`), the `en_us.json` entry and `rpgstats/RpgStatsData.java`.
- The generated `RpgStatsData.java` (written by the plugin's real generator hook, not the fallback template) contains `"testmod:storm_bow"`, both lore lines as `.lore.add(...)` calls, `.abilityName = "Salvation"`, the activation, description, cost label/value and cooldown assignments, `.reforgeable = false`, a `mana_regen` stat line, `SHOW_REFORGEABLE_LINE = true`, `SHOW_RARITY_LINE = true`, and the example Terminator bow and non-reforgeable `minecraft:nether_star`.
- Importing the same design again returns the "already exists" note and keeps one `StormBow` element.

The generated `StormBowItem.java` was not compiled separately in this harness (the previous 1.2.0 report compiled the analogous item class against NeoForge; the item element settings did not change in 1.3.0).

## 5. Dedicated server runtime test (144 checks)

The generated runtime files (`com.example.testmod.rpgstats.*`), `RpgStatsData.java` generated from `examples/rpgstats-example-config.json` with `RpgDataGenerator`, and `tools/verify/RpgRuntimeTest.java` were run on a real NeoForge 21.1.265 dedicated server (ModDevGradle 2.0.78, Gradle 8.10.2, Temurin JDK 21):

```text
compileJava: BUILD SUCCESSFUL
RESULT: PASS (144 checks)
SERVER_EXIT=0
```

New and changed tooltip checks:

- **Sword (`RpgTooltips.buildLines`):** 8 lines: `✦ Fierce`, `❁ Damage: +149`, `❁ Strength: +68`, `☣ Crit Chance: +12%`, `☠ Crit Damage: +50%`, `This item can be reforged!`, an empty spacer line, `LEGENDARY SWORD`.
  - reforge line bold; reforgeable line colour `#555555` and not bold; rarity line bold `#FFAA00`;
  - stat line base colour gray `#AAAAAA` with three parts (`❁ `, `Damage: `, `+149`), symbol and value coloured `#FF5555` (`Crit Chance` `#5555FF`), not italic;
  - `RpgStatFormat.formatSignedValue` gives `-25` for negative values and `+0` for zero; `buildStatLine` gives `❁ Damage: +310`.
- **Full sword tooltip through `ItemTooltipEvent`:** 10 lines: `Diamond Sword` (name recoloured `#FFAA00`, not italic), `✦ Fierce`, `❁ Damage: +149`, `❁ Strength: +68`, `☣ Crit Chance: +12%`, `☠ Crit Damage: +50%`, `Sharpness I`, `This item can be reforged!`, an empty spacer line, `LEGENDARY SWORD`. No vanilla attribute lines; the original stack keeps visible attribute modifiers; an `Iron Sword` without RPG statistics keeps its vanilla tooltip with `When in Main Hand`.
- **Terminator bow (`minecraft:bow`):** 19 lines:
  `❁ Damage: +310`, `❁ Strength: +50`, `☠ Crit Damage: +250%`, `⚔ Attack Speed: +40%`, `Shot Cooldown: 0.5s`, `Shoots 3 arrows at once.`, `Can damage endermen.`, `Divides your Crit Chance by 4!`, `Shortbow: Instantly shoots!`, `☠ Requires Enderman Slayer 7.`, `Ability: Salvation LEFT CLICK`, `Can be cast after landing 3 hits.`, `Shoot a beam, penetrating up to 5 enemies.`, `The beam always crits.`, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`, `This item can be reforged!`, an empty line, `LEGENDARY BOW`.
  - lore colours: dark gray label `#555555` with green value `#55FF55`; gray text with aqua number `#55FFFF`; red warning lines `#FF5555`; gold Shortbow line `#FFAA00`;
  - ability header gold `#FFAA00` with bold yellow activation `#FFFF55`; description markup gold number; cost line dark gray label with dark aqua value `#00AAAA`; cooldown line dark gray label with green value `#55FF55`;
  - full bow tooltip: 20 lines (`Bow` name in `#FFAA00`, the 16 top lines, `This item can be reforged!`, spacer, `LEGENDARY BOW`), no attribute lines.
- **Non-reforgeable item (`minecraft:nether_star`, `reforgeable = false`):** `❁ Strength: +5`, `SPECIAL ACCESSORY` — no `This item can be reforged!` line and no spacer.
- **Markup parser:** unknown tags stay as plain text (`A {nope} B`); `{red}X{bold}Y{reset}Z` yields the text `XYZ`, three styled segments, red first, bold second, base gray without bold third; `{#12ab34}hex` uses colour `#12AB34`.
- **Creative tab line filter:** the 1.2.0 checks still pass (`RpgClientEvents.isCreativeTabLine` detects a blue `Combat` line, keeps unstyled lines, non-blue lines, other blue lines and the RPG reforge/rarity lines).
- **Unchanged checks that still pass:** attachment registration, default reforge, reforge application/removal, upgrades, enchantment bonuses, armour, player stats, modifiers, health attribute, combat damage, critical hits and defense reduction.

## 6. Not verified and known limits

- **Interactive GUI and real browser view:** the Swing **RPG Statistics** tab, the redesigned item dialog (lore/ability/reforgeable fields) and the `weapon-designer.html` page were not opened in a window or browser; the build environment has no display. The plugin classes compile against the real MCreator 2026.3 libraries and the designer script/markup passed the jsdom checks in section 3, but visual layout, mobile rendering and the file chooser click path are unverified.
- **In-game client tooltip rendering:** the dedicated server test fires the real `ItemTooltipEvent` through `ItemStack.getTooltipLines`, so line order, text, colours and hidden attribute lines are verified at the data level. The client-side creative inventory tab line removal and the in-game look were not viewed in a Minecraft client window.
- **Full MCreator Gradle build:** the runtime and test were compiled and run in a separate NeoForge 21.1.265 ModDevGradle project, not through MCreator's GUI **Build** button.
- **Other generators:** only `neoforge-1.21.1` is implemented and tested.

Fixes made during verification:

- The designer category select did not mark `BOW` as selected, so the default example initially exported `SWORD`; `selected` was added to the `BOW` option.
- Loading a design with rarity `EPIC` lowercased the rarity ID to `epic`; a separate uppercase rarity ID normalizer was added so existing rarities match.
- Loading a design without a `stats` array kept edited stat definitions from the previously loaded design; the merge now starts from the built-in defaults.
- The preview footer code was simplified so `This item can be reforged!` is always inserted before the spacer and rarity line.
- In `tools/verify/RpgRuntimeTest.java` the bow ability header index in the full tooltip was corrected from 10 to 11 (the item name is line 0).
