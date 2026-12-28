# Reactions

What a landmark does when players act.

## Reactions
A landmark can answer what players do to it. Everything is optional: without `reactions` it behaves as usual.

```json
{
  "template": "camp.nbt",
  "biomes": ["minecraft:plains"],
  "residents": {
    "guard": { "entity": "minecraft:iron_golem", "homeRadius": 24, "at": [[4, 1, 4]] },
    "villager": { "entity": "minecraft:villager", "at": [[6, 1, 4]] }
  },
  "anchor": { "at": [5, 0, 4] },
  "reactions": {
    "attacked": [
      { "if": { "destroyed": false }, "cooldownSeconds": 30, "then": [
        { "do": "say", "speaker": "guard", "text": "To arms!" },
        { "do": "attack", "who": "guard", "seconds": 60 },
        { "do": "spawn", "entity": "minecraft:pillager", "count": 2, "maxAlive": 4, "attack": true }
      ]}
    ],
    "destroyed": [
      { "then": [
        { "do": "favor", "amount": -50 },
        { "do": "attack", "who": "guard", "permanent": true, "ignoreHome": true },
        { "do": "flee", "who": "villager", "seconds": 120 }
      ]}
    ]
  }
}
```

### Limits
Beside the events, `reactions` takes two optional settings:

```json
"reactions": {
  "reinforcements": { "reach": 3, "height": 2, "limit": 32 },
  "standing": { "min": -100, "max": 100 },
  "attacked": []
}
```

The values shown are what you get without them.

| Field | Range | Meaning |
| --- | --- | --- |
| `reinforcements.reach` | `1` to `16` | How far sideways from their place reinforcements appear |
| `reinforcements.height` | `0` to `16` | How far up or down. Only the 1024 places nearest the centre are tried |
| `reinforcements.limit` | `1` to `128` | Most alive for one landmark, over all its rules |
| `standing.min`, `standing.max` | up to `10000` either way, with `0` inside | The range of standing; conditions must lie within it |

Reinforcements take the nearest free places first. With the usual `height`, raising `reach` past about `8` changes nothing, as the 1024 nearest places are all closer.

### Announcing to the server
Tell everyone who destroyed a landmark:
```json
{
  "name": "Old Watchtower",
  "reactions": {
    "destroyed": [
      { "then": [ { "do": "say", "to": "all", "text": "{player} destroyed {landmark}!" } ] }
    ]
  }
}
```

- A line with `{player}` is not sent when nobody can be named, such as when a command removes the anchor, or when that player is offline.
- A line without `{player}`, such as `"{landmark} has fallen."`, is sent to `"all"` however the landmark was destroyed.
- Nothing is announced unless a landmark's file says so.
- `"to": "all"` on `attacked` or `died` can fill a chat. Give such a rule a long `cooldownSeconds` and `"cooldownPer": "landmark"`.

### Events and rules
`reactions` has up to three lists of rules, at most 16 in each.

| Event | When |
| --- | --- |
| `attacked` | A player takes health from a resident. Every damaging hit |
| `died` | A resident dies, from any cause |
| `destroyed` | The anchor is removed. Once for each landmark |

`attacked` and `died` keep firing after the landmark is destroyed.

| Rule field | Default | Meaning |
| --- | --- | --- |
| `then` | required | 1 to 8 actions, run in order |
| `of` | any | Slot name or list: whose resident it happened to. Not for `destroyed` |
| `if` | always | `{"standing": {"atLeast": n, "atMost": n}, "destroyed": true or false}`, all must hold. `destroyed` is not for `destroyed` rules |
| `once` | repeats | `"player"`: once for each player. `"landmark"`: once altogether |
| `cooldownSeconds` | `10` for `attacked`, `60` with `spawn`, else `0` | Least time between two firings |
| `cooldownPer` | `"player"` | `"player"` or `"landmark"`. A rule that spawns is always per landmark |
| `repeatable` | `false` | Says that a command is meant to run again and again |

All rules of an event see the standing as it was **before** that event, then run in the order written.

### Standing
Each landmark keeps a number for each player, `0` at first, from `-100` to `100` unless you set another range. Only `favor` changes it. It is saved, outlives the landmark's destruction and is not shown to players.

There is no reputation shared between landmarks.

A trader who has had enough, on the third hit:
```json
"attacked": [
  { "of": "trader", "cooldownSeconds": 0, "then": [ { "do": "favor", "amount": -10 } ] },
  { "of": "trader", "if": { "standing": { "atMost": -20 } }, "once": "player", "then": [
    { "do": "say", "speaker": "trader", "text": "We are done here." },
    { "do": "leave", "who": "self" }
  ]}
]
```
Without `"cooldownSeconds": 0`, hits within 10 seconds of the last would not count.

