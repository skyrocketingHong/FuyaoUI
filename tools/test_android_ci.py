"""Publishing must include exactly the two signed types; Beta pushes must never build Release."""
from pathlib import Path
import os
import unittest
from unittest.mock import patch

from android_ci import APPLICATIONS, check_number, collect, variants


class ArtifactPolicyTest(unittest.TestCase):
    def test_both_signing_types_have_their_own_identity(self):
        for repo in APPLICATIONS:
            signed = list(variants(repo, 'both'))
            self.assertEqual(len(signed), 8 if repo == 'FuyaoKeyboard' else 2)
            self.assertEqual({row[0] for row in signed}, {'release', 'debug'})
            for kind, flavor, name, app_id in signed:
                self.assertEqual(app_id.endswith('.beta'), kind == 'debug')
                self.assertNotIn('unsigned', app_id)
                self.assertEqual(app_id.startswith('com.baidu.input_mi'), flavor.startswith('miui'))
            self.assertEqual(list(variants(repo, 'beta')), [row for row in signed if row[0] == 'debug'])
            self.assertEqual(list(variants(repo, 'release')), [row for row in signed if row[0] == 'release'])
            for removed in ['debugUnsigned', 'releaseUnsigned', 'all']:
                with self.assertRaises(ValueError):
                    list(variants(repo, removed))

    def test_release_pair_and_channel_marker(self):
        baseline = {'LAST_VERSION': '27.0.0', 'LAST_BUILD': '1A123', 'LAST_CODE': '27000123'}
        check_number('1A9125', 27109125, True, baseline, 125, '27')
        check_number('1A125', 27200125, False, baseline, 125, '27.0.1')
        check_number('1B3', 27200003, False, baseline, 125, '27.1')
        check_number('2A3', 27200003, False, baseline, 125, '28')
        check_number('1A900', 27200900, False, baseline, 900, '27.0.1')
        with self.assertRaises(ValueError):
            check_number('1A9125', 27100125, True, baseline, 125, '27')
        with self.assertRaises(ValueError):
            check_number('1B3', 27200003, False, baseline, 126, '27.1')

    @patch.dict(os.environ, {'ANDROID_HOME': '/sdk'}, clear=True)
    def test_tag_rejects_partial_and_unsigned_builds_before_opening_files(self):
        for mode in ['beta', 'release', 'debugUnsigned', 'releaseUnsigned', 'all']:
            with self.assertRaisesRegex(ValueError, 'Invalid Release request'):
                collect(Path('unused'), 'FuyaoUI', mode, Path('unused'), 'v27.0.0')

    @patch.dict(os.environ, {'ANDROID_HOME': '/sdk'}, clear=True)
    def test_missing_or_reused_release_key_is_not_accepted(self):
        with self.assertRaisesRegex(ValueError, 'fingerprint'):
            collect(Path('unused'), 'FuyaoUI', 'both', Path('unused'))
        os.environ.update(RELEASE_CERT_SHA256='aa' * 32, DEBUG_CERT_SHA256='AA' * 32)
        with self.assertRaisesRegex(ValueError, 'must differ'):
            collect(Path('unused'), 'FuyaoUI', 'both', Path('unused'))
