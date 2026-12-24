# Statistics editor guide

The plugin adds a vertical workspace tab named **RPG Statistics** to MCreator. It exists for every workspace and edits the configuration file `<workspace>/rpgstats/config.json` of the currently open workspace.

The editor has five inner tabs: **Statistics**, **Items**, **Reforges**, **Enchantments** and **Settings and validation**. A status bar at the bottom shows the last save time and a preview/status message.

Each of the first four tabs has a **Statistic to select** drop-down. It lists every configured statistic (for example `damage (Damage)`). The selection is shared by all tabs: pick `crit_chance (Crit Chance)` in one tab and it is selected in the others too. The selected statistic pre-fills new rows: **Add item** adds a `0` row for it, **Add reforge** adds a `0` bonus row for it in both bonus tables, **Add enchantment bonus** starts with it, and the **Statistic to select** drop-downs next to the **Add bonus** / **Add rarity bonus** buttons pick it for new bonus rows. On the **Items** tab, **Add stat to selected item...** opens the item dialog with the selected statistic added as a base-statistic row. The selection is editor state only; it is not saved in `rpgstats/config.json`.

## Saving, loading and recovery

- The configuration is loaded when the tab opens. When no file exists, `<workspace>/rpgstats/config.json` is created with the default configuration.
- Edits are validated and auto-saved about 1.2 seconds after the last change, when the inner tab changes, when a dialog is confirmed and when **Save** is clicked.
- Writes go to a temporary file first and then replace `config.json`, so a crash cannot leave a half-written file.
- If the file is not valid JSON, it is copied to `rpgstats/config.json.bak` and the default configuration is restored. A warning is shown in **Settings and validation**.
- If the configuration has semantic errors (for example an unknown stat ID in an item), the file is not overwritten; the problems are listed in **Settings and validation** and the tab switches to it.
- **Reload** discards unsaved editor state and reloads `rpgstats/config.json` from disk.
- **Reset to defaults** restores the bundled default configuration.

## Statistics tab

Defines the stat types of the whole system. Each row has:

| Column | Meaning |
| --- | --- |
| Name | Display name shown in tooltips, for example `Damage`. |
| ID | Unique identifier used in items, reforges, enchantments, procedures and Java code, for example `damage` or `crit_chance`. |
| Symbol | Optional prefix shown before the name in tooltips, for example `❁`. |
| Colour | `#RRGGBB` colour of the tooltip line. |
| Percent | When enabled, tooltip values get a `%` suffix. |
| Decimals | Number of decimals in tooltips, 0 to 3 (rounded half up). |
| Order | Tooltip sort order, lower values are shown first. |
| Description | Free text used only in the editor. |

Buttons: **Add statistic**, **Remove statistic**, **Move up**, **Move down**. The plugin ships with Damage, Strength, Crit Chance, Crit Damage, Attack Speed, Defense, Health, Intelligence and Ferocity. At least one statistic must exist, and the stat IDs `damage`, `crit_chance`, `crit_damage`, `defense` and `health` also drive the optional combat integration and health bonus (see [RUNTIME_AND_FORMULAS.md](RUNTIME_AND_FORMULAS.md)).

More details about custom stats: [CUSTOM_STATISTICS.md](CUSTOM_STATISTICS.md).

## Items tab

Assigns RPG data to items. Each entry is keyed by the item registry ID (resource location), for example `minecraft:diamond_sword` or `testmod:my_sword`. The **Statistic to select** drop-down and the **Add stat to selected item...** button add the selected statistic to an item's base statistics.

- **Add item**, **Edit item**, **Duplicate item**, **Remove item** and **Add example items**.
- The item dialog lets you type an item ID or pick one from the list of items found in the current workspace (MCreator mod elements) plus vanilla suggestions.
- Category: one of the configured categories (defaults: `SWORD`, `AXE`, `BOW`, `CROSSBOW`, `TOOL`, `ARMOR`, `ACCESSORY`, `OTHER`).
- Rarity: one of the configured rarities (defaults: `COMMON` to `SPECIAL`). Rarity selects the per-rarity bonuses of reforges and the optional rarity tooltip line.
- Base statistics: any number of rows with a stat and a value.
- Default reforge: optional. It is used while the item has no explicit reforge stored on its stack.
- **Reforgeable**: when checked (default), the tooltip shows `This item can be reforged!`. Uncheck it for items that must not show that line.
- **Lore lines**: extra tooltip lines shown after the statistics, one line per text row (maximum 20 lines × 200 characters). Lines support colour markup tags such as `{gold}`, `{gray}`, `{red}`, `{aqua}`, `{dark_gray}`, `{#rrggbb}`, `{bold}` and `{reset}`.
- **Ability block**: ability name, activation key (for example `LEFT CLICK`), description lines (maximum 20 × 200 characters), cost label and cost value (for example `Soulflow Cost` and `1⸎`) and cooldown text (for example `0.25s`). An empty ability name hides the whole ability block.
- The dialog scrolls when the window is small and shows a live preview of the SkyBlock-style tooltip lines.

Buttons for the HTML weapon designer:

