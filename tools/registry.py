"""Validate the component matrix and generate the Catalog index and review documents."""
from pathlib import Path
import argparse
import csv
import io
import json
import re
import tomllib

ROOT = Path(__file__).resolve().parents[1]
MODULES = ['core/src/main', 'ui/src/main/kotlin', 'themes', 'rendering', 'navigation/src', 'navigation/liquidglass/src/main', 'alwave/src/main']
HOSTS = ('Color', 'Locale', 'Photos', 'Keyboard')
THEMES = ('eclair', 'froyo', 'gingerbread', 'honeycomb', 'icecreamsandwich', 'kitkat', 'lollipop',
          'material2', 'material3', 'expressive', 'miuix', 'mochi')


def unique(values):
    result = dict(values)
    if len(values) != len(result):
        raise ValueError('duplicate registry key')
    return result


def components():
    return json.loads((ROOT / 'registry/components.json').read_bytes(), object_pairs_hook=unique)


def versions():
    return tomllib.loads((ROOT / 'gradle/libs.versions.toml').read_text())


def aliases(key):
    if key in ('FuyaoApp', 'FuyaoSettings', 'FuyaoAppLanguagePreference'):
        return ['activity', 'navigation', 'foundation', 'material3', 'materialKolor', 'mochi', 'miuix', 'preferences', 'icons', 'extended', 'miuixIcons']
    if key.startswith('FuyaoALWave'):
        return ['foundation', 'material3']
    if key == 'FuyaoTheme':
        return ['foundation', 'material', 'material3', 'materialKolor', 'mochi', 'miuix']
    if key == 'FuyaoSplashScreen':
        return ['splash']
    if key == 'FuyaoLaunchChoice':
        return ['splash', 'material3', 'mochi', 'miuix', 'preferences', 'extended', 'miuixIcons']
    if key in ('FuyaoBackHandler', 'FuyaoNavHost'):
        return ['activity', 'navigation']
    if key in ('FuyaoGlassNavigation', 'FuyaoLiquidGlassBar', 'FuyaoDockGesture', 'FuyaoNavigationIndicator'):
        return ['foundation', 'material3', 'backdrop', 'shapes', 'miuixMaterial']
    if key == 'FuyaoAboutPage':
        return ['foundation', 'material', 'material3', 'extended', 'mochi', 'miuix', 'miuixMaterial', 'preferences', 'miuixIcons']
    if key in ('FuyaoAppearanceHost', 'FuyaoSystemBars', 'FuyaoStyleHost'):
        return ['activity', 'foundation']
    if key in ('FuyaoScrollEdge', 'FuyaoNavigationBackdrop', 'FuyaoDockGeometry'):
        return ['foundation']
    result = ['foundation', 'material', 'material3', 'miuix']
    if key != 'FuyaoScrollBar':
        result.append('mochi')
    if 'Preference' in key or key in ('FuyaoAppearancePage', 'FuyaoScreen'):
        result.append('preferences')
    if key in ('FuyaoAppearancePage', 'FuyaoScreen'):
        result.append('materialKolor')
    if (key in ('FuyaoSwitch', 'FuyaoSwitchPreference', 'FuyaoAppearancePage', 'FuyaoChoicePreference',
                'FuyaoSettingsPage', 'FuyaoStylePreference', 'FuyaoScreen', 'FuyaoSliderPreference',
                'FuyaoTextPreference', 'FuyaoChoiceRow', 'FuyaoPreference') or
            any(k in key for k in ('Icon', 'Action', 'Navigation', 'Bar', 'Search', 'ListRow', 'Affordance'))):
        result += ['icons', 'extended', 'miuixIcons']
    return result


def symbols():
    symbols = {}
    for directory in MODULES:
        for path in sorted((ROOT / directory).rglob('*.kt')):
            text = path.read_text()
            if re.search(r'^import .*\b(applocale|photoinfo|colorpicker|keyboard|ViewModel|room|shizuku)\b', text, re.M):
                raise ValueError(f'Host dependency in {path.name}')
            for name in re.findall(r'^(?:(?:internal|private|suspend|inline) )*fun (?:<[^>]+> )?(?:\w+\.)?(\w+)\(', text, re.M):
                symbols.setdefault(name, path.relative_to(ROOT).as_posix())
    return symbols


def generate(check):
    registry = components()
    found = symbols()
    missing = {s for s in found if s.startswith('Fuyao')} - registry.keys()
    if missing:
        raise ValueError(f'Unregistered components: {missing}')
    styles = re.findall(r'^    ([A-Z0-9_]+)\("', (ROOT / 'core/src/main/kotlin/ing/fuyaoskyrocket/ui/Appearance.kt').read_text(), re.M)
    if len(set(styles)) != len(THEMES) or {p.name for p in (ROOT/'themes').iterdir() if p.is_dir()} != set(THEMES):
        raise ValueError('Theme tree and stable IDs must match')
    libs = versions()
    out = io.StringIO()
    writer = csv.writer(out, lineterminator='\n')
    writer.writerow(['分类', '语义标识', '用途', *(h + ' 现有线索' for h in HOSTS), *styles, '验收要点'])
    index = []
    guide = ['| Component | Source | Dependencies |', '|---|---|---|']
    for key, row in registry.items():
        if list(row['themes']) != styles or not all(row['themes'].values()) or not row['check']:
            raise ValueError(f'Incomplete mapping: {key}')
        source = found[row['source']]
        if not any(v and '关闭' not in v for v in row['themes'].values()):
            raise ValueError(f'Missing behavior: {key}')
        writer.writerow([row['group'], key, row['title'], *(row['hosts'][h] for h in HOSTS),
                         *row['themes'].values(), row['check']])
        coords = []
        if key.startswith('FuyaoALWave'):
            version = re.search(r'^fuyaoVersion=(.+)$', (ROOT / 'gradle.properties').read_text(), re.M)[1]
            coords.append('ing.fuyaoskyrocket.ui:alwave:' + version)
        for alias in aliases(key):
            item = libs['libraries'][alias]
            ref = item.get('version', {}).get('ref', 'compose')
            coords.append(item['module'] + (' @ BOM ' if ref == 'compose' else ':') + libs['versions'][ref])
        index.append(dict(id=key, path=source, coords=coords, **row))
        guide.append(f"| [{key}](../{source}) | `{row['source']}` | {', '.join(aliases(key))} |")
    outputs = {
        'catalog/src/main/assets/components.json': json.dumps(index, ensure_ascii=False, indent=2) + '\n',
        'docs/组件映射.csv': '\ufeff' + out.getvalue(),
        'docs/Components.md': '# Component index\n\n' + '\n'.join(guide) + '\n',
        'docs/Components_ZH.md': '# 组件索引\n\n' + '\n'.join(guide).replace('Component | Source | Dependencies', '组件 | 实现入口 | 依赖别名') + '\n',
    }
    for path, content in outputs.items():
        file = ROOT / path
        if check:
            if not file.exists() or file.read_text() != content:
                raise ValueError(f'Regenerate {path} with python3 tools/registry.py')
        else:
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_text(content)
    print(f'{len(index)} entries, {len(styles)} styles, {len(index)*len(styles)} mappings')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--check', action='store_true')
    generate(parser.parse_args().check)
