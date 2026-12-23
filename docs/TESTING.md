# Testing and verification report

This report lists what was executed for version 1.2.0 and what could not be executed in the build environment. The environment is a headless Linux container (no X display, no Xvfb), so no MCreator window, no browser window and no Minecraft client window could be opened.

## Summary

| Check | Result |
| --- | --- |
| Plugin Java sources compile against MCreator 2026.3 libraries (`--release 21`) and zip 1.2.0 is built | Pass (`dist/rpg-stats-plugin-1.2.0.zip`, 168,795 bytes) |
| Designer/import logic checks (parser, applier, vanilla texture validation, config roundtrip, texture) | Pass (41 checks) |
| HTML weapon designer script checks (vanilla texture selection, export, load, reset) in Node with a DOM stub | Pass (18 checks) |
| Real MCreator 2026.3 `PluginLoader` loads plugin zip 1.2.0 without failures | Pass |
| Headless real MCreator import test: generated-icon item and vanilla-texture item | Pass (48 checks) |
| Generated item classes (`EmberBladeItem.java`, `FrostBladeItem.java`) compile against NeoForge 21.1.265 | Pass |
| NeoForge 21.1.265 dedicated server runtime test with generated runtime files | Pass (`RESULT: PASS (98 checks)`, server exit 0) |
| Interactive Swing editor UI, real browser view of the HTML designer, click-through of **Import weapon design...** in a running MCreator window | Not run (no display) |
| Minecraft client in-game view of tooltips, creative inventory tooltip and vanilla textures | Not run (no display); tooltip lines and the creative tab line filter were verified on the dedicated server JVM |

## 1. Plugin build

`tools/build_plugin.sh` compiled all plugin sources and built `dist/rpg-stats-plugin-1.2.0.zip` (168,795 bytes). The archive contains `plugin.json` (version 1.2.0), the `net/mcreator/rpgstats/design/*` classes, `designer/weapon-designer.html` and the runtime templates, including the new `neoforge-1.21.1/templates/rpgstats/RpgClientEvents.java.ftl` (declared in `generator.yaml`). `dist/rpg-weapon-designer.html` is copied from `designer/weapon-designer.html`.

The JavaScript of `designer/weapon-designer.html` passes `node --check`.

## 2. Designer and import logic (41 checks)

Executed with the compiled plugin classes and the MCreator libraries:

- `WeaponDesign.parse` accepts a valid `.rpgstats.json` (single item, multiple items, rarity as object or string) and rejects bad JSON, wrong `format`, wrong `version` and missing items.
- `DesignApplier.apply`:
  - derives `testmod:ember_blade` from `ember_blade` and `EmberBlade` from `Ember Blade`, `My Sword` to `my_sword` / `MySword`;
  - adds missing statistics and rarities, keeps existing ones, adds new categories;
  - rejects unknown stat IDs with an error;
  - reports an unknown default reforge as a warning;
  - config with the imported entries passes `RpgConfigValidator.validate` and survives a save/load roundtrip through `RpgConfigStore`.
- Vanilla texture references (new in 1.2.0):
  - `minecraft:diamond_sword` is parsed as `diamond_sword`;
  - `Golden_Apple` is normalized to `golden_apple`;
  - the texture stays on the imported item when the design is applied;
  - a value that is not a valid vanilla item texture name (for example `not a texture!`) is cleared with the warning `texture '...' is not a vanilla Minecraft item texture name and was ignored. A generated icon is used instead.`;
  - a missing `texture` field stays empty (generated icon).
- `ItemTexture.writePng` writes a valid 16x16 PNG in the rarity colour.
- Importing a design whose item element already exists returns the "already exists" note.

## 3. HTML weapon designer script (18 checks)

The script of `designer/weapon-designer.html` was executed in Node.js 24 with a small DOM stub built from the ids, input values and option lists in the HTML page (96 vanilla texture options). Checks:

