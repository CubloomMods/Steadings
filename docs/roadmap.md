# Roadmap

Work left to do in Steadings.

## 0.3.0 release readiness

Tracked in [Issue #7](https://github.com/CubloomMods/Steadings/issues/7).

- Test all features together.
- Fix regressions.
- Prepare documentation and the release.

## Standards adoption

- Choose an analysis check beyond compiling.

## Checks still open before the release
Not covered by the automated tests or by any run so far:

- A villager resident restocking its trades.
- The water rule seen in a client, on coasts and rivers.
- Loot in a client: renaming in an anvil and saving the template, opening single and double chests, player luck.
- Loot containers from other mods.
- Modded terrain generators.
- Reactions in a real client: messages, fleeing and chasing as a player sees them, and a real player's death and return.
- Reactions with modded mobs, wardens and residents that change dimension.
- Anchors that are other blocks, in singleplayer, with modded blocks and beside mods that change lighting or collision.

## Later

- Faster generation with very small `spacing`: it needs a cache in world generation, which the architecture rules out so far.
- Equivalent Access integration is optional and needs separate repository authorization.
