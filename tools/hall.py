"""The Training Hall: a small stone hall on open ground with one resident slot, `trainer`.

It is the optional example landmark, placeholder art made of vanilla blocks. The generator (`make_steadings.py`) turns it into the
structure template; `training_hall.json` beside it is written by hand.
"""
NAMESPACE = 'steadings'
WIDTH, HEIGHT, DEPTH = 13, 6, 11     # x, y, z of the template; the door is in the wall at z = 0, in the middle of x
DATA_VERSION = 3955                  # Minecraft 1.21.1

FLOOR, WALL, POST, ROOF = 'minecraft:stone_bricks', 'minecraft:stone_bricks', 'minecraft:oak_log', 'minecraft:oak_planks'
DOOR_X = WIDTH // 2
TRAINER_SLOT = (DOOR_X, 1, DEPTH - 3)   # where the trainer stands: inside, near the back wall, facing the door


def marker_nbt(slot):
    """The block entity of a structure block in DATA mode whose metadata names a resident slot."""
    return {'id': 'minecraft:structure_block', 'metadata': NAMESPACE + ':' + slot, 'mode': 'DATA', 'name': '', 'author': '',
            'rotation': 'NONE', 'mirror': 'NONE'}


def blocks():
    """{(x, y, z): (block name, properties, block entity or None)} for every cell, air included so that the hall clears its own room."""
    cells = {}
    for x in range(WIDTH):
        for z in range(DEPTH):
            edge_x, edge_z = x in (0, WIDTH - 1), z in (0, DEPTH - 1)
            cells[x, 0, z] = (FLOOR, {}, None)
            for y in range(1, HEIGHT - 1):
                if edge_x and edge_z:
                    cells[x, y, z] = (POST, {'axis': 'y'}, None)
                elif edge_x or edge_z:
                    cells[x, y, z] = (WALL, {}, None)
                else:
                    cells[x, y, z] = ('minecraft:air', {}, None)
            cells[x, HEIGHT - 1, z] = (ROOF, {}, None)
    for y in (1, 2):                                   # the door
        cells[DOOR_X, y, 0] = ('minecraft:air', {}, None)
    for x in (3, 9):                                   # windows in both long walls
        for z in (0, DEPTH - 1):
            cells[x, 3, z] = ('minecraft:glass_pane', {}, None)
    for z in (3, 7):                                   # windows in both short walls
        for x in (0, WIDTH - 1):
            cells[x, 3, z] = ('minecraft:glass_pane', {}, None)
    for x, z in ((3, 4), (9, 4), (3, 7), (9, 7)):      # hay to strike at, kept off the way from the door to the trainer
        cells[x, 1, z] = ('minecraft:hay_block', {'axis': 'y'}, None)
    for x, z in ((2, 2), (10, 2), (2, 8), (10, 8)):    # light
        cells[x, HEIGHT - 2, z] = ('minecraft:lantern', {'hanging': 'true'}, None)
    cells[TRAINER_SLOT] = ('minecraft:structure_block', {'mode': 'data'}, marker_nbt('trainer'))
    return cells


def template():
    import nbt
    cells = blocks()
    palette, index = [], {}
    for name, props, _ in cells.values():
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            entry = {'Name': name}
            if props:
                entry['Properties'] = dict(sorted(props.items()))
            palette.append(entry)
    listed = []
    for pos, (name, props, block_entity) in sorted(cells.items()):
        entry = {'pos': nbt.List(nbt.INT, [nbt.Int(c) for c in pos]), 'state': nbt.Int(index[(name, tuple(sorted(props.items())))])}
        if block_entity:
            entry['nbt'] = dict(block_entity)
        listed.append(entry)
    return {'DataVersion': nbt.Int(DATA_VERSION),
            'size': nbt.List(nbt.INT, [nbt.Int(WIDTH), nbt.Int(HEIGHT), nbt.Int(DEPTH)]),
            'palette': nbt.List(nbt.COMPOUND, palette),
            'blocks': nbt.List(nbt.COMPOUND, listed),
            'entities': nbt.List(nbt.END)}