- **Import weapon design...** opens a file chooser for a `.rpgstats.json` file exported by `weapon-designer.html`. The import adds missing statistics, rarities and categories to the configuration, adds or updates the item definition in the **Items** tab, saves the configuration and creates a real MCreator **Item** mod element (texture, display name, rarity, melee damage, attack speed, durability, creative tab) so the weapon appears in the MCreator item list and in the built mod. The configuration is validated before saving, and problems are shown in **Settings and validation**. An item with the same element name is not created a second time. See [WEAPON_DESIGNER.md](WEAPON_DESIGNER.md).
- **Save weapon designer HTML...** saves a copy of the bundled `weapon-designer.html` to `<workspace>/rpgstats/weapon-designer.html` so you can open it in a browser.

An item only gets tooltip lines and stats when it has a definition in this tab. Items not listed here are ignored by the runtime.

In game, items with a definition use Hypixel SkyBlock-style tooltips: the item name is shown in the rarity colour, the reforge line (`✦ Fierce`) and signed statistic lines (`❁ Damage: +310`, `☠ Crit Damage: +250%`) appear directly below it, followed by the extra lore lines and the ability block (`Ability: Salvation LEFT CLICK`, description, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`), then `This item can be reforged!` (when enabled and the item is reforgeable), a blank spacer and the bold rarity and item type line (`LEGENDARY BOW`) at the bottom. The default vanilla attribute lines (`When in Main Hand: ...` and similar) are hidden for these items. The creative inventory tab names (blue lines such as `Combat`) are also removed from their tooltips.

## Reforges tab

Defines reforges. Each reforge has:

- **Reforge ID** (lowercase identifier, used in procedures and on item stacks), **Name** (bold line in tooltips), **Colour** (`#RRGGBB`) and **Description**.
- **Applicable item categories**: the reforge can be applied to items of these categories. An empty category list combined with an empty item list matches every item.
- **Specific items**: item IDs that can always receive this reforge, even when their category is not listed.
- **Bonuses**: general stat bonuses with stat, value and type `ADDITIVE` or `MULTIPLICATIVE (%)`.
- **Rarity bonuses**: per-rarity bonus lists. When an item with rarity `LEGENDARY` carries the reforge, both the general bonuses and the `LEGENDARY` rarity bonuses apply.

Buttons: **Add reforge**, **Edit reforge**, **Duplicate reforge**, **Remove reforge**, **Add default reforges**. The dialog shows a live **Reforge preview** using the selected stat definitions and colours. The five default reforges are Sharp, Fierce, Heavy, Wise and Rapid.

Applying a reforge to an item stack never changes base values: it only stores the reforge ID on the stack, and final stats and tooltips are calculated live. See [REFORGES_AND_MODIFIERS.md](REFORGES_AND_MODIFIERS.md).

## Enchantments tab

Maps vanilla or modded enchantments to stat bonuses:

- **Enchantment ID**: resource location such as `minecraft:sharpness`.
- **Stat**: configured stat ID.
- **Value**: bonus per enchantment level.
- **Type**: `ADDITIVE` or `MULTIPLICATIVE (%)`.

The runtime reads the enchantments of an item stack and adds `value * level` for each matching entry. Buttons: **Add enchantment bonus**, **Edit enchantment bonus**, **Remove enchantment bonus**.

## Settings and validation tab

- **Tooltips**: `Show stats with value 0`, `Show reforge line`, `Show rarity line` (on by default, includes the item type), `Show "This item can be reforged!" line` (on by default).
- **Combat integration**: `Enable the built-in combat integration`, `Apply Crit Chance and Crit Damage to player attacks`, `Reduce incoming damage with the Defense formula`, `Add the Health stat to the player maximum health`.
- **General actions**: **Save**, **Reload**, **Reset to defaults**.
- **Validation**: clicking **Save** validates the whole configuration; the result list shows either `No problems found. The configuration is valid and saved.` or every error with the affected element and field.

## Validation rules

| Item | Rule |
| --- | --- |
| Stat ID, reforge ID | `^[a-z][a-z0-9_]{0,47}$` (lowercase letter first, then lowercase letters, digits, underscore, max 48 characters), unique. |
| Statistic count | At least one statistic is required; duplicate stat IDs are rejected. |
| Rarity ID, category ID | `^[A-Z][A-Z0-9_]{0,31}$` (uppercase letters, digits, underscore, max 32 characters), unique. |
| Item ID, enchantment ID, reforge specific item ID | Resource location `namespace:path`, for example `minecraft:diamond_sword`. |
| Colour | `#RRGGBB` (hexadecimal). |
| Stat name, reforge name, rarity name | Required, not empty. |
| Percent/decimals | Decimals must be between 0 and 3. |
| Lore and ability text | Lore lines and ability description lines: maximum 20 lines, each trimmed and limited to 200 characters, blank lines removed. Ability name max 64 characters, activation max 32, cost label and value max 48 each, cooldown max 32. Missing `reforgeable` defaults to `true`. |
| References | Item category, item rarity, stat IDs in items/reforges/enchantment bonuses, default reforge and rarity keys in rarity bonuses must exist. |
| Numbers | Must be finite. A `MULTIPLICATIVE` bonus must be greater than `-100` (percent) so it cannot remove more than 100% of a value. |
| Duplicates | Duplicate item IDs are merged/rejected by validation; duplicate stat IDs, reforge IDs, rarity IDs and category IDs are errors. |

Validation problems are shown in **Settings and validation** and block saving; the previous valid file on disk stays unchanged. During normalization, IDs are lowercased where appropriate (item IDs, stat IDs, reforge IDs), colours get an uppercase `#RRGGBB` form, decimals are clamped to 0-3, empty stat names fall back to the stat ID, and duplicate item entries that normalize to the same item ID are merged with a warning.
