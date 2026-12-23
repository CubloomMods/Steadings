import gzip
import json
import unittest

import support  # noqa: F401  (puts tools/ on the path)
import hall
import nbt
from make_steadings import OUT, files

TEMPLATE = nbt.loads(files()['training_hall.nbt'])


class NbtTest(unittest.TestCase):
    def test_a_written_compound_reads_back(self):
        root = {'a': nbt.Int(-5), 'b': 'text', 'c': nbt.List(nbt.INT, [nbt.Int(1), nbt.Int(2)]), 'd': {'e': nbt.Byte(1)},
                'f': nbt.List(nbt.COMPOUND, [{'x': nbt.Int(1)}]), 'g': nbt.List(nbt.END)}
        self.assertEqual(nbt.loads(nbt.dumps(root)), {'a': -5, 'b': 'text', 'c': [1, 2], 'd': {'e': 1}, 'f': [{'x': 1}], 'g': []})

    def test_the_bytes_do_not_change_between_runs(self):
        self.assertEqual(nbt.dumps({'a': nbt.Int(1)}), nbt.dumps({'a': nbt.Int(1)}))

    def test_a_python_bool_is_refused(self):
        with self.assertRaises(TypeError):
            nbt.dumps({'a': True})


class TemplateTest(unittest.TestCase):
    def setUp(self):
        self.names = [p['Name'] for p in TEMPLATE['palette']]
        self.at = {tuple(b['pos']): self.names[b['state']] for b in TEMPLATE['blocks']}
        self.entity = {tuple(b['pos']): b['nbt'] for b in TEMPLATE['blocks'] if 'nbt' in b}

    def test_the_template_has_the_declared_size_and_one_block_per_cell(self):
        self.assertEqual(TEMPLATE['size'], [hall.WIDTH, hall.HEIGHT, hall.DEPTH])
        self.assertEqual(len(TEMPLATE['blocks']), hall.WIDTH * hall.HEIGHT * hall.DEPTH)
        self.assertEqual(len(self.at), len(TEMPLATE['blocks']))
        self.assertEqual(TEMPLATE['DataVersion'], hall.DATA_VERSION)
        self.assertEqual(TEMPLATE['entities'], [])

    def test_the_door_lets_a_player_walk_in(self):
        for y in (1, 2):
            self.assertEqual(self.at[hall.DOOR_X, y, 0], 'minecraft:air')
        self.assertEqual(self.at[hall.DOOR_X, 0, 1], hall.FLOOR)
        self.assertEqual(self.at[hall.DOOR_X, 1, 1], 'minecraft:air')

    def test_the_room_has_a_floor_a_roof_and_walls(self):
        self.assertEqual({self.at[x, 0, z] for x in range(hall.WIDTH) for z in range(hall.DEPTH)}, {hall.FLOOR})
        self.assertEqual({self.at[x, hall.HEIGHT - 1, z] for x in range(hall.WIDTH) for z in range(hall.DEPTH)}, {hall.ROOF})
        self.assertEqual(self.at[0, 1, 5], hall.WALL)

    def test_it_uses_only_vanilla_blocks(self):
        self.assertTrue(all(n.startswith('minecraft:') for n in self.names))

    def test_palette_entries_are_unique_and_every_state_exists(self):
        keys = {(p['Name'], json.dumps(p.get('Properties', {}), sort_keys=True)) for p in TEMPLATE['palette']}
        self.assertEqual(len(self.names), len(keys))
        self.assertTrue(all(0 <= b['state'] < len(self.names) for b in TEMPLATE['blocks']))

    def test_there_is_exactly_one_resident_marker_and_it_stands_inside_the_room(self):
        self.assertEqual(list(self.entity), [hall.TRAINER_SLOT])
        marker = self.entity[hall.TRAINER_SLOT]
        self.assertEqual((marker['id'], marker['mode'], marker['metadata']), ('minecraft:structure_block', 'DATA', 'steadings:trainer'))
        x, y, z = hall.TRAINER_SLOT
        self.assertEqual(self.at[x, y, z], 'minecraft:structure_block')
        self.assertEqual(self.at[x, y - 1, z], hall.FLOOR, 'the trainer stands on the floor')
        self.assertEqual(self.at[x, y + 1, z], 'minecraft:air', 'and has room above')
        self.assertTrue(0 < x < hall.WIDTH - 1 and 0 < z < hall.DEPTH - 1)

    def test_the_marker_block_is_in_data_mode(self):
        palette = {p['Name']: p.get('Properties') for p in TEMPLATE['palette']}
        self.assertEqual(palette['minecraft:structure_block'], {'mode': 'data'})

    def test_nothing_blocks_the_way_from_the_door_to_the_trainer(self):
        x, y, z = hall.TRAINER_SLOT
        for zz in range(1, z):
            self.assertEqual(self.at[hall.DOOR_X, 1, zz], 'minecraft:air', zz)


class CommittedTest(unittest.TestCase):
    def test_the_committed_template_is_what_the_generator_writes(self):
        for path, data in files().items():
            self.assertEqual(gzip.decompress((OUT / path).read_bytes()), gzip.decompress(data), path)


if __name__ == '__main__':
    unittest.main()
