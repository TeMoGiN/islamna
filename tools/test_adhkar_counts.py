#!/usr/bin/env python3
import ast
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]


class CountsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        tree = ast.parse((ROOT / 'tools/generate_adhkar.py').read_text())
        names = {'DIAC', 'WORDS', 'REPETITIONS', 'REPETITION_NOTE', 'bare', 'count_of', 'count_note'}
        nodes = [node for node in tree.body if (
            isinstance(node, ast.Assign) and isinstance(node.targets[0], ast.Name) and node.targets[0].id in names
            or isinstance(node, ast.FunctionDef) and node.name in names
        )]
        env = {'re': re}
        exec(compile(ast.Module(body=nodes, type_ignores=[]), 'generate_adhkar.py', 'exec'), env)
        cls.count = staticmethod(env['count_of'])
        cls.cards = json.loads((ROOT / 'app/src/main/assets/adhkar.json').read_text())

    def test_number_inside_bedtime_supplication_is_not_a_count(self):
        card = self.cards['sleep'][11]
        self.assertIn('السَّبْعِ', card['text'])
        self.assertEqual(1, self.count(card['text'], 1))
        self.assertEqual(1, card['repeat'])

    def test_explicit_parenthesized_repetition_and_dataset_count(self):
        text = '(سبعُ مرّاتٍ).'
        self.assertEqual(7, self.count(text, 1))
        self.assertEqual(10, self.count(text, 10))
        self.assertEqual(1, self.count('(سبع)', 1))
        self.assertEqual(1, self.count('(السماوات السبع)', 1))
        self.assertEqual(100, self.count('(مائة مرة إذا أصبح)', 1))
        self.assertEqual(3, self.count('(يفعل ذلك ثلاث مرات)', 1))

    def test_compound_practice_does_not_receive_a_bare_number(self):
        self.assertEqual(1, self.count('(ثلاثا وثلاثين) (أربعا وثلاثين)', 1))
        self.assertEqual(1, self.count('(ثلاث مرات). (أربع مرات).', 1))


if __name__ == '__main__':
    unittest.main()
