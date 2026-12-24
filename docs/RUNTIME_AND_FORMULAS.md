# Generated runtime, formulas and combat

## Generated files

When MCreator builds a NeoForge 1.21.1 workspace, the plugin's `neoforge-1.21.1/generator.yaml` adds nine base templates. They generate into `<package>/rpgstats/` of the mod:

| File | Purpose |
| --- | --- |
| `RpgStatsData.java` | Generated from the workspace configuration: stats, rarities, categories, items, reforges, enchantment bonuses, tooltip and combat toggles, plus the `MODID` constant. Rewritten on every build; do not edit manually. |
| `RpgStatAccumulator.java` | Pure Java accumulation engine: `addBase`, `addAdditive`, `addMultiplicative`, `getBase`, `getAdditiveTotal`, `getMultiplier`, `getFinal`, `snapshotFinal`, `merge`. |
| `RpgStatFormat.java` | Pure Java number/stat formatting (0-3 decimals, HALF_UP rounding, percent sign, `+`/`-` sign for tooltip values). |
| `RpgStatsEngine.java` | Item and player stat calculation, item IDs, active reforge and upgrade lookup, player modifier add/remove/clear. |
| `RpgReforges.java` | Reforge applicability, apply/remove/get ID/get name, upgrades add/clear. |
| `RpgTooltips.java` | Builds Hypixel SkyBlock-style tooltip lines for an item stack: `buildTopLines` (reforge, signed stats, lore, ability block), `buildFooterLines` (`This item can be reforged!`, spacer, rarity and type line), `buildRarityLine`, `buildLines`, `parseMarkup` (lore colour tags) and `getRarityColor`. |
| `RpgStatsRegistry.java` | Registers the `player_modifiers` data attachment via `RegisterEvent`. |
| `RpgStatsEvents.java` | NeoForge event handlers: `ItemTooltipEvent` (recolours the item name with the rarity colour, puts the reforge/stats/lore/ability lines below it, hides the vanilla attribute lines, puts the reforgeable, spacer and rarity/type lines at the bottom), `PlayerTickEvent.Post` (health attribute), `LivingIncomingDamageEvent` (combat). |
| `RpgClientEvents.java` | Client-only NeoForge event handler (`RenderTooltipEvent.GatherComponents`) that removes the creative inventory tab name lines (blue lines such as `Combat`) from the tooltips of items with RPG statistics. |

`RpgStatsData.java` content is substituted by the plugin's `ModifyTemplateResultEvent` listener from `<workspace>/rpgstats/config.json`. The bundled template `neoforge-1.21.1/templates/rpgstats/rpgstats_data.java.ftl` contains a compilable empty fallback data class that is used only if the plugin listener cannot read the configuration.

Because the files are base templates, they are regenerated on every workspace build and are tracked by MCreator as generated files for the `neoforge-1.21.1` generator only.

## Package and imports

Every generated runtime file starts with `package <package>.rpgstats;`, where `<package>` is the mod's package from the workspace settings (for example `com.example.testmod`). The runtime uses only Minecraft/NeoForge classes and Java standard library classes; no external libraries are needed.

## Item calculation

`RpgStatsEngine.getItemAccumulator(ItemStack)` computes, for each stat:

1. **Base**: `items.<item id>.stats`.
2. **Reforge**: the active reforge (explicit tag or default reforge) contributes its `bonuses` and its `rarityBonuses[item rarity]`.
3. **Upgrades**: entries from the stack's `rpgstats_upgrades` tag (`additive` values added flat, `multiplicative` values divided by 100).
4. **Enchantments**: every matching `enchantmentBonuses` entry adds `value * level` (divided by 100 for multiplicative).

Items without a definition in `items` yield an empty accumulator (`0` for every stat).

## Tooltip format

The tooltip layout follows the Hypixel SkyBlock item tooltips; the example item on which it is based is the Terminator from the Hypixel SkyBlock Wiki. `RpgTooltips.buildTopLines(ItemStack)` builds the lines directly below the item name:

