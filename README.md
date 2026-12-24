# Hypixel SkyBlock RPG Statistics System — MCreator plugin

A complete, working MCreator plugin (ID `rpg_stats`, version 1.3.0) that adds a Hypixel SkyBlock-style RPG statistics system to MCreator. It contains a statistics editor inside the MCreator workspace, a generated runtime statistics engine for NeoForge 1.21.1 mods, automatic SkyBlock-style item tooltips, reforges, additive and multiplicative modifiers, player statistics, combat integration and 12 procedure blocks.

The plugin uses only real MCreator 2026.3 plugin APIs: `JavaPlugin`, `MCreatorLoadedEvent`, `MCreatorClosedEvent`, `ModifyTemplateResultEvent`, `AbstractWorkspacePanel`, the generator `base_templates` mechanism, toolbox procedure JSON files and FreeMarker procedure templates. No MCreator classes are patched or replaced.

## Features

| Feature | What it does |
| --- | --- |
| Statistics editor | Vertical **RPG Statistics** tab in every workspace with tabs for Statistics, Items, Reforges, Enchantments and Settings/validation. Ships with defaults for Damage, Strength, Crit Chance, Crit Damage, Attack Speed, Defense, Health, Intelligence and Ferocity. |
| Custom statistics | Add any number of additional stats with ID, display name, symbol, colour, percent flag, decimals (0-3), order and description. |
| Item statistics and tooltip content | Assign base stats, a category, a rarity, a default reforge, lore lines, an ability block (name, activation, description, cost label, cost value, cooldown) and a reforgeable switch to any vanilla or modded item (resource location such as `minecraft:diamond_sword` or `testmod:my_sword`). |
| Automatic SkyBlock-style tooltips | Items with configured stats get Hypixel SkyBlock style tooltips based on the Terminator layout: the item name is shown in the rarity colour, the reforge line (`✦ Fierce`) and signed stat lines (`❁ Damage: +310`, `☠ Crit Damage: +250%`) appear directly below it, followed by extra lore lines, the ability block (`Ability: Salvation LEFT CLICK`, description, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`), the `This item can be reforged!` line, a blank spacer and the bold rarity and item type line (`LEGENDARY BOW`) at the **bottom**. Lore lines support colour markup tags such as `{gold}`, `{gray}`, `{red}`, `{aqua}` and `{#rrggbb}`. The default vanilla attribute lines (`When in Main Hand: ...`) and the creative inventory tab names (`Combat`) are hidden for these items. Tooltips update immediately when the item stack changes. |
| Weapon designer and import | Bundled HTML page `weapon-designer.html` with a sleek dark interface and mobile layout (sticky header navigation, rarity chips, expandable stat rows, lore and ability editors with colour-tag buttons, live tooltip preview, mobile bottom bar and bottom-sheet preview). The **Texture** option selects either a generated 16x16 icon in the rarity colour or a vanilla Minecraft texture (from a list of 96 vanilla item textures or any vanilla item ID). It exports a `.rpgstats.json` file. The **Items** tab buttons **Import weapon design...** and **Save weapon designer HTML...** import the file: missing stats/rarities/categories and the item definition (including lore, ability and reforgeable) are added to `rpgstats/config.json`, and a real MCreator **Item** mod element is created, generated and shown in the MCreator item list. |
| Reforge system | Reforges with general bonuses, per-rarity bonuses, item categories and specific item IDs. Reforges are stored on the item stack and update tooltips and calculated stats at once. Empty category and item lists match every item. |
| Modifier framework | Additive and multiplicative modifiers from reforges, enchantment bonuses, item upgrades and persistent player modifiers. Final value: `(base + sum(additive)) * product(1 + multiplicative)` without changing base values. |
| Player statistics | Combined stats from armor, main hand, off hand, ACCESSORY-category items in the inventory and persistent player modifiers. Combat integration adds the damage stat, critical hits, defense reduction and the health stat. |
| Procedures and Java integration | 12 procedure blocks in the toolbox category **RPG Statistics**, plus a documented generated Java API (`<package>.rpgstats.*`). |
| Code generation | Bundled `neoforge-1.21.1/generator.yaml` adds nine base templates. `RpgStatsData.java` is generated from the saved workspace configuration through `ModifyTemplateResultEvent`. The other eight files are the self-contained runtime and need no extra dependencies. |
| Persistence and validation | Configuration is stored in `<workspace>/rpgstats/config.json`, auto-saved, validated before saving, atomically written, and corrupt files are backed up to `config.json.bak` with defaults restored. Old configurations without the new lore/ability fields load with their defaults. |

## Supported versions

| Component | Supported version |
| --- | --- |
| MCreator | 2026.3.x (minimum 2026.3, tested with 2026.3.51715) |
| Mod generator | `neoforge-1.21.1` only (Minecraft 1.21.1, NeoForge 21.1.x, generator buildfileversion 21.1.265) |
| Java for the plugin | Java 21 bytecode (`--release 21`), runs on the Java runtime bundled with MCreator 2026.3 |
| Generated mod | Standard MCreator NeoForge 1.21.1 project, no additional mod dependencies |

Other generators (Forge 1.20.1, NeoForge 26.x, Fabric, datapacks) are not modified by this plugin. A workspace that uses another generator builds normally but does not receive the RPG runtime classes or procedure templates.

## Installation

1. Download [dist/rpg-stats-plugin-1.3.0.zip](dist/rpg-stats-plugin-1.3.0.zip) (the weapon designer is also attached to the release as `rpg-weapon-designer.html`, or use [dist/rpg-weapon-designer.html](dist/rpg-weapon-designer.html)).
2. Copy the zip into the MCreator plugins folder:
   - Windows: `%USERPROFILE%\.mcreator\plugins\` (or `<MCreator>/plugins/`)
   - Linux/macOS: `~/.mcreator/plugins/` (or `<MCreator>/plugins/`)
3. Restart MCreator and confirm that **Hypixel SkyBlock RPG Statistics System 1.3.0** is listed in the plugin manager.
4. Open a workspace that uses the **NeoForge 1.21.1** generator and select the **RPG Statistics** vertical tab.

Full details are in [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Quick start

1. Open the **RPG Statistics** tab. On first open the plugin creates `<workspace>/rpgstats/config.json` with default stats, rarities, categories and reforges.
2. In the **Items** tab click **Add example items** to add six ready-made item definitions (including the Terminator bow and a non-reforgeable accessory), or click **Add item** to define your own item with lore, an ability block and the reforgeable switch.
3. To design your own weapon, open `weapon-designer.html` in a browser (or click **Save weapon designer HTML...** in the **Items** tab to save a copy into your workspace), customize the weapon and its tooltip, click **Export design (.rpgstats.json)**, then click **Import weapon design...** in the **Items** tab and select the file. The stat definitions, rarity and item are added to the configuration and a real MCreator item element is created in the workspace item list. See [docs/WEAPON_DESIGNER.md](docs/WEAPON_DESIGNER.md).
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

[examples/rpgstats-example-config.json](examples/rpgstats-example-config.json) is a complete configuration with nine stats, eight rarities, eight categories, six example items, five reforges and four enchantment bonuses. It is the exact configuration used for the end-to-end generation and server tests. Copy it over `<workspace>/rpgstats/config.json` (or paste its content into the editor) to try it.

Configuration structure (shortened):

```json
{
  "schemaVersion": 1,
  "tooltips": { "showZeroStats": false, "showReforgeLine": true, "showRarityLine": true, "showReforgeableLine": true },
  "combat": { "enabled": true, "critEnabled": true, "defenseEnabled": true, "healthEnabled": true },
  "rarities": [ { "id": "LEGENDARY", "name": "LEGENDARY", "color": "#FFAA00", "order": 40 } ],
  "categories": ["SWORD", "BOW", "ACCESSORY"],
  "stats": [
    { "id": "damage", "name": "Damage", "symbol": "❁", "color": "#FF5555", "percent": false, "decimals": 0, "order": 10, "description": "" },
    { "id": "attack_speed", "name": "Attack Speed", "symbol": "⚔", "color": "#FFFF55", "percent": true, "decimals": 0, "order": 45, "description": "" }
  ],
  "items": {
    "minecraft:diamond_sword": {
      "category": "SWORD",
      "rarity": "LEGENDARY",
      "stats": { "damage": 120.0, "strength": 50.0, "crit_chance": 10.0, "crit_damage": 35.0 },
      "defaultReforge": "sharp"
    },
    "minecraft:bow": {
      "category": "BOW",
      "rarity": "LEGENDARY",
      "stats": { "damage": 310.0, "strength": 50.0, "crit_damage": 250.0, "attack_speed": 40.0 },
      "lore": [
        "{dark_gray}Shot Cooldown: {green}0.5s",
        "{red}Divides your Crit Chance by 4!",
        "{gold}Shortbow: Instantly shoots!"
      ],
      "abilityName": "Salvation",
      "abilityActivation": "LEFT CLICK",
      "abilityDescription": [ "Can be cast after landing {gold}3{gray} hits." ],
      "abilityCostLabel": "Soulflow Cost",
      "abilityCostValue": "1⸎",
      "abilityCooldown": "0.25s",
      "reforgeable": true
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
| `tools/verify/RpgRuntimeTest.java` | Server-side test driver used to verify the generated runtime (SkyBlock-style tooltips, lore markup, ability block, hidden attribute lines and creative tab line filter) on a real NeoForge 21.1.265 dedicated server (144 checks). |
| `examples/rpgstats-example-config.json` | Complete example workspace configuration, including the Terminator bow and a non-reforgeable accessory. |
| `designer/weapon-designer.html` | Standalone HTML weapon designer with a sleek responsive interface (also inside the plugin zip at `designer/weapon-designer.html` and at `dist/rpg-weapon-designer.html`). |
| `dist/rpg-stats-plugin-1.3.0.zip` | Prebuilt plugin archive ready to install in MCreator. |
| `docs/` | Installation, editor, custom stats, reforges/modifiers, procedures, runtime/formulas and verification report. |

## Build from source

```bash
MCREATOR_HOME=/path/to/MCreator20263 bash tools/build_plugin.sh
```

The script needs an MCreator 2026.3 installation directory that contains `jdk/` and `lib/` (it uses MCreator's bundled `javac`/`jar` with `--release 21`). The output is `dist/rpg-stats-plugin-<version>.zip`.

## Verification summary

- The plugin zip 1.3.0 was loaded by the real MCreator 2026.3.51715 `PluginLoader`: `rpg_stats` v1.3.0 loaded, no failed plugins, generator `neoforge-1.21.1` (Minecraft 1.21.1, buildfileversion 21.1.265) and the `item` mod element type loaded. The zip contains `designer/weapon-designer.html`, the updated runtime templates and the updated classes.
- Designer/config/validator/generator logic checks: **232 checks** pass (defaults, lore/ability validation caps, old config compatibility, config store roundtrip, design parsing, design import with lore/ability/reforgeable, generated `RpgStatsData` compiled and checked by reflection, stat line formatting `❁ Damage: +310`).
- HTML designer checks (Node.js 24 with jsdom 25): **159 checks** pass. The default Terminator design exports and previews the exact SkyBlock-style tooltip, the markup parser handles colour tags, and the tests cover weapon/registry editing, texture mode, rarity chips and editing, stat options, lore/ability/reforgeable editing, export download, loading new and old design files, mobile preview sheet and reset, with no script errors.
- Headless real-MCreator import test: **122 checks** pass. A `Storm Bow` design with texture `minecraft:bow`, 2 lore lines, the `Salvation` ability block, `reforgeable = false` and a new `mana_regen` stat was imported into a new `testmod` workspace. `StormBow` was created as a real MCreator item (`CUSTOM:StormBow`, no PNG texture), the real generator produced `StormBowItem.java`, the bow model JSON and `RpgStatsData.java` containing the lore lines, `.abilityName = "Salvation"`, `.reforgeable = false`, `mana_regen` and `SHOW_REFORGEABLE_LINE = true`.
- Dedicated server runtime test: **144 checks** pass. Sword lines: `[✦ Fierce, ❁ Damage: +149, ❁ Strength: +68, ☣ Crit Chance: +12%, ☠ Crit Damage: +50%, This item can be reforged!, <blank>, LEGENDARY SWORD]`; full sword tooltip starts with `Diamond Sword` in the rarity colour and hides the vanilla attribute lines. Terminator bow `buildLines` returns 19 lines: 4 signed stats, 6 lore lines, `Ability: Salvation LEFT CLICK`, 3 description lines, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`, `This item can be reforged!`, spacer and `LEGENDARY BOW`; the full bow tooltip has 20 lines. A non-reforgeable item (`minecraft:nether_star`) shows only its stat and `SPECIAL ACCESSORY`.
- Not verified: the interactive Swing editor UI, the HTML weapon designer and its mobile layout in a real browser, the click-through of **Import weapon design...** in a running MCreator window, the creative inventory tooltip in a Minecraft client window, and in-game rendering were not viewed because the build environment has no display. See [docs/TESTING.md](docs/TESTING.md) for details.

## License

MIT. See [LICENSE](LICENSE).
