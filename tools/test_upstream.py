"""Regression checks for the updater's no-write and recovery paths."""
import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import upstream as u


class UpdateTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        for name in u.MANAGED:
            file = self.root/name
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_bytes((u.ROOT/name).read_bytes())
        self.enterContext(patch.object(u, 'ROOT', self.root))
        self.enterContext(patch.object(u, 'REPORT', self.root/'build/upstream'))
        self.enterContext(patch.object(u, 'baseline', return_value='current'))
        self.enterContext(patch.object(u, 'host_inventory', return_value={}))
        self.before = u.snapshot()

    def report(self, group, version, baseline='current'):
        info = {'available': [version], 'error': None}
        modules = {key: info for key, (g, _) in u.inventory().items() if g == group}
        u.dump(u.REPORT/'report.json', json.dumps({'modules': modules, 'baseline': baseline}).encode())

    def test_preview_bom_does_not_touch_sources(self):
        self.report('compose', '2099.01.00')
        self.assertIn('compose = "2099.01.00"', u.proposal({'compose': '2099.01.00'}))
        self.assertEqual(self.before, u.snapshot())

    def test_reject_stale_major_downgrade_dynamic_and_missing_coordinate(self):
        self.report('kotlin', '3.0.0')
        for target in ['3.0.0', '2.0.0', '2.+', '2.99.0']:
            with self.assertRaises(ValueError):
                u.proposal({'kotlin': target})
        self.report('kotlin', '3.0.0', 'stale')
        with self.assertRaises(ValueError):
            u.proposal({'kotlin': '3.0.0'}, True)

    def test_offline_report_cannot_authorize_change(self):
        with patch.object(u, 'fetch', side_effect=AssertionError('network request')):
            u.check(['splash'], True)
        with self.assertRaises(ValueError):
            u.proposal({'splash': '1.2.0'})
        self.assertEqual(self.before, u.snapshot())

    def test_failure_mid_write_restores_original(self):
        original = u.dump
        def fail_once(path, data):
            if path.name == 'gradle.lockfile':
                raise OSError('write failed')
            original(path, data)
        with patch.object(u, 'dump', side_effect=fail_once), self.assertRaises(OSError):
            u.install(self.before, {u.CATALOG: b'pending', u.LOCKS[1]: b'pending'})
        self.assertEqual(self.before, u.snapshot())

    def test_rollback_preserves_unrelated_and_concurrent_changes(self):
        after = {**self.before, u.CATALOG: b'verified'}
        for name, data in self.before.items():
            u.dump(u.REPORT/'rollback'/name, data)
        u.dump(u.REPORT/'rollback.json', json.dumps(
            {k: hashlib.sha256(v).hexdigest() for k, v in after.items()}).encode())
        u.install(self.before, after)
        (u.ROOT/u.LOCKS[1]).write_text('unrelated')
        (u.ROOT/u.CATALOG).write_text('concurrent')
        with self.assertRaises(ValueError):
            u.rollback()
        (u.ROOT/u.CATALOG).write_bytes(after[u.CATALOG])
        u.rollback()
        self.assertEqual(self.before[u.CATALOG], (u.ROOT/u.CATALOG).read_bytes())
        self.assertEqual('unrelated', (u.ROOT/u.LOCKS[1]).read_text())


if __name__ == '__main__':
    unittest.main()