1. If `SHOW_REFORGE_LINE` is true and the item has an active reforge: `✦ <Reforge Name>`, bold, in the reforge colour.
2. For each stat in tooltip order (sorted by `order`, then configuration order): `<symbol> <Name>: <signed value>[%]`. The symbol and the value use the stat colour; the name is gray `#AAAAAA`; the line is not bold and not italic. Positive values and zero get a `+` sign (`+310`, `+250%`, `+0`), negative values keep their minus sign (`-25`). Values with `< 1e-9` absolute value are skipped unless `SHOW_ZERO_STATS` is true. `percent` stats get a `%` suffix; `decimals` controls digits after the decimal point (0-3, rounded half up).
3. The item's lore lines (`items.<id>.lore`), each parsed with `parseMarkup` (base colour gray).
4. The ability block, when `abilityName` is not empty:
   - `Ability: <abilityName>` in gold `#FFAA00`, followed on the same line by the activation key (`abilityActivation`, upper-cased) in bold yellow `#FFFF55`;
   - each `abilityDescription` line in gray with markup;
   - a `Soulflow Cost: 1⸎` style line (dark gray `#555555` label, dark aqua `#00AAAA` value) when both `abilityCostLabel` and `abilityCostValue` are set;
   - a `Cooldown: 0.25s` line (dark gray label, green `#55FF55` value) when `abilityCooldown` is set.

`RpgTooltips.buildFooterLines(ItemStack)` builds the bottom lines:

1. `This item can be reforged!` in dark gray `#555555` when `SHOW_REFORGEABLE_LINE` is true and `items.<id>.reforgeable` is true (the default).
2. An empty spacer line when the reforgeable line is shown.
3. The rarity line: bold rarity name and item type in the rarity colour, for example `LEGENDARY BOW` (`buildRarityLine`; the type is omitted for category `OTHER`), when `SHOW_RARITY_LINE` is true.

`RpgTooltips.buildLines(ItemStack)` returns the top lines followed by the footer lines.

Lore markup: `{black}`, `{dark_blue}`, `{dark_green}`, `{dark_aqua}`, `{dark_red}`, `{dark_purple}`, `{gold}`, `{gray}`, `{dark_gray}`, `{blue}`, `{green}`, `{aqua}`, `{red}`, `{light_purple}`, `{yellow}`, `{white}` (plus common aliases such as `{grey}`, `{orange}`, `{cyan}`, `{pink}`), a hex colour such as `{#12ab34}`, `{bold}`, `{italic}` and `{reset}`. Unknown tags stay as plain text.

All lines are literal `Component.literal(...)` values with explicit RGB colours and `italic=false`. No language keys are needed, so tooltips are identical on clients without the mod's language files and change immediately when the stack's reforge/upgrades change.

`RpgStatsEvents.onItemTooltip(ItemTooltipEvent)` places the lines in the final item tooltip:

1. It copies the item stack and sets the copy's `minecraft:attribute_modifiers` component with `withTooltip(false)`, so the vanilla attribute lines (`When in Main Hand: +7 Attack Damage`, `Attack Speed`, ...) are hidden. The real stack is not changed.
2. It rebuilds the vanilla tooltip lines of the copy (item name, enchantment lines, item-specific lines, advance tooltip lines).
3. It clears the event tooltip and writes: the item name recoloured in the RPG rarity colour (not italic), the top lines from `buildTopLines`, the remaining vanilla lines (for example enchantments), and finally the footer lines from `buildFooterLines`.

Items without a definition in `items` are ignored, so they keep the normal vanilla tooltip with their attribute lines. A thread-local guard prevents the rebuilt tooltip call from re-entering the listener.

In the creative inventory search tab, Minecraft adds the names of the creative inventory tabs that contain the hovered item (blue lines such as `Combat`) to the tooltip after `ItemTooltipEvent`. `RpgClientEvents.onGatherTooltipComponents(RenderTooltipEvent.GatherComponents)` removes those lines for items with RPG statistics: an element is removed when it is a component with the display name of a creative tab (from `CreativeModeTabs.allTabs()`) and the blue legacy colour. Other lines (statistic lines, the item name, enchantment lines, the rarity line and any other blue line that is not a tab name) are kept. The helper `RpgClientEvents.isCreativeTabLine(FormattedText, TextColor, Set<String>)` contains the match rule.

Example built lines from the server verification (diamond sword, Fierce reforge, Sharpness I, additive and multiplicative upgrades, default settings):

```text
✦ Fierce
❁ Damage: +149
❁ Strength: +68
☣ Crit Chance: +12%
☠ Crit Damage: +50%
This item can be reforged!

LEGENDARY SWORD
```

Terminator bow example (`minecraft:bow` from the example configuration), `buildLines`:

```text
❁ Damage: +310
❁ Strength: +50
☠ Crit Damage: +250%
⚔ Attack Speed: +40%
Shot Cooldown: 0.5s
Shoots 3 arrows at once.
Can damage endermen.
Divides your Crit Chance by 4!
Shortbow: Instantly shoots!
☠ Requires Enderman Slayer 7.
Ability: Salvation LEFT CLICK
Can be cast after landing 3 hits.
Shoot a beam, penetrating up to 5 enemies.
The beam always crits.
Soulflow Cost: 1⸎
Cooldown: 0.25s
This item can be reforged!

LEGENDARY BOW
```

Full sword tooltip in the server test:

```text
Diamond Sword
✦ Fierce
❁ Damage: +149
❁ Strength: +68
☣ Crit Chance: +12%
☠ Crit Damage: +50%
Sharpness I
This item can be reforged!

LEGENDARY SWORD
```

## Combat integration

All combat behavior is controlled by the `combat` settings in `config.json` (and the **Settings and validation** tab):

```json
"combat": { "enabled": true, "critEnabled": true, "defenseEnabled": true, "healthEnabled": true }
```

When `enabled` is false, the combat handlers and the health attribute modifier do nothing.

### Incoming damage (`RpgStatsEvents.onIncomingDamage`)

On `LivingIncomingDamageEvent` with a positive, finite amount:

1. **Attacker damage stat**: if the damage source entity is a player different from the target, the attacker's combined `damage` stat is added to the amount: `amount += damage`.
2. **Critical hit** (when `critEnabled`): if the attacker's combined `crit_chance` is greater than 0 and `random * 100 < min(crit_chance, 100)`, the amount is multiplied by `1 + max(0, crit_damage) / 100`. The critical damage stat is the bonus beyond the normal hit (a `50%` crit damage stat multiplies by `1.5`).
3. **Defense** (when `defenseEnabled`): if the target is a player with `defense > 0`, the amount is multiplied by `100 / (100 + defense)`. For example, 100 incoming damage with 25 defense becomes `100 * 100 / 125 = 80`.
4. The new amount is written back only when it is finite and `>= 0`. Zero or non-positive damage events are ignored and stay unchanged.

Verified examples from the server test (diamond sword with Sharp default reforge = 143 damage, crit damage 35):

- Normal hit on 100 base damage: `100 + 143 = 243`.
- Critical hit: `243 * 1.35 = 328.05`.
- Player target with 25 defense taking 100: `80`.
- Target with no defense taking 10: `10`.

### Health stat (`RpgStatsEvents.onPlayerTick` / `updateHealthModifier`)

When `enabled` and `healthEnabled` are true, the server updates the player's `Attributes.MAX_HEALTH` every 20 ticks with a transient additive modifier with ID `<modid>:rpg_health` (for example `testmod:rpg_health`). The modifier amount is the player's combined `health` stat, clamped to at least `-19` so maximum health never drops below 1 (vanilla base health is 20). When the health stat is 0 the modifier is removed. Current health is clamped to the new maximum when needed.

Verified examples: helmet with Heavy reforge gives health 50 -> max health attribute `20 + 50 = 70`; adding a persistent health modifier of 15 gives `75`; removing the player modifiers drops it to `20 + 40 = 60`.

## Java API for generated mods and plugins

All classes are in `<package>.rpgstats` (for example `com.example.testmod.rpgstats`). Useful entry points:

