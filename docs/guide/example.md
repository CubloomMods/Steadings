# Example landmark

A complete landmark to copy and change: [`examples/outpost/`](../../examples/outpost/). Steadings does not load it until you copy it.

## What you get
A small cabin with a porch, in plains and forests.

| Part | In the outpost |
| --- | --- |
| Residents | A cartographer (`keeper`) and an iron golem (`guard`) |
| Anchor | On a stone block in the back left corner, seen from the door |
| Loot | A chest in the other back corner, from `steadings:outpost` |
| Reactions | Hitting the keeper calls the guard; removing the anchor does too and makes the keeper flee |

## Install
1. Copy the `landmarks`, `templates` and `loot_tables` folders into `config/steadings/`.
2. Run `/steadings validate` if the world is open, then reopen it or restart the server.
3. In new land, run `/steadings locate outpost` and go there.

## Change it
- **Rules:** edit `landmarks/outpost.json`, see [Landmarks](landmarks.md), [Residents](residents.md) and [Reactions](reactions.md).
- **Loot:** edit `loot_tables/outpost.json`, see [Loot](loot.md).
- **Building:** load it with a structure block, change it and save it again.

To load it in game, copy `outpost.nbt` to `<world>/generated/minecraft/structures/`, then use a structure block in **LOAD** mode with the name `outpost`. The residents' positions are in `landmarks/outpost.json`; if you move things, change them there.

## Remove it
Delete `landmarks/outpost.json`, `templates/outpost.nbt` and `loot_tables/outpost.json`, then restart. Outposts already built stay where they are.