### Actions
`who` is a slot name, a list, `"*"` for every resident, or `"self"` for the one the event happened to.

| Action | Fields | What it does |
| --- | --- | --- |
| `say` | `text` (to 256), `speaker`, `to` | A chat line; `{player}` is the responsible player's name and `{landmark}` the landmark's `name`. `to` is `"player"` (the default) or `"all"`, the whole server. With `speaker`, a slot name, it is said by that resident, and only while one is alive and loaded |
| `favor` | `amount` (-200 to 200) | Changes the player's standing |
| `attack` | `who`, `seconds` (60) or `permanent`, `ignoreHome` | Residents go after the player |
| `flee` | `who`, `seconds` (60) or `permanent` | Residents keep away from the player |
| `leave` | `who` | Residents go for good |
| `spawn` | `entity`, `nbt`, `count` (1, to 8), `maxAlive` (= `count`, to 16), `at`, `attack` | Brings reinforcements |
| `command` | `command` | Runs a server command |

**The player.** Events name a player only when one is certainly responsible: the hit or killing blow was theirs, or they removed the anchor by hand or with their explosion. A kill by their wolf or golem, or an anchor removed by a command, names nobody. Then actions that need a player are skipped, rules with a `standing` condition or `"once": "player"` do not fire, and the rest still happens.

**`attack` and `flee`** steer the mob's own AI and add nothing to it.
- A mob that cannot attack, such as a villager or cow, does not start to. One that cannot walk, such as a slime or ghast, cannot flee.
- Wardens and modded mobs with their own AI may not follow. `NoAI` mobs do neither.
- A warden attacks other mobs, so as a resident it kills the landmark's other residents.
- The newest of the two wins for a resident and player. It is kept by the slot, so it survives restarts, reloading and conversion, and a replacement resident remembers. It starts working whenever the resident and player are both loaded and near.
- An attacker must have the player within its follow range (at least 16 blocks). Creative and spectator players, and Peaceful, are respected.
- It overrides `combat` (`passive`, `defensive`) for that player only. A resident fleeing someone does not target them.
- Fleeing happens while the player is within 16 blocks. A resident with `homeRadius` picks places within it.
- `homeRadius` still limits a chase. `"ignoreHome": true`, only with `"permanent": true`, lifts it while that player is being chased.
- **A permanent grudge cannot be undone.**

**`leave`** removes the resident in a puff of smoke and closes its slot **for good**, even with `respawnSeconds`. It is no death: no drops, experience or event, and **whatever it carried or wore is lost**. A lead drops and a villager frees its bed and job.

An unloaded resident goes when next loaded. On a dead resident waiting to respawn, it cancels the respawn.

**`spawn`**
- They appear near the position of the slot `at`, else of the event's resident, else the landmark's anchor or middle, on solid ground with free room. Without room, or with that place unloaded, nothing comes. Nothing is loaded for them, so this does not suit flying or water mobs in open air or water.
- At most `maxAlive` of one action and `reinforcements.limit` of one landmark are alive. Death or removal frees a place; unloading does not. This is saved.
- They are not residents: hurting them raises no events. They despawn as that mob normally would. `"attack": true` sends them after the player for as long as they live.
- They drop their normal loot, so a generous rule can be farmed. Keep `maxAlive` low and the cooldown long.

### Commands
**Reaction commands are trusted server configuration.** Anyone who can edit the landmark files, or who made the world you load, decides what they run.
- They run at permission level **2**, like a command block, in the landmark's dimension at its anchor. The player's own permissions are never used.
- The sender is the server, with no entity, so **`@s` matches nobody** and `@p` means whoever is nearest the landmark. Use `{player}`.
- Placeholders: `{player}`, `{uuid}`, `{x}`, `{y}`, `{z}`, `{dimension}`, `{landmark}`. A rule with a command naming the player does not fire at all unless that player is known, and for `{player}`, online with an ordinary Minecraft name.
- A command that fails is logged and not tried again, and its `once` stays used.
- On `attacked` and `died`, a rule with a command **must** say `once` or `"repeatable": true`, so that a reward cannot be farmed by accident. Positive `favor` without `once` is warned about for the same reason.

### What is guaranteed
- A landmark keeps the reactions it generated with. Editing the file changes only new landmarks.
- Before anything with `once`, `command`, `spawn` or `leave` happens, the landmark's state is written to disk. If that fails, nothing happens and nothing is used up.
- A saved `once` is not given again. It can be **lost**: after a crash, or when a command fails or a spawn is refused. This is not a transaction with inventories or the world.
- A mistake in `reactions`, including a misspelt field, skips the whole landmark and the log says why.
- Commands or damage caused by a reaction can set off reactions once more, but those set off nothing further. Delayed causes, such as `/schedule`, are not followed.
