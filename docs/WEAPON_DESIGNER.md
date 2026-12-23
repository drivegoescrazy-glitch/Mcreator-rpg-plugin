# Weapon designer and item import

`weapon-designer.html` is a standalone HTML page (no server, no internet connection, no external libraries) that designs a weapon and exports a `.rpgstats.json` file. The MCreator plugin imports that file, adds the statistics/rarity/item to the workspace configuration and creates a real MCreator **Item** mod element for the weapon.

## Open the designer

- Use the copy attached to the release: `rpg-weapon-designer.html`.
- Or open `designer/weapon-designer.html` from the repository, or `dist/rpg-weapon-designer.html`.
- Or in MCreator open the **RPG Statistics** tab, **Items** tab, and click **Save weapon designer HTML...**. The plugin writes `weapon-designer.html` to `<workspace>/rpgstats/weapon-designer.html`.

Open the file in any modern browser (Chrome, Edge, Firefox, Safari). Everything runs locally in the page.

## Design a weapon

| Section | Fields |
| --- | --- |
| Weapon | Name (display name, for example `Ember Blade`), registry name (for example `ember_blade`; derived from the name when empty), category (`SWORD`, `AXE`, `BOW`, `CROSSBOW`, `TOOL`, `ARMOR`, `ACCESSORY`, `OTHER`), attack damage, attack speed, durability, default reforge ID, **Create MCreator item** checkbox. |
| Rarity | Add a rarity, select it, edit its ID, name, `#RRGGBB` colour and order. The selected rarity is used for the weapon. |
| Statistics | Add a statistic card, select it and edit its ID, name, symbol, `#RRGGBB` colour, decimals (0-3), order, **Percent** flag and value for this weapon. |
| Preview | Live tooltip preview in the same order as in game (reforge line, stats, rarity line) with the chosen colours. |
| Files | **Export design (.rpgstats.json)** downloads the design file. **Load design file** loads a previously exported file back into the page. **Reset** restores the page defaults. |

The export file has this format:

```json
{
  "format": "rpgstats-designer",
  "version": 1,
  "stats": [
    { "id": "damage", "name": "Damage", "symbol": "❁", "color": "#ff5555", "percent": false, "decimals": 0, "order": 10, "description": "" }
  ],
  "items": [
    {
      "name": "Ember Blade",
      "registryName": "ember_blade",
      "createItem": true,
      "category": "SWORD",
      "rarity": { "id": "MYTHIC_PLUS", "name": "MYTHIC+", "color": "#ff55ff", "order": 80 },
      "attackDamage": 9.5,
      "attackSpeed": 1.6,
      "durability": 2000,
      "defaultReforge": "fierce",
      "stats": { "damage": 180, "strength": 40 }
    }
  ]
}
```

`rarity` may also be a plain string (the ID of an existing or newly named rarity). `items` may contain several weapons; each one is imported.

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
   - the item definition is added under the key `<modid>:<registryName>` (for example `testmod:ember_blade`) with the category, rarity, default reforge and stat values.
   - Existing statistics, rarities and categories with the same ID keep their current definitions. An unknown default reforge is kept as a warning (reforge IDs are not created by the designer).
3. **Validate and save** the configuration. If the configuration has errors, the screen shows them and the file on disk is not overwritten.
4. **Create the MCreator item** when **Create MCreator item** is enabled:
   - the element name is the weapon name in CamelCase (`Ember Blade` -> `EmberBlade`), and the registry name is the registry name from the design (`ember_blade`);
   - a 16x16 PNG item texture in the rarity colour is created in the workspace item textures folder (`ember_blade.png`, with a numeric suffix if that name is used);
   - an Item mod element is added to the workspace with the display name, MCreator rarity (`COMMON`, `UNCOMMON`, `RARE` or `EPIC`, mapped from the RPG rarity), creative tab (`COMBAT` for sword/axe/bow/crossbow/armor, `TOOLS` otherwise), stack size 1, melee damage and attack speed, durability, texture and normal item model;
   - the element definition `elements/EmberBlade.mod.json` is stored, the workspace is saved, and the item code, model, texture reference and language entry are generated right away;
   - the item appears in the MCreator item list and in item pickers as `CUSTOM:EmberBlade`, with the element icon.
5. The **Items** tab refreshes and the MCreator workspace tabs reload. Click **Build** to compile the mod with the new item.

If an item with the same MCreator element name already exists in the workspace, the import keeps it and reports that it was not created again. The configuration item definition is still updated.

## Notes

- The designer changes only the RPG statistics configuration and the MCreator item; reforges, enchantment bonuses and tooltip/combat toggles stay as they are in the workspace.
- Attack damage and attack speed go into the item's melee attributes in MCreator. The RPG tooltip of the item hides these vanilla attribute lines and shows the RPG statistics instead.
- The item texture is a generated 16x16 sword icon in the rarity colour. Replace it in MCreator's texture editor if you want custom art.
- Importing the same design again updates the configuration values but does not create a second item element.
