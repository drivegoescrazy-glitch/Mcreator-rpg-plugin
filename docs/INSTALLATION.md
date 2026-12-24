# Installation

## Requirements

| Requirement | Details |
| --- | --- |
| MCreator | 2026.3.x (minimum 2026.3; tested with 2026.3.51715) |
| Workspace generator | **NeoForge 1.21.1** (`neoforge-1.21.1`, Minecraft 1.21.1, NeoForge 21.1.x, generator buildfileversion 21.1.265) |
| Java | Bundled with MCreator 2026.3 (the plugin is compiled as Java 21 bytecode) |
| Other mods | None. The generated runtime uses only Minecraft and NeoForge APIs. |

The plugin is compatible with MCreator 2026.3.x (`supportedversions` in `plugin.json` is `[2026003, 202600399999]`). Other MCreator versions reject the plugin. Only the `neoforge-1.21.1` generator is extended; workspaces that use another generator do not receive the RPG runtime classes or procedure templates.

## Install the plugin zip

1. Download [dist/rpg-stats-plugin-1.3.0.zip](../dist/rpg-stats-plugin-1.3.0.zip). The weapon designer HTML is attached to the release as `rpg-weapon-designer.html` (and is also inside the zip at `designer/weapon-designer.html`).
2. Close MCreator.
3. Copy the zip into one of the MCreator plugin folders:

   | OS | User plugin folder | Application plugin folder |
   | --- | --- | --- |
   | Windows | `%USERPROFILE%\.mcreator\plugins\` | `<MCreator install dir>\plugins\` |
   | Linux / macOS | `~/.mcreator/plugins/` | `<MCreator install dir>/plugins/` |

   Do not extract the zip. MCreator loads plugin archives directly.
4. Start MCreator and open the plugin manager (or the MCreator log). You should see **Hypixel SkyBlock RPG Statistics System 1.3.0** and the log line `RPG Statistics plugin was loaded`. No plugin failure should be listed.
5. Open or create a workspace that uses the **NeoForge 1.21.1** generator.
6. Select the **RPG Statistics** vertical tab on the left side of the workspace window.
7. Use the **Statistic to select** drop-down (in the Statistics, Items, Reforges and Enchantments tabs) to select the statistic that is used in items, reforges and enchantments. It lists the default statistics (Damage, Strength, Crit Chance, Crit Damage, Attack Speed, Defense, Health, Intelligence, Ferocity) and any statistic you add.

On the first open, the plugin creates `<workspace>/rpgstats/config.json` with the default statistics, rarities, categories and reforges. Use **Save weapon designer HTML...** on the **Items** tab to save a copy of `weapon-designer.html` into `<workspace>/rpgstats/weapon-designer.html` if you want to open it locally.

## Building the zip from source

The repository already contains the prebuilt plugin at `dist/rpg-stats-plugin-1.3.0.zip`. To rebuild it:

```bash
MCREATOR_HOME=/path/to/MCreator20263 bash tools/build_plugin.sh
```

`MCREATOR_HOME` must point to an extracted MCreator 2026.3 installation that contains `jdk/` and `lib/mcreator.jar`. The script:

1. compiles `plugin/src/main/java` with MCreator's bundled `javac` (`--release 21`) against `lib/*`;
2. stages `plugin.json`, classes, translations, procedure JSON files, `neoforge-1.21.1/generator.yaml`, procedure templates, the fallback data template and `designer/weapon-designer.html`, and copies the HTML to `dist/rpg-weapon-designer.html`;
3. converts `runtime/src/main/java/__PACKAGE__/rpgstats/*.java` into templates under `neoforge-1.21.1/templates/rpgstats/` (package becomes `package ${package}.rpgstats;`);
4. packages `dist/rpg-stats-plugin-<version>.zip`.

## Using the plugin in a workspace

1. **Define statistics** in the **Statistics** tab (defaults are already present).
2. **Assign stats to items** in the **Items** tab. Use **Add example items** for a quick demo or **Add item** for your own items. To design a weapon in the HTML tool and import it, use **Import weapon design...** (see [WEAPON_DESIGNER.md](WEAPON_DESIGNER.md)).
3. **Create reforges** in the **Reforges** tab. Use **Add default reforges** for the five bundled examples.
4. **Configure enchantment bonuses** in the **Enchantments** tab.
5. **Adjust tooltip and combat toggles** in **Settings and validation**, then click **Save**.
6. **Build the mod** with MCreator. The generated source folder `<package>/rpgstats/` contains `RpgStatsData.java` (your configuration) and the eight runtime classes.
7. **Use the procedure blocks** from the **RPG Statistics** toolbox category in any procedure.

## Updating

Replace the old zip in the plugins folder with the new zip and restart MCreator. Existing `rpgstats/config.json` files stay in the workspaces and are loaded with the new plugin version; missing fields (lore, ability, `reforgeable`, `showReforgeableLine`, `showRarityLine`) get their defaults, so old configurations and old `.rpgstats.json` design files keep working. `update.json` in this repository is used by MCreator's plugin update check (`updateJSONURL` in `plugin.json`).

## Uninstalling

1. Close MCreator.
2. Delete `rpg-stats-plugin-1.3.0.zip` from the plugins folder.
3. Restart MCreator. The **RPG Statistics** tab is gone and `neoforge-1.21.1` base templates no longer include the RPG runtime.
4. Existing workspaces keep their `rpgstats/config.json` and previously generated `rpgstats/*.java` files until the next build without the plugin. Delete those source files manually if you no longer want them.

## Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| Plugin not listed in the plugin manager | The zip was extracted or renamed; MCreator only loads `.zip` archives in the plugins folder. Check that `plugin.json` is at the root of the zip. |
| Plugin marked incompatible | MCreator is older or newer than 2026.3.x. Use MCreator 2026.3. |
| **RPG Statistics** tab missing | No workspace is open, or the plugin failed to load. Check the MCreator log for `RPG Statistics plugin was loaded` or an error. |
| Generated mod has no `rpgstats` package | The workspace generator is not `neoforge-1.21.1`. Create a NeoForge 1.21.1 workspace. |
| Tab shows validation problems and does not save | Fix the listed problems in **Settings and validation**. Invalid configurations are never written to disk. |
| `rpgstats/config.json` was unreadable JSON | The plugin backs the broken file up to `rpgstats/config.json.bak` and restores the default configuration. |
