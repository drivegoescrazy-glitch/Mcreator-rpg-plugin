# Items, reforges and modifiers

## Item definitions

Every item that participates in the RPG system needs an entry in the configuration (`items` map, keyed by item registry ID):

```json
"minecraft:bow": {
  "category": "BOW",
  "rarity": "LEGENDARY",
  "stats": { "damage": 310.0, "strength": 50.0, "crit_damage": 250.0, "attack_speed": 40.0 },
  "lore": [
    "{dark_gray}Shot Cooldown: {green}0.5s",
    "{gold}Shortbow: Instantly shoots!",
    "{red}☠ Requires Enderman Slayer 7."
  ],
  "abilityName": "Salvation",
  "abilityActivation": "LEFT CLICK",
  "abilityDescription": [ "Can be cast after landing {gold}3{gray} hits." ],
  "abilityCostLabel": "Soulflow Cost",
  "abilityCostValue": "1⸎",
  "abilityCooldown": "0.25s",
  "reforgeable": true
}
```

- **category** must be one of the configured categories (`SWORD`, `ARMOR`, `TOOL`, `ACCESSORY`, ...).
- **rarity** must be one of the configured rarities; it selects rarity bonuses of reforges, the item name colour and the bottom rarity line (`LEGENDARY BOW`).
- **stats** are base values. They are never modified by modifiers; every final value is calculated from them.
- **defaultReforge** is optional. It applies as long as the item stack has no explicit reforge marker.
- **lore** (optional) is a list of extra tooltip lines shown after the statistics, with colour markup tags such as `{gold}`, `{gray}`, `{red}`, `{aqua}`, `{dark_gray}`, `{#rrggbb}`, `{bold}` and `{reset}`. Maximum 20 lines × 200 characters.
- **abilityName**, **abilityActivation**, **abilityDescription**, **abilityCostLabel**, **abilityCostValue** and **abilityCooldown** (optional) define the tooltip ability block (`Ability: Salvation LEFT CLICK`, description lines, `Soulflow Cost: 1⸎`, `Cooldown: 0.25s`). An empty `abilityName` hides the block. Limits: name 64, activation 32, description 20 × 200, cost label/value 48 each, cooldown 32 characters.
- **reforgeable** (optional, default `true`) controls the `This item can be reforged!` tooltip line. Set it to `false` for items that must not show that line and the blank spacer above the rarity line.

Items not listed in the configuration produce no tooltips and contribute no stats.

## Reforge definitions

```json
{
  "id": "sharp",
  "name": "Sharp",
  "color": "#FFFFFF",
  "description": "Example sword reforge with rarity scaling.",
  "categories": ["SWORD"],
  "items": [],
  "bonuses": [ { "stat": "damage", "value": 8.0, "type": "ADDITIVE" } ],
  "rarityBonuses": {
    "LEGENDARY": [ { "stat": "damage", "value": 15.0, "type": "ADDITIVE" } ]
  }
}
```