| Method | Returns | Description |
| --- | --- | --- |
| `RpgStatsEngine.getPlayerStat(Player, String statId)` | `double` | Combined final value of one stat for a player. |
| `RpgStatsEngine.getPlayerAccumulator(Player)` | `RpgStatAccumulator` | All combined stats of a player; `snapshotFinal()` returns a map. |
| `RpgStatsEngine.getItemStat(ItemStack, String statId)` | `double` | Final value of one stat on an item stack. |
| `RpgStatsEngine.getItemBaseStat(ItemStack, String statId)` | `double` | Base value of one stat on an item stack. |
| `RpgStatsEngine.getItemAccumulator(ItemStack)` | `RpgStatAccumulator` | All final item stats. |
| `RpgStatsEngine.addPlayerModifier(Player, String statId, double amount, boolean multiplicative, String source)` | `boolean` | Adds a persistent player modifier; rejects unknown stats, non-finite values, multiplicative `<= -100`. |
| `RpgStatsEngine.removePlayerModifiers(Player, String source)` | `int` | Removes all modifiers of a source; returns the count. |
| `RpgStatsEngine.clearPlayerModifiers(Player)` | `int` | Removes all persistent modifiers of a player. |
| `RpgReforges.canApplyReforge(ItemStack, String reforgeId)` | `boolean` | Existence and applicability check. |
| `RpgReforges.applyReforge(ItemStack, String reforgeId)` | `boolean` | Applies a reforge; false when not applicable. |
| `RpgReforges.removeReforge(ItemStack)` | `boolean` | Removes the reforge with an explicit none marker. |
| `RpgReforges.getReforgeId(ItemStack)` / `getReforgeName(ItemStack)` | `String` | Active reforge ID or display name; empty when none. |
| `RpgReforges.addUpgrade(ItemStack, String statId, double amount, boolean multiplicative)` | `boolean` | Adds an upgrade modifier to the stack. |
| `RpgReforges.clearUpgrades(ItemStack)` | `boolean` | Removes all upgrades from the stack. |
| `RpgTooltips.buildLines(ItemStack)` | `List<Component>` | All added tooltip lines: top lines (reforge, stats, lore, ability) and footer lines (reforgeable, spacer, rarity and type). |
| `RpgTooltips.buildTopLines(ItemStack)` / `buildFooterLines(ItemStack)` | `List<Component>` | Top lines / footer lines of an item stack. |
| `RpgTooltips.buildRarityLine(ItemStack)` | `Component` | Rarity and type line (for example `LEGENDARY BOW`) or `null` when disabled. |
| `RpgTooltips.parseMarkup(String text, int baseColor)` | `Component` | Parses a lore line with colour tags (`{gold}`, `{red}`, `{#rrggbb}`, `{bold}`, `{reset}`, ...). |
| `RpgStatsData.STATS`, `STAT_ORDER`, `ITEMS`, `REFORGES`, `RARITIES`, `CATEGORIES`, `ENCHANTMENT_BONUSES` | maps/lists | Generated configuration data. `ITEMS` entries include `lore`, `abilityName`, `abilityActivation`, `abilityDescription`, `abilityCostLabel`, `abilityCostValue`, `abilityCooldown` and `reforgeable`. |
| `RpgStatFormat.buildStatLine(RpgStatsData.RpgStat, double)` | `String` | Formats a stat line, e.g. `❁ Damage: +129`. |
| `RpgStatFormat.formatSignedValue(RpgStatsData.RpgStat, double)` | `String` | Signed value text for tooltips: `+310`, `+250%`, `+0`, `-25`. |

Example custom procedure Java code (or a custom mod class):

```java
import com.example.testmod.rpgstats.RpgStatsEngine;
import com.example.testmod.rpgstats.RpgReforges;
import net.minecraft.world.item.ItemStack;

double strength = RpgStatsEngine.getPlayerStat(player, "strength");
if (RpgReforges.canApplyReforge(stack, "fierce")) {
    RpgReforges.applyReforge(stack, "fierce");
}
```

## Event registration

`RpgStatsRegistry` is annotated with `@EventBusSubscriber(modid = RpgStatsData.MODID)` and registers the attachment type on `RegisterEvent`:

```java
(event) -> event.register(RpgStatsRegistry.PLAYER_MODIFIERS, builder -> builder
        .serialize((Supplier<CompoundTag>) CompoundTag::new, (tag, tag2) -> tag2.merge(tag))
        .copyOnDeath());
```

`RpgStatsEvents` is also annotated with `@EventBusSubscriber(modid = RpgStatsData.MODID)` and has static `@SubscribeEvent` methods for `ItemTooltipEvent`, `PlayerTickEvent.Post` and `LivingIncomingDamageEvent`. No changes to the generated mod constructor are required: the classes register themselves via the annotation and `RpgStatsData.MODID`.

## Data stored on items and players

| Location | Tag / key | Content |
| --- | --- | --- |
| Item stack `minecraft:custom_data` | `rpgstats_reforge` (string) | Reforge ID, or `""` for explicit none. |
| Item stack `minecraft:custom_data` | `rpgstats_upgrades` (compound) | `additive`: stat -> sum; `multiplicative`: stat -> sum of percentage points. |
| Player attachment `<modid>:player_modifiers` | `modifiers` (list of compounds) | Each entry: `stat` (string), `value` (double), `multiplicative` (boolean), `source` (string). |
