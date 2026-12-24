# Modular Amulets 1.0.0-alpha.3
NeoForge 1.21.1 / Java 21 / GeckoLib 4.8.4 / Create 6.0.10 / Curios 9.5.1.
This is a separate project, independent of Masterki and GTS. Masterki's registered-item auto-catalog can see the fixed base crystal item IDs; curated prices and component-aware trading are not implemented. Do not sell custom component-bearing stacks to generic shops that strip components.
## Play
- Press vanilla ingredients on Create's depot to create base crystals. Recipes are in data/modularamulets/recipe.
- Put two crystals into a Basin underneath a Mechanical Press. The compacting recipe consumes exactly two; a custom result preserves their actual data. Repeat recursively, no fixed combination registry. No mixer recipes.
- Craft pendant, hold it in main hand with crystal in offhand, right-click. Equip assembled amulet in Curios necklace slot. Sneak + use with amulet in main hand to extract.
- Amethyst provides night vision and creeper repellent. Onyx repels independently. Effects refresh while equipped, expire naturally after removal (up to 13 s).
- Admin: /amulets create FF00FF; hold item, /amulets color 00FFAA; /amulets effect minecraft:night_vision 1 (0 removes); /amulets repel 12; /amulets frame 555555; /amulets name My Amulet; /amulets template save my_amulet; /amulets template load my_amulet.
- RGB weighted by arbitrary-precision mass; level sums limited to Minecraft's 256 representable levels; repel radius limited to 32 blocks. No arbitrary cap on recipe combinations.
## Alpha limitations
Open /amulets_editor to preview a crystal in game and send administrative edit commands (server permission checks apply). The renderer draws a closed faceted gem mesh inside the animated GeckoLib gem bone, with directional highlight and tint. The fallback exported model uses cubes; no PBR shaders or editable Blockbench project for the exact facet mesh yet. Curios neck renderer uses spring motion on the pendant bone; only idle clip currently wired to GeckoLib controller, other clips exported. Actual Create transaction, client visuals and gameplay need in-game testing. Build check runs pure fusion tests.

Alpha.3: mirrored gemstone crowns; direct body-relative GeckoLib render with chest clearance; dedicated amulet slot and charm/necklace compatibility. Only one worn amulet is active (dedicated slot takes priority).
