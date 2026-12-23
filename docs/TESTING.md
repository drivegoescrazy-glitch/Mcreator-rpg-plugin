# Testing and verification report

This report lists what was actually executed for version 1.0.0 and what could not be executed in the build environment. The environment is a headless Linux container (3.8 GB RAM, no X display, no Xvfb, no X11 client libraries), so no MCreator window and no Minecraft client window could be opened.

## Summary

| Check | Result |
| --- | --- |
| Plugin Java sources compile against MCreator 2026.3 libraries (`--release 21`) | Pass |
| Standalone logic tests (accumulator, formatting, validator, config store, data generator) | Pass (46 checks) |
| FreeMarker rendering with MCreator's FreeMarker 2.3.35 (runtime templates, fallback data template, 24 procedure snippet variants) | Pass |
| Plugin loaded by real MCreator 2026.3.51715 `PluginLoader` | Pass (`rpg_stats` v1.0.0, no failed plugins) |
| Real MCreator `GeneratorConfiguration("neoforge-1.21.1")` loads plugin `generator.yaml` | Pass (buildfileversion 21.1.265, 8 base templates merged) |
| All templates and procedure templates resolve from the plugin zip | Pass |
| Real MCreator `Generator.generateBase(true)` on a new `testmod` workspace using the example config | Pass (no errors, no warnings, import formatting done) |
| Generated files compile against NeoForge 21.1.265 (ModDevGradle `compileJava`) | Pass (`BUILD SUCCESSFUL`) |
| NeoForge 21.1.265 dedicated server runtime test with the MCreator-generated files | Pass (`RESULT: PASS (77 checks)`, server exit 0) |
| Interactive MCreator GUI editor and plugin manager UI | Not run (no display) |
| Minecraft client in-game view of tooltips | Not run (no display); tooltip lines were verified on the dedicated server JVM |
| Clicking Build inside MCreator on a full GUI workspace | Not run (no display); generation, compile and runtime were run separately with real MCreator classes |

## 1. Plugin compilation

`tools/build_plugin.sh` compiles all `plugin/src/main/java` sources with MCreator's bundled `javac` against `lib/*` (MCreator 2026.3.51715) with `--release 21`, converts runtime sources into FreeMarker templates and builds `dist/rpg-stats-plugin-1.0.0.zip` (124 KB). The archive has `plugin.json` at the root, classes under `net/mcreator/rpgstats/`, resources under `lang/`, `procedures/` and `neoforge-1.21.1/`, as required by MCreator's `DynamicURLClassLoader`.

## 2. Standalone logic tests (46 checks)

Executed with the compiled plugin classes and a small assertion driver. Covered:

- `RpgStatAccumulator`: base, additive sum, multiplicative product, clamping at 0, `merge` producing `(100 + 10 + 20 + 5) * 1.65 * 1.5 = 334.125`, unknown stat returns 0.
- `RpgStatFormat`: decimal rounding, percent suffix, stat line text such as `❁ Damage: 149`.
- `RpgConfigValidator` and `RpgDefaults`: default configuration is valid; validation errors for duplicate/unknown IDs, bad colours, unknown stat references, invalid resource locations, multiplicative `<= -100`, decimals out of range; normalization of default lists.
- `RpgConfigStore`: roundtrip save/load, missing file creates defaults, corrupt JSON is backed up to `config.json.bak` and defaults restored, invalid semantic config is not saved.
- `RpgDataGenerator`: generated `RpgStatsData.java` contains the configured stats, items, reforges, tooltip and combat flags and the mod ID.

## 3. Template rendering

With MCreator's own FreeMarker 2.3.35 library, the build's rendered templates were processed directly:

- All 7 runtime templates (`RpgStatAccumulator`, `RpgStatFormat`, `RpgStatsRegistry`, `RpgStatsEngine`, `RpgReforges`, `RpgTooltips`, `RpgStatsEvents`) and the fallback `rpgstats_data.java.ftl` render without errors.
- All 12 procedure templates were rendered in two input variants (event itemstack and concrete item), 24 snippets in total; the rendered snippets compile together with the runtime.

## 4. Real MCreator 2026.3 plugin loading (headless)

A headless harness started MCreator 2026.3.51715's own classes (`PluginLoader`, `PreferencesManager`, `L10N`, `BlocklyLoader`, `GeneratorConfiguration`, `TemplateGeneratorConfiguration`) with `MCREATOR_PLUGINS_FOLDER` pointing to the built zip. Output:

```text
MCreator version: 2026.3.51715 - 202600351715 versionlong=202600351715 majorlong=2026003 snapshot=false
failed plugins: []
plugin: rpg_stats v1.0.0 java=true failure=null
loaded plugins: 8
rpg_stats java class: net.mcreator.rpgstats.RpgStatsPlugin info=Hypixel SkyBlock RPG Statistics System 1.0.0
procedure resources visible: 13 -> [procedures/$rpgstats.json, procedures/rpgstats_add_item_upgrade.json, ...]
L10N.t(rpgstats.tab.title) = RPG Statistics
L10N.t(blockly.block.rpgstats_get_item_stat) = Get RPG stat %2 of item %1
generator buildfileversion=21.1.265
rpgstats base templates merged: 8
  rpgstats/rpgstats_data.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatsData.java
  rpgstats/RpgStatAccumulator.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatAccumulator.java
  rpgstats/RpgStatFormat.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatFormat.java
  rpgstats/RpgStatsRegistry.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatsRegistry.java
  rpgstats/RpgStatsEngine.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatsEngine.java
  rpgstats/RpgReforges.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgReforges.java
  rpgstats/RpgTooltips.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgTooltips.java
  rpgstats/RpgStatsEvents.java.ftl -> @SRCROOT/@BASEPACKAGEPATH/rpgstats/RpgStatsEvents.java
template resolved: rpgstats/rpgstats_data.java.ftl
template resolved: rpgstats/RpgStatsEngine.java.ftl
template resolved: rpgstats/RpgReforges.java.ftl
template resolved: rpgstats/RpgStatsEvents.java.ftl
template resolved: rpgstats/RpgStatsRegistry.java.ftl
template resolved: rpgstats/RpgTooltips.java.ftl
template resolved: rpgstats/RpgStatAccumulator.java.ftl
template resolved: rpgstats/RpgStatFormat.java.ftl
procedure template resolved: rpgstats_get_player_stat.java.ftl
procedure template resolved: rpgstats_apply_reforge.java.ftl
procedure template resolved: rpgstats_add_player_modifier.java.ftl
HARNESS OK
```

This confirms the plugin metadata, `supportedversions` check, Java plugin instantiation, toolbox procedure resources, translation bundle, generator YAML merge and template resolution in the real MCreator loader.

## 5. Real MCreator 2026.3 code generation

Using the same headless setup, a new workspace was created with `Workspace.createWorkspace` (`testmod.mcreator`, mod ID `testmod`, package `com.example.testmod`, generator `neoforge-1.21.1`, version `1.0.0`, all required workspace settings filled) and `examples/rpgstats-example-config.json` was copied to `<workspace>/rpgstats/config.json`. Then `Generator.generateBase(true)` was executed (formatting and import organisation enabled):

```text
generator loaded: neoforge-1.21.1
workspace folder: /tmp/mcharness/workspace
generator: neoforge-1.21.1 config buildfile=21.1.265
generateBase(true) returned normally
```

No `ERROR` or `WARN` lines were logged. Generated files:

- `src/main/java/com/example/testmod/TestmodMod.java`
- `src/main/java/com/example/testmod/rpgstats/RpgStatsData.java` (260 lines, config-driven)
- `src/main/java/com/example/testmod/rpgstats/RpgStatsEngine.java` (282 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgReforges.java` (155 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgStatsEvents.java` (113 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgStatAccumulator.java` (88 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgTooltips.java` (68 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgStatFormat.java` (40 lines)
- `src/main/java/com/example/testmod/rpgstats/RpgStatsRegistry.java` (38 lines)
- `src/main/resources/META-INF/neoforge.mods.toml`, `pack.mcmeta`, `assets/testmod/lang/en_us.json`

All files start with `package com.example.testmod.rpgstats;`, contain no leftover FreeMarker placeholders (`${package}`, `__PACKAGE__`, `${modid}`) and `RpgStatsData.java` contains `MODID = "testmod"` and the configured stats/items/reforges. This also verifies that the plugin's `ModifyTemplateResultEvent` listener replaces the fallback template output with the configuration-driven data class inside the real generator.

## 6. Compilation of the generated files

The eight MCreator-generated `rpgstats/*.java` files were copied unchanged into a NeoForge 21.1.265 ModDevGradle test project (`com.example.testmod.rpgstats`) and compiled:

```text
CI=true JAVA_HOME=/tmp/jdk21 PATH=/tmp/jdk21/bin:$PATH bash gradlew compileJava --no-daemon --console=plain
BUILD SUCCESSFUL in 7s
```

The project uses NeoForge `21.1.265` for Minecraft `1.21.1`; the compile runs with `CI=true` (no decompilation) on Java 21.

## 7. Dedicated server runtime test (77 checks)

The same generated files were run on a real NeoForge 21.1.265 dedicated server (`gradlew runServer`, flat test world) together with `tools/verify/RpgRuntimeTest.java` (package `com.example.testmod.probe`), which executes in `ServerStartedEvent` and writes `runtime-test-result.txt` with the final `RESULT:` line. Result:

```text
RESULT: PASS (77 checks)
SERVER_EXIT=0
```

Checks performed against the example configuration:

- **Attachment registration**: `testmod:player_modifiers` attachment type exists.
- **Items and default reforge**: diamond sword base damage 120; default reforge is `sharp` (name `Sharp`); `canApplyReforge(sword, "sharp")` true; `heavy` not applicable to a sword; applying an inapplicable reforge returns false and leaves the reforge unchanged.
- **Remove reforge**: `removeReforge` returns true and the active reforge becomes empty (explicit none marker; default reforge is not applied again).
- **Apply reforge + enchantment + upgrades**: applying `fierce`, Sharpness I (+5 damage), an additive damage upgrade (+10) and a multiplicative damage upgrade (+10%) gives 148.5 final damage (`(120 + 5 + 10) * 1.10`); the stack's `minecraft:custom_data` contains `rpgstats_reforge = fierce`, `rpgstats_upgrades.additive.damage = 10` and `rpgstats_upgrades.multiplicative.damage = 10`.
- **Tooltip lines**: `RpgTooltips.buildLines(sword)` returns exactly 5 lines: `✦ Fierce`, `❁ Damage: 149`, `❁ Strength: 68`, `☣ Crit Chance: 12%`, `☠ Crit Damage: 50%`; the reforge line is bold, stat lines are not italic, stat colours are `0xFF5555` (damage) and `0x5555FF` (crit chance), and the percent stats carry `%`.
- **Clear upgrades**: `clearUpgrades` removes the upgrade tag.
- **Armor**: Heavy applied to a diamond helmet gives defense 50 (`25 + 10 + 15`) and health 50 (`40 + 5 + 5`).
- **Player combined stats**: on a `FakePlayer` with a diamond helmet, a diamond sword in the main hand and golden apples in two inventory slots, `getPlayerStat` returns damage 143 (sword with default Sharp: `120 + 8 + 15`), strength 50, crit chance 20 (`10 + 5 + 5`), crit damage 55 (`35 + 10 + 10`), defense 25, health 40, intelligence 40 (`10 + 15 + 15`), unknown stat 0.
- **Player modifiers**: adding `+10` additive damage and `+20%` multiplicative damage gives `(143 + 10) * 1.2 = 183.6`; unknown stat rejected; positive multiplicative modifier accepted; multiplicative `-100` and `-150` rejected; removing by source removes exactly that source's modifiers and returns the count; second removal returns 0; clearing with no modifiers returns 0.
- **Health attribute**: health 40 -> max health attribute 60 (`20 + 40`); with a +15 health modifier -> 75; after removing the modifier -> 60.
- **Combat handler**:
  - guaranteed critical hit: `(100 + 143) * (1 + 0.35) = 328.05`;
  - no critical hit: `100 + 143 = 243.0`;
  - defense 25 on 100 incoming damage: `100 * 100 / 125 = 80.0`;
  - no defense: 10 damage stays 10.0;
  - zero damage stays zero.

The full log of the server test is not part of this repository; the test driver is at `tools/verify/RpgRuntimeTest.java`.

## 8. Not verified and known limits

- **Interactive GUI**: the **RPG Statistics** tab, its dialogs, the plugin manager and MCreator's **Build** button were not clicked in a graphical MCreator window. The container has no X display, no Xvfb and no X11 libraries, and MCreator's Swing UI requires a display. The UI classes compile against the real MCreator 2026.3 jars and use documented APIs (`AbstractWorkspacePanel`, `addVerticalTab`, `disposePanel`, Swing components), and the editor's underlying config/validator/generator logic is covered by the logic tests, but the visual layout and interactive dialogs are unverified in a live window.
- **In-game client tooltip rendering**: the dedicated server run verifies tooltip line construction with real `ItemStack` data, colours, bold/italic flags and ordering through the generated `RpgTooltips` class. The `ItemTooltipEvent` listener is registered by `@EventBusSubscriber` and included in the compiled mod, but actual rendering in a Minecraft client was not viewed.
- **Full MCreator Gradle build**: the generated sources were compiled and run in a separate NeoForge 21.1.265 ModDevGradle project, not through MCreator's own "Build" Gradle workspace action, because opening/building a workspace in the MCreator GUI was not possible.
- **Other generators**: only `neoforge-1.21.1` was implemented and tested. Forge, Fabric, 26.x generators and datapacks are not supported by this version.

Fixes made during verification:

- The runtime test initially rejected a positive multiplicative player modifier of `+5`; the intended rule is that only multiplicative values `<= -100` are rejected. The test assertion was corrected and the test suite reran with 77 passing checks.
- NeoForge 21.1 requires the attachment builder's serialization lambda to be cast to `Supplier<CompoundTag>` to resolve the overload; this is handled in `RpgStatsRegistry` and confirmed by the successful server startup with attachment registration.
