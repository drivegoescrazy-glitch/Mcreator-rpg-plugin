# Weapon designer and item import

`weapon-designer.html` is a standalone HTML page (no server, no internet connection, no external libraries) that designs a weapon, previews its Hypixel SkyBlock-style tooltip and exports a `.rpgstats.json` file. The MCreator plugin imports that file, adds the statistics/rarity/item to the workspace configuration and creates a real MCreator **Item** mod element for the weapon.

## Open the designer

- Use the copy attached to the release: `rpg-weapon-designer.html`.
- Or open `designer/weapon-designer.html` from the repository, or `dist/rpg-weapon-designer.html`.
- Or in MCreator open the **RPG Statistics** tab, **Items** tab, and click **Save weapon designer HTML...**. The plugin writes `weapon-designer.html` to `<workspace>/rpgstats/weapon-designer.html`.

Open the file in any modern browser (Chrome, Edge, Firefox, Safari). Everything runs locally in the page.

## Interface

The page has a dark, compact layout with a sticky header (weapon name, element badge, actions), a section navigation bar and two columns on desktop: the editor on the left and a sticky live tooltip preview on the right. On small screens the columns stack, the navigation scrolls horizontally, a bottom action bar shows **Preview**, **Load** and **Export**, and **Preview** opens the live tooltip in a bottom sheet that can be closed with the backdrop or the close button. Inputs use a 16px font on mobile so the browser does not zoom in, and the layout respects device safe areas.

When the page opens it shows the Terminator example (`Terminator`, `terminator`, `BOW`, `LEGENDARY`, texture `minecraft:bow`, damage 310, strength 50, crit damage 250, attack speed 40, 6 lore lines, the `Salvation` ability block and **Reforgeable** enabled).

## Design a weapon

| Section | Fields |
| --- | --- |
| Weapon | Name (display name, for example `Ember Blade`), registry name (for example `ember_blade`; derived from the name until you edit it manually), category (`SWORD`, `AXE`, `BOW`, `CROSSBOW`, `TOOL`, `ARMOR`, `ACCESSORY`, `OTHER`), attack damage, attack speed, durability, default reforge ID, **Create MCreator item** checkbox. The header shows the MCreator element name (for example `EmberBlade`). |
| Texture | A segmented toggle selects **Generated icon (rarity colour)** or **Vanilla Minecraft texture**. For a vanilla texture, choose one of 96 vanilla item textures (swords, axes, pickaxes, shovels, hoes, ranged items, armor and common items) or type any vanilla item ID in **Other vanilla item ID** (for example `golden_sword` or `minecraft:nether_star`). The hint below the fields shows the Minecraft texture reference that the item will use. |
| Rarity | Rarity chips (COMMON to SPECIAL by default). Selecting a chip shows the rarity editor: ID, display name, `#RRGGBB` colour and order. You can add a new rarity (it is selected at once) and delete the selected rarity. The selected rarity is used for the weapon and its tooltip. |
| Statistics | One card per stat with a colour dot, symbol, name, percent/decimals summary, an enable switch and a value field. **⚙** (or clicking the row) expands the options: display name, symbol, colour, decimals (0-3), order, **Percent** flag and description. A stat can be removed, and a new stat can be added with name, symbol, colour and percent flag (ID is derived from the name). |
| Lore and ability | **Lore lines** text area (one line per entry, maximum 20 lines × 200 characters) with colour-tag insertion buttons for the text area you last focused (lore or ability description). Ability block fields: ability name, activation key (for example `LEFT CLICK`), description lines, cost label, cost value and cooldown text. An empty ability name hides the whole ability block. A **Reforgeable** switch controls the `This item can be reforged!` line. |
| Preview | Live SkyBlock-style tooltip with an item icon chip showing the rarity and type: item name in the rarity colour, reforge line, stats with signed values (`❁ Damage: +310`), lore lines with markup colours, ability block, cost and cooldown lines, `This item can be reforged!`, blank spacer and the bold rarity and type line (`LEGENDARY BOW`). |
| Files | **Export design (.rpgstats.json)** downloads `\<registryName\>.rpgstats.json` and shows a status message. **Load design file** loads a previously exported file back into the page. **Reset** restores the Terminator example. |

### Lore colour tags

Lore lines and ability description lines support inline markup:

`{black}`, `{dark_blue}`, `{dark_green}`, `{dark_aqua}`, `{dark_red}`, `{dark_purple}`, `{gold}`, `{gray}`, `{dark_gray}`, `{blue}`, `{green}`, `{aqua}`, `{red}`, `{light_purple}`, `{yellow}`, `{white}`, a hex colour such as `{#00ffaa}`, `{bold}`, `{italic}` and `{reset}`. Unknown tags stay as plain text. Text without a tag is gray.

## Export file format

```json
{
  "format": "rpgstats-designer",
  "version": 1,
  "stats": [
    { "id": "damage", "name": "Damage", "symbol": "❁", "color": "#ff5555", "percent": false, "decimals": 0, "order": 10, "description": "" },
    { "id": "attack_speed", "name": "Attack Speed", "symbol": "⚔", "color": "#ffff55", "percent": true, "decimals": 0, "order": 45, "description": "" }
  ],
  "items": [
    {
      "name": "Terminator",
      "registryName": "terminator",
      "createItem": true,
      "category": "BOW",
      "rarity": { "id": "LEGENDARY", "name": "LEGENDARY", "color": "#ffaa00", "order": 40 },
      "attackDamage": 2.0,
      "attackSpeed": 1.5,
      "durability": 0,
      "defaultReforge": "",
      "texture": "minecraft:bow",
      "reforgeable": true,
      "lore": [
        "{dark_gray}Shot Cooldown: {green}0.5s",
        "{gray}Shoots {aqua}3{gray} arrows at once.",
        "{red}Divides your Crit Chance by 4!",
        "{gold}Shortbow: Instantly shoots!",
        "{red}☠ Requires Enderman Slayer 7."
      ],
      "ability": {
        "name": "Salvation",
        "activation": "LEFT CLICK",
        "description": [
          "Can be cast after landing {gold}3{gray} hits.",
          "The beam always crits."
        ],
        "costLabel": "Soulflow Cost",
        "costValue": "1⸎",
        "cooldown": "0.25s"
      },
      "stats": { "damage": 310, "strength": 50, "crit_damage": 250, "attack_speed": 40 }
    }
  ]
}
```

