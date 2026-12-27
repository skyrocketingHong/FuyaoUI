"""Publishing must include exactly the two signed types; Beta pushes must never build Release."""
import os
import unittest
from pathlib import Path
from unittest.mock import patch

from android_ci import (
    APPLICATIONS,
    check_number,
    collect,
    read_baseline,
    release_receipt,
    train_letters,
    variants,
)


class ArtifactPolicyTest(unittest.TestCase):
    def test_patch_corrects_train_without_resetting_serial_or_rewriting_beta(self):
        baseline = {'LAST_VERSION': '27.3.1', 'LAST_BUILD': '1B112', 'LAST_CODE': '27400112'}
        check_number('1B9126', 27509126, True, baseline, 126, '27.3.3')
        check_number('1D126', 27600126, False, baseline, 126, '27.3.3')
        for bad, code in [('1B126', 27600126), ('1D15', 27600015)]:
            with self.assertRaises(ValueError):
                check_number(bad, code, False, baseline, 126, '27.3.3')
        with self.assertRaises(ValueError):
            check_number('1D9126', 27509126, True, baseline, 126, '27.3.3')

    def test_minor_is_absolute_and_never_goes_backwards(self):
        self.assertEqual([train_letters(m) for m in (0, 1, 2, 3, 25, 26, 51, 52)],
                         ['A', 'B', 'C', 'D', 'Z', 'AA', 'AZ', 'BA'])
        baseline = {'LAST_VERSION': '27.1.0', 'LAST_BUILD': '1A112', 'LAST_CODE': '27400112'}
        check_number('1D15', 27600015, False, baseline, 126, '27.3')
        with self.assertRaises(ValueError):
            check_number('1B126', 27600126, False, dict(baseline, LAST_BUILD='1D112'), 126, '27.1.1')
        with self.assertRaises(ValueError):
            check_number('1B126', 27600126, False, dict(baseline, LAST_CODE='27400113'), 126, '27.1.1')

    def test_published_checkpoint_uses_one_complete_pair(self):
        old = {'LAST_VERSION': '27.1.0', 'LAST_BUILD': '1B12', 'LAST_CODE': '400012', 'LAST_COUNTER': '42'}
        names = [f'FuyaoUICatalog-ing.fuyaoskyrocket.ui.catalog{suffix}-27.2-{build}-{abi}-{variant}.apk'
                 for suffix, build, variant in [('', '1C50', 'release'), ('.beta', '1B961', 'Beta')]
                 for abi in ('arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64', 'universal')]
        self.assertEqual(release_receipt('FuyaoUI', 'v27.2.0', old, names),
                         {'LAST_VERSION': '27.2.0', 'LAST_BUILD': '1C50', 'LAST_COUNTER': '92', 'LAST_CODE': '600050'})
        for bad in [names[1:], [n.replace('1C50', '1C49') for n in names]]:
            with self.assertRaises(ValueError):
                release_receipt('FuyaoUI', 'v27.2.0', old, bad)
        with self.assertRaises(ValueError):
            read_baseline('LAST_VERSION=27.1.0\nLAST_BUILD=1B12\nLAST_BUILD=1B13\nLAST_CODE=400012')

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
