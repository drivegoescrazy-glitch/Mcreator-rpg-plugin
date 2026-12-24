# Adding custom statistics

Statistics are fully data-driven. A custom stat automatically becomes available to items, reforges, enchantment bonuses, tooltips, player stats, procedure blocks and the generated Java API. No Java code must be written.

## Add a statistic in the editor

1. Open the workspace and select the **RPG Statistics** tab.
2. Open the **Statistics** tab and click **Add statistic**.
3. Fill in the row:

   | Field | Example | Notes |
   | --- | --- | --- |
   | Name | `Mana Regen` | Text shown in tooltips. Required. |
   | ID | `mana_regen` | Lowercase letters, digits and underscores; must start with a lowercase letter; max 48 characters. Used everywhere else. |
   | Symbol | `✎` | Optional prefix, for example `❁`, `☣`, `☠`, `❈`, `❤`, `✎`, `⫽`. Can be empty. |
   | Colour | `#55FFFF` | `#RRGGBB` tooltip colour. |
   | Percent | unchecked | When checked, tooltip values get a `%` suffix. |
   | Decimals | `1` | 0 to 3 decimals in tooltips. |
   | Order | `90` | Tooltip order; lower values are shown first. |
   | Description | `Mana restored per second.` | Editor-only comment. |

4. Press Enter or leave the cell to apply. The configuration is validated and saved automatically.
5. Open the **Items**, **Reforges** or **Enchantments** tabs. The new stat appears in every stat chooser and bonus table.

If the save fails, the **Settings and validation** tab lists the exact problem and the invalid configuration is not written to disk.

## Add a statistic by editing the JSON

You can also add the entry directly to `<workspace>/rpgstats/config.json` while MCreator is closed, then reopen the workspace or click **Reload** in the **RPG Statistics** tab:

```json
{
  "id": "mana_regen",
  "name": "Mana Regen",
  "symbol": "✎",
  "color": "#55FFFF",
  "percent": false,
  "decimals": 1,
  "order": 90,
  "description": "Mana restored per second."
}
```

Add it to the `"stats"` array. Keep IDs unique and respect the naming rules above. When the JSON contains a syntax error, MCreator backs the file up to `rpgstats/config.json.bak` and restores defaults.

## Use the custom statistic

Once defined, the stat works everywhere:

- **Item base stats**: add a row for `mana_regen` in the item dialog or under `items.<item id>.stats`.
- **Reforges**: add a bonus with `"stat": "mana_regen"` to `bonuses` or `rarityBonuses.<RARITY>`.
- **Item upgrades**: in a procedure, use **Upgrade item %1: add %3 to stat %2** with the text `mana_regen`.
- **Enchantment bonuses**: create an entry with `"stat": "mana_regen"`.
- **Persistent player modifiers**: use **Add player modifier** with `mana_regen`.
- **Tooltips**: the stat is displayed automatically, coloured, formatted and ordered by `order` and `decimals`/`percent`.
- **Procedures**: use **Get RPG stat %2 of %1** or **Get RPG stat %2 of item %1** with a text block containing `mana_regen`. Unknown stat IDs return `0`.
- **Rules of thumb for IDs**: the built-in combat integration reads the IDs `damage`, `crit_chance`, `crit_damage`, `defense` and `health`. Renaming or removing those IDs disables the corresponding combat effect; other custom IDs are available to procedures and custom abilities only.
- **Generated Java code**:

  ```java
  double manaRegen = com.example.testmod.rpgstats.RpgStatsEngine.getPlayerStat(player, "mana_regen");
  double swordMana = com.example.testmod.rpgstats.RpgStatsEngine.getItemStat(stack, "mana_regen");
  ```

  Replace `com.example.testmod` with the package of your mod (the one MCreator shows in the workspace settings).

The example configuration in [examples/rpgstats-example-config.json](../examples/rpgstats-example-config.json) shows nine stats, including percent stats (`crit_chance`, `crit_damage`, `attack_speed`) and flat stats. To try a custom stat quickly, duplicate the `mana_regen` object above into its `stats` array and add `"mana_regen": 5.0` to the stats of an item.

## Stat ID reference

| Built-in ID | Default name | Symbol | Colour | Percent | Combat use |
| --- | --- | --- | --- | --- | --- |
| `damage` | Damage | ❁ | `#FF5555` | no | Added to player attack damage. |
| `strength` | Strength | ❁ | `#FF5555` | no | Available to procedures and custom abilities. |
| `crit_chance` | Crit Chance | ☣ | `#5555FF` | yes | Chance in percent for a critical hit. |
| `crit_damage` | Crit Damage | ☠ | `#5555FF` | yes | Critical hit damage bonus in percent. |
| `attack_speed` | Attack Speed | ⚔ | `#FFFF55` | yes | Available to procedures and custom abilities. |
| `defense` | Defense | ❈ | `#55FF55` | no | Reduces incoming damage by `100 / (100 + defense)`. |
| `health` | Health | ❤ | `#FF5555` | no | Added to the player maximum health (vanilla base 20). |
| `intelligence` | Intelligence | ✎ | `#55FFFF` | no | Available to procedures and custom abilities. |
| `ferocity` | Ferocity | ⫽ | `#FF5555` | no | Available to procedures and custom abilities. |

All nine IDs can be renamed, recoloured or removed in the editor as long as at least one statistic remains. The combat features only react to the IDs listed above.
