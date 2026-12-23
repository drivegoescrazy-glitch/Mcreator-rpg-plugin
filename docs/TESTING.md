# Testing and verification report

This report lists what was executed for version 1.1.0 and what could not be executed in the build environment. The environment is a headless Linux container (no X display, no Xvfb), so no MCreator window, no browser window and no Minecraft client window could be opened.

## Summary

| Check | Result |
| --- | --- |
| Plugin Java sources compile against MCreator 2026.3 libraries (`--release 21`) and zip 1.1.0 is built | Pass |
| Designer/import logic checks (parser, applier, config roundtrip, texture) | Pass (35 checks) |
| Real MCreator 2026.3 `PluginLoader` loads plugin zip 1.1.0 without failures | Pass |
| Headless real MCreator import test: design file to config + item element + generated files | Pass (34 checks) |
| Generated `EmberBladeItem.java` compiles against NeoForge 21.1.265 | Pass |
| NeoForge 21.1.265 dedicated server runtime test with generated runtime files | Pass (`RESULT: PASS (92 checks)`, server exit 0) |
| Interactive Swing editor UI, browser view of the HTML designer, click-through of **Import weapon design...** in a running MCreator window | Not run (no display) |
| Minecraft client in-game view of tooltips | Not run (no display); tooltip lines were verified on the dedicated server JVM |

## 1. Plugin build

`tools/build_plugin.sh` compiled all plugin sources and built `dist/rpg-stats-plugin-1.1.0.zip` (160 KB). The archive contains `plugin.json` (version 1.1.0), the new `net/mcreator/rpgstats/design/*` classes, `designer/weapon-designer.html` and the updated runtime templates (`RpgStatsEvents.java.ftl` uses `ItemAttributeModifiers.withTooltip(false)`). `dist/rpg-weapon-designer.html` is copied from `designer/weapon-designer.html`.

## 2. Designer and import logic (35 checks)

Executed with the compiled plugin classes and the MCreator libraries:

- `WeaponDesign.parse` accepts a valid `.rpgstats.json` (single item, multiple items, rarity as object or string) and rejects bad JSON, wrong `format`, wrong `version` and missing items.
- `DesignApplier.apply`:
  - derives `testmod:ember_blade` from `ember_blade` and `EmberBlade` from `Ember Blade`, `My Sword` to `my_sword` / `MySword`;
  - adds missing statistics and rarities, keeps existing ones, adds new categories;
  - rejects unknown stat IDs with an error;
  - reports an unknown default reforge as a warning;
  - config with the imported entries passes `RpgConfigValidator.validate` and survives a save/load roundtrip through `RpgConfigStore`.
- `ItemTexture.writePng` writes a valid 16x16 PNG in the rarity colour.
- Importing a design whose item element already exists returns the "already exists" note.

## 3. Real MCreator 2026.3 plugin loading and import (34 checks)

A headless harness started MCreator 2026.3.51715's own classes (`PluginLoader`, `PreferencesManager`, `L10N`, `BlocklyLoader`, `ModElementTypeLoader`, `GeneratorConfiguration`) with `MCREATOR_PLUGINS_FOLDER` pointing to the built zip 1.1.0:

```text
failed plugins: []
ok: plugin loaded without failures
generator loaded: neoforge-1.21.1
```

A new workspace was created with `Workspace.createWorkspace` (`testmod.mcreator`, mod ID `testmod`, package `com.example.testmod`, generator `neoforge-1.21.1`), the example configuration was copied to `<workspace>/rpgstats/config.json`, and a design file (`Ember Blade`, `ember_blade`, category `SWORD`, new rarity `MYTHIC+`, new stat `mana_regen`, damage 180, strength 40, mana_regen 12.5) was parsed, applied, validated and saved. Then `McItemCreator.create(null, workspace, imported)` was called.

The harness checked:

- `McItemCreator` created the texture (`src/main/resources/assets/testmod/textures/item/ember_blade.png`), stored `elements/EmberBlade.mod.json` and generated the files (`generated=true`, empty note);
- the mod element `EmberBlade` is in the workspace, type `item`, registry name `ember_blade`, listed in the item elements, and `workspace.containsModElement("EmberBlade")` is true;
- `modElement.getMCItems()` returns `CUSTOM:EmberBlade`, so the item is visible to MCreator item pickers and lists;
- the stored element loads back as `net.mcreator.element.types.Item` with name `Ember Blade`, rarity `EPIC`, melee damage 9.5, attack speed 1.6, durability 2000, stack size 1, texture `ember_blade`, model `Normal` and creative tab `COMBAT`;
- a second import reports "An item named EmberBlade already exists in MCreator and was not created again." and the item element count stays 1;
- the real generator produced `src/main/java/com/example/testmod/item/EmberBladeItem.java` (extends `Item`, durability 2000, `Rarity.EPIC`, `ATTACK_DAMAGE` modifier 8.5 and `ATTACK_SPEED` modifier -2.4), `assets/testmod/models/item/ember_blade.json` and `assets/testmod/lang/en_us.json` with `"item.testmod.ember_blade": "Ember Blade"`;
- `RpgStatsData.java` generated from the imported configuration contains `"testmod:ember_blade"`, `mana_regen` and `MYTHIC_PLUS`.