- `rarity` may also be a plain string (the ID of an existing or newly named rarity). `items` may contain several weapons; each one is imported.
- `stats` lists the stat definitions used by the page (the built-in definitions plus any custom stat the weapon uses). The item `stats` object holds the values for this weapon.
- `lore` may be an array of lines or one string with `\n` line breaks. `ability` is optional. Empty lines are removed, each line is trimmed and limited to 200 characters and at most 20 lines are kept. Ability name is limited to 64 characters, activation to 32, cost label and value to 48 and cooldown to 32.
- `reforgeable` defaults to `true` when missing, so old design files without the field still import with the `This item can be reforged!` line.
- `texture` is optional:
  - An empty string or a missing field generates a 16x16 PNG icon in the rarity colour.
  - `minecraft:<name>` (or only `<name>`) makes the MCreator item use that vanilla Minecraft item texture, for example `minecraft:diamond_sword` gives the model texture `minecraft:item/diamond_sword`. No texture file is added to the workspace. The name is normalized to lowercase and the `minecraft:` and `item/` prefixes are removed. A name that is not a valid vanilla item texture ID (lowercase letters, digits and underscores) is reported as a warning and the generated icon is used instead.
- Design files exported by version 1.2.0 (without `lore`, `ability` and `reforgeable`) load in the new page and still import into the plugin; the new fields default to empty lore, no ability block and reforgeable true.

## Import into MCreator

1. Open your NeoForge 1.21.1 workspace and select the **RPG Statistics** vertical tab.
2. Open the **Items** inner tab and click **Import weapon design...**.
3. Select the exported `.rpgstats.json` file.

The import does the following:

1. **Parse and check the file.** A file without `"format": "rpgstats-designer"` or with invalid content is rejected with a message and nothing is changed.
2. **Add missing definitions to `rpgstats/config.json`:**
   - statistics that do not exist yet (matched by ID) are added;
   - a rarity that does not exist yet is added (ID is converted to uppercase, for example `mythic_plus`);
   - the category is added when it is new (category IDs must be configured; import adds them);
   - the item definition is added under the key `<modid>:<registryName>` (for example `testmod:ember_blade`) with the category, rarity, default reforge, statistic values, lore lines, ability fields and `reforgeable` value.
   - Existing statistics, rarities and categories with the same ID keep their current definitions. An unknown default reforge is kept as a warning (reforge IDs are not created by the designer).
3. **Validate and save** the configuration. If the configuration has errors, the screen shows them and the file on disk is not overwritten.
4. **Create the MCreator item** when **Create MCreator item** is enabled:
   - the element name is the weapon name in CamelCase (`Ember Blade` -> `EmberBlade`), and the registry name is the registry name from the design (`ember_blade`);
   - when `texture` is empty, a 16x16 PNG item texture in the rarity colour is created in the workspace item textures folder (`ember_blade.png`, with a numeric suffix if that name is used). When `texture` is a vanilla texture, no file is created: the item element stores `minecraft:<name>` and the generated model uses `minecraft:item/<name>`;
   - an Item mod element is added to the workspace with the display name, MCreator rarity (`COMMON`, `UNCOMMON`, `RARE` or `EPIC`, mapped from the RPG rarity), creative tab (`COMBAT` for sword/axe/bow/crossbow/armor, `TOOLS` otherwise), stack size 1, melee damage and attack speed, durability, texture and item model. The model is `Normal` (`item/generated`) for generated icons and for bow, crossbow, armor, accessory and other categories. With a vanilla texture, `SWORD`, `AXE` and `TOOL` categories use the `Tool` model (`item/handheld`), so the vanilla sword and tool sprites look like the vanilla item in hand;
   - the element definition `elements/EmberBlade.mod.json` is stored, the workspace is saved, and the item code, model, texture reference and language entry are generated right away;
   - the item appears in the MCreator item list and in item pickers as `CUSTOM:EmberBlade`, with the element icon.
5. The **Items** tab refreshes and the MCreator workspace tabs reload. Click **Build** to compile the mod with the new item.

If an item with the same MCreator element name already exists in the workspace, the import keeps it and reports that it was not created again. The configuration item definition is still updated.

## Notes

- The designer changes only the RPG statistics configuration and the MCreator item; reforges, enchantment bonuses and tooltip/combat toggles stay as they are in the workspace.
- Attack damage and attack speed go into the item's melee attributes in MCreator. The RPG tooltip of the item hides these vanilla attribute lines and shows the RPG statistics, lore and ability block instead.
- The tooltip preview in the designer follows the plugin runtime order and colours: reforge line, signed stat lines, lore, ability block, `This item can be reforged!`, spacer and the bold rarity and type line at the bottom. The item name in the preview uses the selected rarity colour.
- Without a vanilla texture, the item texture is a generated 16x16 sword icon in the rarity colour. Replace it in MCreator's texture editor if you want custom art, or select a vanilla Minecraft texture in the designer to use a vanilla item sprite without adding a texture file.
- Importing the same design again updates the configuration values but does not create a second item element.
