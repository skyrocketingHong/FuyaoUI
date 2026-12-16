"""Compile integration patches against immutable snapshots, without changing host worktrees."""
import argparse
import json
import os
import re
from pathlib import Path
import subprocess
import tarfile
import xml.etree.ElementTree as ET
import tempfile

ROOT = Path(__file__).resolve().parents[1]
PINS = {
    'FuyaoLocale': 'd0131de63b573cdfca9f6a005fb36079742be432',
    'FuyaoPhotos': '992387907eb9489810e5d38f01ad81c77e7c91b1',
    'FuyaoColorPicker': '72691176fd382d16d47d0a6b313ccb0a3639c384',
    'Keyboard': '6047cf9ab7ee3611302651ea152745a074ccec30',
    'AppleLikeWavesKotlin': 'b86fbe352684f90484d842d272a73d78c0f9739c',
}
CLIENTS = list(PINS)[:4]


def extract(name, directory, sources):
    output = directory / name
    output.mkdir(parents=True)
    if name == 'Keyboard':
        # The host build-metadata plugin requires a real, detached Git HEAD.
        subprocess.run(['git', 'init', '--quiet', output], check=True)
        subprocess.run(['git', '-C', output, 'fetch', '--no-tags', '--quiet', '--depth=1',
                        (sources / name).resolve(), PINS[name]], check=True)
        subprocess.run(['git', '-C', output, 'checkout', '--quiet', '--detach', PINS[name]], check=True)
        return output
    with tempfile.TemporaryDirectory() as tmp:
        archive = Path(tmp) / 'client.tar'
        subprocess.run(['git', '-C', sources/name, 'archive', '-o', archive, PINS[name]], check=True)
        with tarfile.open(archive) as tar:
            tar.extractall(output, filter='data')
    return output


def validate_classpaths(compile_graph, runtime_graph):
    """A Kotlin UI call compiled against a different renderer can fail only on device."""
    def resolved(graph):
        if ' FAILED' in graph:
            raise ValueError('Incomplete consumer dependency resolution')
        selected = {}
        for line in graph.splitlines():
            if ' (c)' in line:
                continue
            match = re.search(r'(top\.yukonga\.miuix\.kmp:[\w.-]+):([^\s]+)(?: -> ([^\s]+))?', line)
            if match:
                selected[match[1]] = match[3] or match[2]
        return selected

    compile_deps, runtime_deps = resolved(compile_graph), resolved(runtime_graph)
    for module, version in compile_deps.items():
        if module in runtime_deps and runtime_deps[module] != version:
            raise ValueError(f'{module} compiled with {version}, packaged with {runtime_deps[module]}')
    for artifact in ('core', 'ui', 'liquidglass'):
        if f'ing.fuyaoskyrocket.ui:{artifact}:' not in runtime_graph:
            raise ValueError(f'Missing UI integration: {artifact}')


def build(name, sources, directory, repo):
    project = extract(name, directory, sources)
    patch = ROOT / 'integrations' / (name + '.patch')
    env = {**os.environ, 'GIT_CEILING_DIRECTORIES': str(directory.resolve())}
    subprocess.run(['git', 'apply', '--no-index', '--whitespace=error', patch],
                   cwd=project, check=True, env=env)
    if name == 'FuyaoPhotos':
        project /= 'android'
    if 'fuyaoRepository' not in (project / 'settings.gradle.kts').read_text():
        raise ValueError('Patch was not applied')
    variant = 'fuyaoLiteRelease' if name == 'Keyboard' else 'release'
    task = ':app:assemble' + variant[0].upper() + variant[1:]
    args = ['./gradlew', '-PfuyaoRepository=' + repo.resolve().as_uri(), '--no-daemon']
    def graph(scope, filename):
        report = directory / filename
        with report.open('w') as stream:
            subprocess.run([*args, ':app:dependencies', '--configuration', variant + scope + 'Classpath'],
                           cwd=project, stdout=stream, check=True, env=env)
        return report.read_text()
    compile_graph = graph('Compile', 'compile-dependencies.txt')
    runtime_graph = graph('Runtime', 'dependencies.txt')
    validate_classpaths(compile_graph, runtime_graph)
    if ('ing.fuyaoskyrocket.ui:alwave:' in runtime_graph) != (name == 'Keyboard'):
        raise ValueError('Only Keyboard should require the ALWave module')
    if name == 'Keyboard' and 'project :alwave' in runtime_graph:
        raise ValueError('The original project module must not be packaged alongside the FuyaoUI adapter')
    subprocess.run([*args, task], cwd=project, check=True, env=env)
    android = '{http://schemas.android.com/apk/res/android}'
    merged = project / 'app/build/intermediates/merged_manifest' / variant
    manifest = ET.parse(next(merged.glob('*/AndroidManifest.xml')))
    minimum = {'Keyboard': '37', 'FuyaoLocale': '33'}.get(name, '26')
    if manifest.find('uses-sdk').get(android + 'minSdkVersion') != minimum:
        raise ValueError('Minimum API changed')
    entries = {e.get(android + 'name').split('.')[-1] for e in manifest.findall('application/activity')
               if e.get(android + 'theme') == '@style/Theme.Fuyao.Starting'}
    expected = {'MainActivity', 'ImeSettingsActivity'} if name == 'Keyboard' else {'MainActivity'}
    if entries != expected:
        raise ValueError(f'Unexpected splash screen targets: {entries}')
    artifacts = []
    for metadata in (project / 'app/build/outputs/apk').rglob('output-metadata.json'):
        for item in json.loads(metadata.read_bytes())['elements']:
            artifacts.append(metadata.parent / item['outputFile'])
    if not artifacts or not all(a.is_file() for a in artifacts):
        raise ValueError('Missing application output')
    for path in artifacts:
        print(path)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('client', choices=CLIENTS)
    parser.add_argument('--sources', type=Path, default=ROOT.parent)
    parser.add_argument('--repository', type=Path, default=ROOT / 'build/repository')
    args = parser.parse_args()
    base = ROOT / 'build/consumers'
    base.mkdir(parents=True, exist_ok=True)
    directory = Path(tempfile.mkdtemp(dir=base, prefix=args.client + '-'))
    print(directory, flush=True)
    build(args.client, args.sources, directory, args.repository)
