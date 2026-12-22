"""The Training Hall: a small stone hall on open ground with one resident slot, `trainer`.

Everything about it is placeholder art made of vanilla blocks; a model made in an editor can replace `blocks()` later. The generator
(`make_steadings.py`) turns it into the structure template and the world generation that places it.
"""
NAMESPACE = 'steadings'
HALL = NAMESPACE + ':training_hall'
ELEMENT_TYPE = NAMESPACE + ':resident_element'   # the pool element that spawns residents (registered by the mod)
WIDTH, HEIGHT, DEPTH = 13, 6, 11     # x, y, z of the template; the door is in the wall at z = 0, in the middle of x
DATA_VERSION = 3955                  # Minecraft 1.21.1
SPACING, SEPARATION, SALT = 24, 8, 718_364_201    # chunks between halls, and the least apart: a compass must find one within 100 chunks
BIOMES = ('plains', 'sunflower_plains', 'snowy_plains', 'meadow', 'cherry_grove', 'forest', 'flower_forest', 'birch_forest',
          'old_growth_birch_forest', 'dark_forest', 'taiga', 'snowy_taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga', 'savanna',
          'savanna_plateau', 'desert')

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


def world_generation():
    """{path under the data folder: JSON} for the structure, its pool and the set that spreads it over the world."""
    return {
        'worldgen/structure/training_hall.json': {
            'type': 'minecraft:jigsaw', 'biomes': ['minecraft:' + b for b in BIOMES], 'step': 'surface_structures',
            'spawn_overrides': {}, 'terrain_adaptation': 'beard_thin', 'start_pool': NAMESPACE + ':training_hall/start', 'size': 1,
            'start_height': {'absolute': 0}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG', 'max_distance_from_center': 80,
            'use_expansion_hack': False},
        'worldgen/template_pool/training_hall/start.json': {
            'fallback': 'minecraft:empty',
            'elements': [{'weight': 1, 'element': {'element_type': ELEMENT_TYPE, 'projection': 'rigid',
                                                   'location': NAMESPACE + ':training_hall/hall', 'processors': 'minecraft:empty'}}]},
        'worldgen/structure_set/training_hall.json': {
            'structures': [{'structure': HALL, 'weight': 1}],
            'placement': {'type': 'minecraft:random_spread', 'spacing': SPACING, 'separation': SEPARATION, 'salt': SALT}},
    }
