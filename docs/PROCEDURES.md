# Procedure blocks

The plugin adds a toolbox category **RPG Statistics** with 12 procedure blocks. In MCreator's procedure editor open the toolbox and choose **RPG Statistics** (the category is also listed in the **Other** group, like other plugin categories).

All stat inputs are text blocks containing a configured stat ID (`damage`, `strength`, `mana_regen`, ...). Unknown IDs return `0` or are rejected by modifier blocks. All reforge inputs are text blocks containing a configured reforge ID (`sharp`, `fierce`, ...). Entity inputs accept any entity; blocks that need a player do nothing (or return `0`) for non-player entities.

| Block | Inputs | Output | Behavior |
| --- | --- | --- | --- |
| **Get RPG stat %2 of %1** | player/entity, stat ID | Number | Combined final stat of the player from equipped armor, main hand, off hand, ACCESSORY items in the inventory and persistent player modifiers. Returns `0` for non-players or unknown stats. |
| **Get RPG stat %2 of item %1** | item stack, stat ID | Number | Final value of the stat on the item stack, including active reforge, upgrades and enchantment bonuses. |
| **Get base RPG stat %2 of item %1** | item stack, stat ID | Number | Base value of the stat on the item stack, without reforge, upgrades or enchantments. |
| **Apply reforge %2 to item %1** | item stack, reforge ID | action | Applies the reforge when it exists and is applicable to the item. Connect an event item stack (for example the item held by an entity) to change the held stack. Tooltips and stats update immediately. |
| **Remove reforge from item %1** | item stack | action | Removes the reforge and stores an explicit "no reforge" marker so the item's default reforge is not applied again. |
| **Get reforge ID of item %1** | item stack | String | Active reforge ID, or empty text when the item has no (applicable) reforge. |
| **Get reforge name of item %1** | item stack | String | Display name of the active reforge, or empty text. |
| **Can reforge %2 be applied to item %1** | item stack, reforge ID | Boolean | True when the reforge exists, the item has an RPG definition, and the reforge applies by category or by specific item ID. |
| **Upgrade item %1: add %3 to stat %2 (multiplicative: %4)** | item stack, stat ID, amount, multiplicative (boolean) | action | Adds an upgrade modifier to the item stack. Additive upgrades are flat; multiplicative upgrades are percentage points (`10` adds 10%). Upgrades stack with other upgrades on the same stack. |
| **Clear all upgrades of item %1** | item stack | action | Removes all stored upgrades from the stack. |
| **Add player modifier: %3 to stat %2 of %1 (multiplicative: %4, source: %5)** | player/entity, stat ID, amount, multiplicative (boolean), source text | action | Adds a persistent modifier to the player. Multiplicative values are percentage points. The source text identifies the modifier group for later removal. Invalid stats or values are ignored. |
| **Remove player modifiers of %1 with source %2** | player/entity, source text | action | Removes all persistent modifiers of the player that were added with the given source text. |

## Item inputs

Item inputs are MCreator item stack inputs. Connect the event item stack (for example **item held by player**, **event source entity main hand item**, an inventory slot item stack) to read or modify a real stack. Connecting a concrete item (for example **Diamond Sword**) creates a new `ItemStack` at runtime; reading its stats works, but the changes are not stored anywhere persistent.

## How the procedure templates work

Each block has a JSON definition in `plugin/src/main/resources/procedures/rpgstats_*.json` and a FreeMarker template in `plugin/src/main/resources/neoforge-1.21.1/procedures/rpgstats_*.java.ftl`. The templates emit calls into the generated runtime package, for example:

```java
// Get RPG stat %2 of %1
(player instanceof net.minecraft.world.entity.player.Player _rpgStatPlayer
    ? com.example.testmod.rpgstats.RpgStatsEngine.getPlayerStat(_rpgStatPlayer, "damage")
    : 0)

// Apply reforge %2 to item %1
com.example.testmod.rpgstats.RpgReforges.applyReforge(itemstack, "sharp");
```

`<package>` is replaced with the mod's Java package and `"damage"`/`"sharp"` are replaced with the values of connected text blocks. The procedure JSON files use MCreator's standard toolbox definition format (`args0`, `inputsInline`, `output`, `mcreator.toolbox_id`, `mcreator.toolbox_init`, `mcreator.inputs`).

## Example procedures

- **Reforge a held sword when the player right-clicks with it**: use the item-use event, check **Can reforge `fierce` be applied to item `event itemstack`**, then call **Apply reforge `fierce` to item `event itemstack`**.
- **Show combined damage in chat**: on player tick or an item use, call **Get RPG stat `damage` of `event source entity`** and send it as a chat message.
- **Temporary buff**: use **Add player modifier** with `damage`, `20`, multiplicative `true`, source `potion` when a potion is used, and **Remove player modifiers** with source `potion` when it expires.
- **Permanent item upgrade**: call **Upgrade item `event itemstack`: add `10` to stat `damage` (multiplicative: `false`)** on an anvil-like event to add a flat upgrade to the held item.