- default export file name is `ember_blade.rpgstats.json` and `texture` is `""` (generated icon);
- selecting **Vanilla Minecraft texture** shows the vanilla texture controls and the hint shows `minecraft:item/golden_sword`;
- selecting `golden_sword` exports `"texture": "minecraft:golden_sword"`;
- typing `minecraft:nether_star` in **Other vanilla item ID** exports `"texture": "minecraft:nether_star"`;
- switching back to **Generated icon (rarity colour)** hides the controls and exports `"texture": ""`;
- loading a design with `"texture": "minecraft:diamond_sword"` switches to vanilla mode, selects `diamond_sword` in the list and re-exports `"texture": "minecraft:diamond_sword"`;
- loading a design with `"texture": "minecraft:feather"` (not in the list) puts `feather` in the custom field and re-exports `"texture": "minecraft:feather"`;
- loading an old design without a `texture` field uses the generated icon and re-exports `"texture": ""`;
- **Reset to defaults** restores the generated icon and clears the custom texture field.

## 4. Real MCreator 2026.3 plugin loading and import (48 checks)

A headless harness started MCreator 2026.3.51715's own classes (`PluginLoader`, `PreferencesManager`, `L10N`, `BlocklyLoader`, `ModElementTypeLoader`, `GeneratorConfiguration`) with `MCREATOR_PLUGINS_FOLDER` pointing to the built zip 1.2.0:

```text
failed plugins: []
ok: plugin loaded without failures
generator loaded: neoforge-1.21.1
```

A new workspace was created with `Workspace.createWorkspace` (`testmod.mcreator`, mod ID `testmod`, package `com.example.testmod`, generator `neoforge-1.21.1`), the example configuration was copied to `<workspace>/rpgstats/config.json`, and two design files were parsed, applied, validated, saved and imported with `McItemCreator.create(null, workspace, imported)`.

First design (generated icon): `Ember Blade`, `ember_blade`, category `SWORD`, new rarity `MYTHIC+`, new stat `mana_regen`, damage 180, strength 40, mana_regen 12.5.

- `McItemCreator` created the texture (`src/main/resources/assets/testmod/textures/item/ember_blade.png`), stored `elements/EmberBlade.mod.json` and generated the files (`generated=true`, empty note);
- the mod element `EmberBlade` is in the workspace, type `item`, registry name `ember_blade`, listed in the item elements, and `workspace.containsModElement("EmberBlade")` is true;
- `modElement.getMCItems()` returns `CUSTOM:EmberBlade`, so the item is visible to MCreator item pickers and lists;
- the stored element loads back as `net.mcreator.element.types.Item` with name `Ember Blade`, rarity `EPIC`, melee damage 9.5, attack speed 1.6, durability 2000, stack size 1, texture `ember_blade`, model `Normal` and creative tab `COMBAT`;
- a second import reports "An item named EmberBlade already exists in MCreator and was not created again." and the item element count stays 1;
- the real generator produced `src/main/java/com/example/testmod/item/EmberBladeItem.java` (extends `Item`, durability 2000, `Rarity.EPIC`, `ATTACK_DAMAGE` modifier 8.5 and `ATTACK_SPEED` modifier -2.4), `assets/testmod/models/item/ember_blade.json` and `assets/testmod/lang/en_us.json` with `"item.testmod.ember_blade": "Ember Blade"`;
- `RpgStatsData.java` generated from the imported configuration contains `"testmod:ember_blade"`, `mana_regen` and `MYTHIC_PLUS`.

Second design (vanilla texture, new in 1.2.0): `Frost Blade`, `frost_blade`, category `SWORD`, rarity `LEGENDARY`, texture `minecraft:diamond_sword`, damage 99, attack damage 7.0, durability 0.

- `McItemCreator` returned `textureName=minecraft:diamond_sword`, `generated=true`, empty note;
- no file `textures/item/frost_blade.png` was created: no texture is imported into the workspace;
- the stored element `FrostBlade` loads back with `texture.getRawTextureName() == "minecraft:diamond_sword"`, namespace `minecraft`, name `diamond_sword`, model `Tool` (`renderType == 0`, builtin) and creative tab `COMBAT`;
- the generated model `assets/testmod/models/item/frost_blade.json` contains `"parent": "item/handheld"` and `"layer0": "minecraft:item/diamond_sword"`;
- `FrostBladeItem.java` and `"item.testmod.frost_blade": "Frost Blade"` in `en_us.json` were generated;
- `RpgStatsData.java` contains `"testmod:frost_blade"`.

Result: `HARNESS RESULT: PASS (48 checks)`.

