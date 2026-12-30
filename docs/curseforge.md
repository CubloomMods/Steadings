<!-- Text for the CurseForge project page. The picture links work once this is merged into main. -->

![A stone church with a tall spire in a snowy forest at golden hour](https://raw.githubusercontent.com/CubloomMods/Steadings/main/docs/images/church.jpg)

Inhabited **landmarks** for Minecraft 1.21.1 (NeoForge) and 1.20.1 (Forge), made for modpack creators. You bring a structure template and a small JSON file; Steadings makes it generate in the world, puts your residents in it (any entity from any mod) and fills its chests from your loot tables. No Java, no datapack and no rebuilding.

The mod depends only on its loader.

Steadings generates **nothing** until you configure a landmark.

## What a landmark can be

**On land or on water.** A church in the snow, or a ship riding the open sea.

![A wooden ship with white sails on calm water](https://raw.githubusercontent.com/CubloomMods/Steadings/main/docs/images/ship.jpg)

**Lived in.** Residents spawn where you place them, stay close to home and can come back after they die.

![A captain and two sailors on the deck of the ship](https://raw.githubusercontent.com/CubloomMods/Steadings/main/docs/images/crew.jpg)

![A priest and an iron golem inside the church](https://raw.githubusercontent.com/CubloomMods/Steadings/main/docs/images/inside.jpg)

**It answers back.** Hit the captain and the landmark can speak, call help and remember you.

![The captain shouting about mutiny while a vindicator arrives](https://raw.githubusercontent.com/CubloomMods/Steadings/main/docs/images/reaction.jpg)

The buildings in these pictures are **not part of Steadings**. Church from [GYREE Structures](https://modrinth.com/datapack/gye-structures) by gye20 ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)), ship from [Ships](https://modrinth.com/mod/ships) by EMD123 (Apache-2.0). Residents, loot and anchor were added for the pictures, which use the Complementary Reimagined shaders.

## What you can configure

- **Buildings:** your own templates, or ones another installed mod ships, without copying them.
- **Where they appear:** biomes, one `spacing` setting for how rare, and land, water, sea floor or a fixed height.
- **The ground around them:** blended to the building, and cleared and sloped for one dug into a hill.
- **Residents:** any mob, including modded ones, with respawning, a home area and protection. Some mods' custom AI may not follow every setting.
- **Safety:** keep monsters from spawning in and around a landmark.
- **Loot:** chests filled from your own loot tables.
- **Reactions:** speak, attack, flee, call reinforcements or run a command when players act.
- **Announcements:** name a landmark and tell the whole server who destroyed it.
- **Standing:** each landmark remembers how each player has treated it.
- **Anchor:** any block, even one already in the building. Remove it and the landmark is destroyed, so its residents stop respawning.

## How it works

1. Save your build with a structure block.
2. Put the file in `config/steadings/templates/` and add a small JSON file in `config/steadings/landmarks/`, with the positions of residents, loot and the anchor.
3. Restart, and it generates in new chunks.

## Versions

| Minecraft | Loader |
| --- | --- |
| 1.21.1 | NeoForge 21.1.268 or newer 21.1 |
| 1.20.1 | Forge 47.4 or newer |

What differs between the versions is in [Versions](https://github.com/CubloomMods/Steadings/blob/main/docs/guide/versions.md). Full instructions are in the [guide](https://github.com/CubloomMods/Steadings/blob/main/docs/guide/README.md). Clients and servers both need Steadings installed.

Save your builds in the Minecraft version you play.
