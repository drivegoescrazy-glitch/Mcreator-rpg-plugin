# Hypixel SkyBlock RPG Statistics System — MCreator plugin

A complete, working MCreator plugin (ID `rpg_stats`, version 1.2.0) that adds a Hypixel SkyBlock-style RPG statistics system to MCreator. It contains a statistics editor inside the MCreator workspace, a generated runtime statistics engine for NeoForge 1.21.1 mods, automatic item tooltips, reforges, additive and multiplicative modifiers, player statistics, combat integration and 12 procedure blocks.

The plugin uses only real MCreator 2026.3 plugin APIs: `JavaPlugin`, `MCreatorLoadedEvent`, `MCreatorClosedEvent`, `ModifyTemplateResultEvent`, `AbstractWorkspacePanel`, the generator `base_templates` mechanism, toolbox procedure JSON files and FreeMarker procedure templates. No MCreator classes are patched or replaced.

## Features

| Feature | What it does |
| --- | --- |
| Statistics editor | Vertical **RPG Statistics** tab in every workspace with tabs for Statistics, Items, Reforges, Enchantments and Settings/validation. Ships with defaults for Damage, Strength, Crit Chance, Crit Damage, Defense, Health, Intelligence and Ferocity. |
| Custom statistics | Add any number of additional stats with ID, display name, symbol, colour, percent flag, decimals (0-3), order and description. |
| Item statistics | Assign base stats, a category, a rarity and a default reforge to any vanilla or modded item (resource location such as `minecraft:diamond_sword` or `testmod:my_sword`). |
| Automatic tooltips | Items with configured stats get coloured, non-italic tooltip lines at the **top** of the tooltip, directly below the item name. The reforge line is shown first, stats follow the configured order, percent stats show `%`, decimals are configurable, and optional zero-value toggles are available. The default vanilla attribute lines (for example `When in Main Hand: +7 Attack Damage`) are hidden for items with RPG statistics, and the creative inventory tab names (for example `Combat`) are removed from their tooltips. The rarity line stays at the **bottom** of the tooltip. Tooltips update immediately when the item stack changes. |
| Weapon designer and import | Bundled HTML page `weapon-designer.html` lets you customize a weapon (name, category, attack damage, attack speed, durability, default reforge, rarity names/colours/order and stat definitions/values) with a live tooltip preview and export it as a `.rpgstats.json` file. The **Texture** option selects either a generated 16x16 icon in the rarity colour or a vanilla Minecraft texture (from a list of 96 vanilla item textures or any vanilla item ID). The **Items** tab buttons **Import weapon design...** and **Save weapon designer HTML...** import the file: missing stats/rarities/categories and the item definition are added to `rpgstats/config.json`, and a real MCreator **Item** mod element (name, rarity, attack damage, attack speed, durability, creative tab and texture) is created, generated and shown in the MCreator item list. A selected vanilla texture is used directly (`minecraft:item/<texture>`) and no texture file is added to the workspace. |
| Reforge system | Reforges with general bonuses, per-rarity bonuses, item categories and specific item IDs. Reforges are stored on the item stack and update tooltips and calculated stats at once. Empty category and item lists match every item. |
| Modifier framework | Additive and multiplicative modifiers from reforges, enchantment bonuses, item upgrades and persistent player modifiers. Final value: `(base + sum(additive)) * product(1 + multiplicative)` without changing base values. |
| Player statistics | Combined stats from armor, main hand, off hand, ACCESSORY-category items in the inventory and persistent player modifiers. Combat integration adds the damage stat, critical hits, defense reduction and the health stat. |
| Procedures and Java integration | 12 procedure blocks in the toolbox category **RPG Statistics**, plus a documented generated Java API (`<package>.rpgstats.*`). |
| Code generation | Bundled `neoforge-1.21.1/generator.yaml` adds nine base templates. `RpgStatsData.java` is generated from the saved workspace configuration through `ModifyTemplateResultEvent`. The other eight files are the self-contained runtime and need no extra dependencies. |
| Persistence and validation | Configuration is stored in `<workspace>/rpgstats/config.json`, auto-saved, validated before saving, atomically written, and corrupt files are backed up to `config.json.bak` with defaults restored. |

## Supported versions

| Component | Supported version |
| --- | --- |
| MCreator | 2026.3.x (minimum 2026.3, tested with 2026.3.51715) |
| Mod generator | `neoforge-1.21.1` only (Minecraft 1.21.1, NeoForge 21.1.x, generator buildfileversion 21.1.265) |
| Java for the plugin | Java 21 bytecode (`--release 21`), runs on the Java runtime bundled with MCreator 2026.3 |
| Generated mod | Standard MCreator NeoForge 1.21.1 project, no additional mod dependencies |