Result: `HARNESS RESULT: PASS (34 checks)`.

The generated `EmberBladeItem.java` in the harness has no import statements because MCreator's import organiser needs the Gradle project cache; in a normal MCreator workspace MCreator adds the imports. The same class with the standard imports (`EquipmentSlotGroup`, `LivingEntity`, `AttributeModifier`, `Attributes`, `Item`, `ItemStack`, `Rarity`, `ItemAttributeModifiers`, `BlockState`, static `BASE_ATTACK_DAMAGE_ID`/`BASE_ATTACK_SPEED_ID`) was added to the NeoForge 21.1.265 ModDevGradle test project and compiled successfully as part of the server run below.

## 4. Dedicated server runtime test (92 checks)

The MCreator-generated runtime files (`com.example.testmod.rpgstats.*`, configuration with `showRarityLine = true`) were run on a real NeoForge 21.1.265 dedicated server together with `tools/verify/RpgRuntimeTest.java`. Result:

```text
RESULT: PASS (92 checks)
SERVER_EXIT=0
```

New checks for the 1.1.0 tooltip changes:

- `RpgTooltips.buildLines(sword)` returns 6 lines: `✦ Fierce`, `❁ Damage: 149`, `❁ Strength: 68`, `☣ Crit Chance: 12%`, `☠ Crit Damage: 50%`, `LEGENDARY`. The rarity line is last, bold and `#FFAA00`; stat colours and formatting are unchanged.
- Full item tooltip of the same sword through `ItemStack.getTooltipLines` (which fires `ItemTooltipEvent`):

  ```text
  Diamond Sword
  ✦ Fierce
  ❁ Damage: 149
  ❁ Strength: 68
  ☣ Crit Chance: 12%
  ☠ Crit Damage: 50%
  Sharpness I
  LEGENDARY
  ```

  - the item name stays first, the reforge and statistic lines come directly below it;
  - the vanilla attribute lines (`When in Main Hand: ...`, `Attack Damage`, `Attack Speed`) are absent;
  - the enchantment line stays in its vanilla position between the stats and the rarity line;
  - the rarity line is at the bottom;
  - the original item stack still has `ATTRIBUTE_MODIFIERS.showInTooltip() == true`, so the modifiers still work in game;
  - an `Iron Sword` without RPG statistics keeps its normal tooltip including `When in Main Hand:`, `6 Attack Damage`, `1.6 Attack Speed`.

All 77 checks from 1.0.0 (attachment registration, default reforge, reforge application and removal, upgrades, enchantment bonuses, armor, player stats, modifiers, health attribute, combat damage, critical hits and defense) still pass.

## 5. Not verified and known limits

- **Interactive GUI and HTML designer**: the Swing **RPG Statistics** tab, its new **Import weapon design...** and **Save weapon designer HTML...** buttons, and the `weapon-designer.html` page were not opened in a window or browser. The build environment has no display. The plugin classes compile against the real MCreator 2026.3 libraries, the designer file is plain HTML/CSS/JavaScript, and the import logic was verified headlessly with real MCreator classes (section 3), but visual layout and the file chooser click path are unverified.
- **In-game client tooltip rendering**: the dedicated server test fires the real `ItemTooltipEvent` through `ItemStack.getTooltipLines` and checks the final line list, so ordering, hidden attribute lines and rarity placement are verified at the data level. A Minecraft client window was not viewed.
- **Full MCreator Gradle build**: generated files were compiled and run in a separate NeoForge 21.1.265 ModDevGradle project, not through MCreator's GUI **Build** button.
- **Other generators**: only `neoforge-1.21.1` is implemented and tested.

Fixes made during verification:

- NeoForge 21.1.265 / Minecraft 1.21.1 names the method `ItemAttributeModifiers.withTooltip(boolean)` (not `withShowInTooltip`); `RpgStatsEvents` was corrected and compiled.
- `McItemCreator` now generates the item through the workspace generator even when no `MCreator` window instance is passed, and rewrites the language files after element generation so the item name is present in `en_us.json` immediately.
- The runtime test expected 7 tooltip lines, but the test sword has Sharpness I, so the correct full tooltip has 8 lines (the enchantment line is kept between the stats and the rarity line); the assertion was corrected.