- `categories` and `items` decide applicability. An item can receive the reforge when its category is in `categories` **or** its item ID is in `items`. When both lists are empty, the reforge applies to every defined item.
- `bonuses` apply to every item that carries the reforge.
- `rarityBonuses.<RARITY>` apply additionally when the item has that rarity. For the diamond sword above, Sharp adds `8 + 15 = 23` damage (Sharp's `8` plus the `LEGENDARY` bonus `15`), turning the base `120` damage into `143`.
- `type` is `ADDITIVE` (flat value) or `MULTIPLICATIVE` (percentage points; `10` means `+10%`).

## How reforges are stored on items

Reforges and upgrades are stored in the item stack's `minecraft:custom_data` component:

- `rpgstats_reforge`: a string with the reforge ID. The empty string `""` is an explicit "no reforge" marker, so the default reforge is not applied again.
- `rpgstats_upgrades`: a compound with two sub-compounds:
  - `additive`: stat ID to summed additive value.
  - `multiplicative`: stat ID to summed percentage points.

The active reforge is resolved in this order:

1. If `rpgstats_reforge` exists on the stack, use its value. Empty means no reforge.
2. Otherwise use the item definition's `defaultReforge` (if any).
3. The reforge must exist in the configuration and be applicable to the item; otherwise the item is treated as having no reforge.

Base statistics are never edited. Applying a reforge or an upgrade only writes the tag; tooltips and calculations read it live.

## Modifier sources for an item

| Source | Type | Where it comes from |
| --- | --- | --- |
| Base stat | base | `items.<id>.stats` |
| Reforge general bonus | additive or multiplicative | `reforges[].bonuses` of the active reforge |
| Reforge rarity bonus | additive or multiplicative | `reforges[].rarityBonuses[item rarity]` |
| Upgrades | additive or multiplicative | `rpgstats_upgrades` stored on the stack by the upgrade procedure block |
| Enchantment bonus | additive or multiplicative | `enchantmentBonuses` entries matching the stack's enchantments, value multiplied by the enchantment level |

## Final value formula

For every stat independently:

```text
final = (base + sum(additive)) * product(1 + multiplicative)
```

- `additive` is the sum of all additive modifiers (reforge bonuses, additive upgrades, additive enchantment bonuses, additive player modifiers).
- `multiplicative` values are percentage points converted to fractions (`10` -> `0.10`). Each modifier multiplies the running factor; factors are clamped to at least `0`, so a single modifier cannot make the result negative.
- Multiplicative bonuses combine multiplicatively, not additively: `+10%` and `+20%` give `1.10 * 1.20 = 1.32`, not `1.30`.
- Validation and the runtime both reject multiplicative values of `-100` or lower. Additive values may be negative.

Example (from the server verification suite): a diamond sword with base damage `120` and the Fierce reforge, Sharpness I (`+5` damage), an additive damage upgrade of `+10` and a multiplicative damage upgrade of `+10%` evaluates damage as:

```text
(120 + 5 + 10) * 1.10 = 148.5
```

With 0 decimals the tooltip shows `❁ Damage: +149` (the value uses a `+` sign for positive values and zero, and `-` for negative values). The same sword has strength `50 + 6 + 12 = 68`, crit chance `10 + 2 = 12%` and crit damage `35 + 5 + 10 = 50%`. Its tooltip ends with `This item can be reforged!`, a blank spacer and `LEGENDARY SWORD`. Another check: `100` base damage plus Sharp's `8` flat bonus plus the `15` legendary bonus equals `123`, and the Sharp default reforge on the unchanged sword gives `120 + 8 + 15 = 143`.

## Persistent player modifiers

Player modifiers are free-standing modifiers attached to a player, for example from potions, skills, pets or temporary abilities. They are stored in the player attachment `<modid>:player_modifiers` (for mod ID `testmod`: `testmod:player_modifiers`):

```text
{ "modifiers": [ { "stat": "damage", "value": 10.0, "multiplicative": false, "source": "test" } ] }
```

- Additive modifiers add flat values; multiplicative modifiers are percentage points (`20` = `+20%`).
- Every modifier carries a `source` string. Removing by source removes all modifiers added with that source and returns the count removed.
- `addPlayerModifier` rejects unknown stat IDs, non-finite values and multiplicative values `<= -100` (returns `false`).
- Player modifiers combine with item stats using the same formula: a player with `143` damage from items and modifiers `+10` flat and `+20%` has `(143 + 10) * 1.2 = 183.6` damage.

## Player combined statistics

`getPlayerStat`/`getPlayerAccumulator` combine:

1. the four armor slots,
2. the main hand item,
3. the off hand item,
4. every other main-inventory item (excluding the selected hotbar slot, which is the main hand) whose item definition category is `ACCESSORY`,
5. all persistent player modifiers.

Accessories can therefore sit anywhere in the hotbar or inventory. Each item contributes its base stats, active reforge bonuses, upgrades and enchantment bonuses.

## Reforge and upgrade procedure blocks

- **Apply reforge %2 to item %1**: applies the reforge if it exists and is applicable; returns nothing. Connect an event item stack (for example "item held by player") to modify the held stack; a concrete item block creates a temporary stack.
- **Remove reforge from item %1**: writes the explicit `""` marker, so the default reforge does not come back.
- **Get reforge ID of item %1** / **Get reforge name of item %1**: active reforge ID or display name, empty text when none.
- **Can reforge %2 be applied to item %1**: boolean check for existence and applicability.
- **Upgrade item %1: add %3 to stat %2 (multiplicative: %4)**: adds an additive or multiplicative upgrade to the stack's `rpgstats_upgrades` tag. Unknown stats and invalid values are rejected (the block returns silently).
- **Clear all upgrades of item %1**: removes all stored upgrades.

See [PROCEDURES.md](PROCEDURES.md) for the complete block list.