Other generators (Forge 1.20.1, NeoForge 26.x, Fabric, datapacks) are not modified by this plugin. A workspace that uses another generator builds normally but does not receive the RPG runtime classes or procedure templates.

## Installation

1. Download [dist/rpg-stats-plugin-1.2.0.zip](dist/rpg-stats-plugin-1.2.0.zip) (the weapon designer is also attached to the release as `rpg-weapon-designer.html`, or use [dist/rpg-weapon-designer.html](dist/rpg-weapon-designer.html)).
2. Copy the zip into the MCreator plugins folder:
   - Windows: `%USERPROFILE%\.mcreator\plugins\` (or `<MCreator>/plugins/`)
   - Linux/macOS: `~/.mcreator/plugins/` (or `<MCreator>/plugins/`)
3. Restart MCreator and confirm that **Hypixel SkyBlock RPG Statistics System 1.2.0** is listed in the plugin manager.
4. Open a workspace that uses the **NeoForge 1.21.1** generator and select the **RPG Statistics** vertical tab.

Full details are in [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Quick start

1. Open the **RPG Statistics** tab. On first open the plugin creates `<workspace>/rpgstats/config.json` with default stats, rarities, categories and reforges.
2. In the **Items** tab click **Add example items** to add four ready-made item definitions, or click **Add item** to define your own item.
3. To design your own weapon, open `weapon-designer.html` in a browser (or click **Save weapon designer HTML...** in the **Items** tab to save a copy into your workspace), customize the weapon, click **Export design (.rpgstats.json)**, then click **Import weapon design...** in the **Items** tab and select the file. The stat definitions, rarity and item are added to the configuration and a real MCreator item element is created in the workspace item list. See [docs/WEAPON_DESIGNER.md](docs/WEAPON_DESIGNER.md).
4. In the **Reforges** tab click **Add default reforges** to add Sharp, Fierce, Heavy, Wise and Rapid, or create your own.
5. In **Settings and validation** adjust tooltip and combat toggles, then click **Save**.
6. Click **Build** in MCreator. The generated mod contains `<package>.rpgstats.*` with your statistics data.
7. In a procedure, open the **RPG Statistics** toolbox category and use blocks such as **Get RPG stat %2 of %1** or **Apply reforge %2 to item %1**. On creative items, use the reforge block on the event item stack.

## Documentation

- [Installation](docs/INSTALLATION.md)
- [Statistics editor guide](docs/EDITOR_GUIDE.md)
- [Adding custom statistics](docs/CUSTOM_STATISTICS.md)
- [Weapon designer and item import](docs/WEAPON_DESIGNER.md)
- [Items, reforges and modifiers](docs/REFORGES_AND_MODIFIERS.md)
- [Procedure blocks](docs/PROCEDURES.md)
- [Generated runtime, formulas and combat](docs/RUNTIME_AND_FORMULAS.md)
- [Testing and verification report](docs/TESTING.md)

## Example configuration

[examples/rpgstats-example-config.json](examples/rpgstats-example-config.json) is a complete configuration with eight stats, eight rarities, eight categories, four example items, five reforges and four enchantment bonuses. It is the exact configuration used for the end-to-end generation and server tests. Copy it over `<workspace>/rpgstats/config.json` (or paste its content into the editor) to try it.

Configuration structure (shortened):

```json
{
  "schemaVersion": 1,
  "tooltips": { "showZeroStats": false, "showReforgeLine": true, "showRarityLine": false },
  "combat": { "enabled": true, "critEnabled": true, "defenseEnabled": true, "healthEnabled": true },
  "rarities": [ { "id": "LEGENDARY", "name": "LEGENDARY", "color": "#FFAA00", "order": 40 } ],
  "categories": ["SWORD", "ARMOR", "TOOL", "ACCESSORY"],
  "stats": [
    { "id": "damage", "name": "Damage", "symbol": "❁", "color": "#FF5555", "percent": false, "decimals": 0, "order": 10, "description": "" }
  ],
  "items": {
    "minecraft:diamond_sword": {
      "category": "SWORD",
      "rarity": "LEGENDARY",
      "stats": { "damage": 120.0, "strength": 50.0, "crit_chance": 10.0, "crit_damage": 35.0 },
      "defaultReforge": "sharp"
    }
  },
  "reforges": [
    {
      "id": "sharp", "name": "Sharp", "color": "#FFFFFF", "description": "",
      "categories": ["SWORD"], "items": [],
      "bonuses": [ { "stat": "damage", "value": 8.0, "type": "ADDITIVE" } ],
      "rarityBonuses": { "LEGENDARY": [ { "stat": "damage", "value": 15.0, "type": "ADDITIVE" } ] }
    }
  ],
  "enchantmentBonuses": [
    { "enchantment": "minecraft:sharpness", "stat": "damage", "value": 5.0, "type": "ADDITIVE" }
  ]
}
```

## Repository layout

| Path | Contents |
| --- | --- |
| `plugin/` | Plugin metadata (`plugin.json`), Java sources (`net.mcreator.rpgstats.*`), toolbox procedure JSON, translations, `neoforge-1.21.1/generator.yaml`, procedure `.java.ftl` templates and the fallback `rpgstats_data.java.ftl`. |
| `runtime/src/main/java/__PACKAGE__/rpgstats/` | Plain Java sources of the generated runtime classes. The build converts the package line into `package ${package}.rpgstats;` and ships them as FreeMarker templates. |
| `tools/build_plugin.sh` | Compiles the plugin against an MCreator 2026.3 installation, converts runtime sources to templates and packages `dist/rpg-stats-plugin-<version>.zip`. |
| `tools/verify/RpgRuntimeTest.java` | Server-side test driver used to verify the generated runtime (tooltip ordering, hidden attribute lines and creative tab line filter) on a real NeoForge 21.1.265 dedicated server (98 checks). |
| `examples/rpgstats-example-config.json` | Complete example workspace configuration. |
| `designer/weapon-designer.html` | Standalone HTML weapon designer (also inside the plugin zip at `designer/weapon-designer.html` and at `dist/rpg-weapon-designer.html`). |
| `dist/rpg-stats-plugin-1.2.0.zip` | Prebuilt plugin archive ready to install in MCreator. |
| `docs/` | Installation, editor, custom stats, reforges/modifiers, procedures, runtime/formulas and verification report. |

## Build from source

```bash
MCREATOR_HOME=/path/to/MCreator20263 bash tools/build_plugin.sh
```

The script needs an MCreator 2026.3 installation directory that contains `jdk/` and `lib/` (it uses MCreator's bundled `javac`/`jar` with `--release 21`). The output is `dist/rpg-stats-plugin-<version>.zip`.

## Verification summary

- The plugin zip 1.2.0 was loaded by the real MCreator 2026.3.51715 `PluginLoader`: `rpg_stats` v1.2.0 loaded, no failed plugins. The zip contains `designer/weapon-designer.html`, the `RpgClientEvents.java.ftl` runtime template and the updated import classes.
- Designer/import logic checks: **41 checks** pass (parse/reject design files, normalize IDs and element names, add missing stats/rarities, save/load config, unknown reforge warning, vanilla texture reference parsing and validation, 16x16 texture).
- HTML designer script checks (headless Node DOM stub): **18 checks** pass. The exported file contains `"texture": "minecraft:<name>"` for a selected or typed vanilla texture and `"texture": ""` for the generated icon; loading a design restores the texture selection and re-export keeps it; old design files without a texture field use the generated icon.
- Headless real-MCreator import test: **48 checks** pass. `EmberBlade` (generated icon) and `FrostBlade` (`texture: "minecraft:diamond_sword"`) were imported into a new `testmod` workspace with the real MCreator APIs. For `FrostBlade` no PNG file was created, the element texture is `minecraft:diamond_sword`, the generated model JSON contains `"layer0": "minecraft:item/diamond_sword"` with parent `item/handheld` (`Tool` model), `FrostBladeItem.java` and the `en_us.json` entry were generated, and `RpgStatsData` contains `"testmod:frost_blade"`.
- Dedicated server test: **98 checks** pass. Tooltip check result: `[Diamond Sword, ✦ Fierce, ❁ Damage: 149, ❁ Strength: 68, ☣ Crit Chance: 12%, ☠ Crit Damage: 50%, Sharpness I, LEGENDARY]` — stats at the top, vanilla attribute lines hidden, rarity at the bottom; an Iron Sword without RPG stats keeps its vanilla attribute lines. The 6 new checks confirm that blue creative inventory tab lines (for example `Combat`) are detected for removal while unstyled lines, non-blue lines, other blue lines and RPG lines are kept.
- Not verified: the interactive Swing editor UI, the HTML weapon designer in a real browser, the click-through of **Import weapon design...** in a running MCreator window, the creative inventory tooltip in a Minecraft client window, and the texture rendering in game were not viewed because the build environment has no display. See [docs/TESTING.md](docs/TESTING.md) for details.

## License

MIT. See [LICENSE](LICENSE).