The generated item classes in the harness have no import statements because MCreator's import organiser needs the Gradle project cache; in a normal MCreator workspace MCreator adds the imports. Both classes with the standard imports (`EquipmentSlotGroup`, `LivingEntity`, `AttributeModifier`, `Attributes`, `Item`, `ItemStack`, `Rarity`, `ItemAttributeModifiers`, `BlockState`, static `BASE_ATTACK_DAMAGE_ID`/`BASE_ATTACK_SPEED_ID`) were added to the NeoForge 21.1.265 ModDevGradle test project; `EmberBladeItem.java` compiles as part of the server run, and `FrostBladeItem.java` compiles with `./gradlew compileJava`.

## 5. Dedicated server runtime test (98 checks)

The MCreator-generated runtime files (`com.example.testmod.rpgstats.*`, including the new `RpgClientEvents.java`, configuration with `showRarityLine = true`) were run on a real NeoForge 21.1.265 dedicated server together with `tools/verify/RpgRuntimeTest.java`. Result:

```text
RESULT: PASS (98 checks)
SERVER_EXIT=0
```

Checks from 1.1.0 that still pass:

- tooltip lines order, text and colours: `RpgTooltips.buildLines(sword)` returns 6 lines: `✦ Fierce`, `❁ Damage: 149`, `❁ Strength: 68`, `☣ Crit Chance: 12%`, `☠ Crit Damage: 50%`, `LEGENDARY`;
- full tooltip through `ItemTooltipEvent`:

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
  - the enchantment line stays between the stats and the rarity line, and the rarity line is at the bottom;
  - the original item stack still has `ATTRIBUTE_MODIFIERS.showInTooltip() == true`;
  - an `Iron Sword` without RPG statistics keeps its normal tooltip including `When in Main Hand:`, `6 Attack Damage`, `1.6 Attack Speed`;
- all checks from 1.0.0 (attachment registration, default reforge, reforge application and removal, upgrades, enchantment bonuses, armor, player stats, modifiers, health attribute, combat damage, critical hits and defense).

New checks for the 1.2.0 creative inventory tab filter (5c):

- `RpgClientEvents.isCreativeTabLine` returns true for a blue `Combat` component when `Combat` is a creative tab name (this is the line the creative inventory search tab adds);
- it returns false for an unstyled `Combat` line, a gray `Tools & Utilities` line, a blue line that is not a tab name (`Ingredients`), the RPG reforge line and the RPG rarity line.

Note: the dedicated server test calls the filter helper directly. The client event handler `RpgClientEvents.onGatherTooltipComponents(RenderTooltipEvent.GatherComponents)` was compiled against NeoForge 21.1.265 and is registered for the client distribution only, but it was not executed in a Minecraft client window (no display).

## 6. Not verified and known limits

- **Interactive GUI and real browser view**: the Swing **RPG Statistics** tab, its **Import weapon design...** and **Save weapon designer HTML...** buttons, and the `weapon-designer.html` page were not opened in a window or browser. The build environment has no display. The plugin classes compile against the real MCreator 2026.3 libraries, the designer file is plain HTML/CSS/JavaScript, its script passed the Node DOM-stub checks in section 3, and the import logic was verified headlessly with real MCreator classes (section 4), but visual layout, the vanilla texture dropdown in a browser and the file chooser click path are unverified.
- **In-game client tooltip rendering**: the dedicated server test fires the real `ItemTooltipEvent` through `ItemStack.getTooltipLines` and checks the final line list, so ordering, hidden attribute lines and rarity placement are verified at the data level. The creative inventory tab line removal in `RpgClientEvents` and the in-game look of the vanilla item texture and handheld model were not viewed in a Minecraft client window.
- **Full MCreator Gradle build**: generated files were compiled and run in a separate NeoForge 21.1.265 ModDevGradle project, not through MCreator's GUI **Build** button.
- **Other generators**: only `neoforge-1.21.1` is implemented and tested.

Fixes made during verification:

- The HTML script-test first used `nether_star` as an "unlisted" texture, but `nether_star` is in the texture list, so the page correctly selected it in the list. The test now uses `feather` for the custom field case.
- `RpgClientEvents` reads tab names from `CreativeModeTabs.allTabs()` instead of `CreativeModeTabs.tabs()`, so the filter does not depend on the creative tab display items being built.
