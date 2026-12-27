"""Regression checks for consumer-side miuix linkage errors."""
import unittest

from consumers import VERSION, validate_classpaths

BASE = '\n'.join(f'+--- ing.fuyaoskyrocket.ui:{module}:{VERSION}' for module in ('core', 'ui', 'liquidglass'))
MIUIX = 'top.yukonga.miuix.kmp:miuix-ui-android:'


class ConsumerDependenciesTest(unittest.TestCase):
    def test_older_compile_api_is_rejected(self):
        with self.assertRaisesRegex(ValueError, 'miuix-ui-android'):
            validate_classpaths('+--- ' + MIUIX + '0.9.3', BASE + '\n+--- ' + MIUIX + '0.9.5-rc06')

    def test_selected_version_and_runtime_only_deps(self):
        chosen = MIUIX + '0.9.5-rc06'
        compile_graph = '+--- ' + MIUIX + '0.9.3 -> 0.9.5-rc06\n+--- ' + chosen + ' (c)'
        validate_classpaths(BASE + "\n" + compile_graph, BASE + '\n|    +--- ' + chosen + ' (*)')
        validate_classpaths(BASE, BASE + '\n|    +--- ' + chosen)

    def test_incomplete_resolution_is_rejected(self):
        with self.assertRaises(ValueError):
            validate_classpaths('+--- ' + MIUIX + '0.9.5-rc06 FAILED', BASE)
        with self.assertRaises(ValueError):
            validate_classpaths('', 'ing.fuyaoskyrocket.ui:core:27.0.0')

    def test_stale_or_substituted_artifact_is_rejected(self):
        stale = BASE.replace(':' + VERSION, ':27.0.0')
        with self.assertRaisesRegex(ValueError, 'expected'):
            validate_classpaths(stale, stale)
        selected = stale.replace(':27.0.0', ':27.0.0 -> ' + VERSION)
        validate_classpaths(selected, BASE)
        with self.assertRaisesRegex(ValueError, 'Missing compile'):
            validate_classpaths('', BASE)
