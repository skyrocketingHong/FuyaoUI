"""Explicit, fixed-version Maven checks and transactional updates. Normal builds never run this."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
import difflib
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import urllib.request
import xml.etree.ElementTree as ET

from registry import ROOT, HOSTS, aliases, components, versions

REPORT = ROOT / 'build/upstream'
CATALOG = 'gradle/libs.versions.toml'
LOCKS = ['settings-gradle.lockfile', 'catalog/gradle.lockfile', 'core/gradle.lockfile',
         'ui/gradle.lockfile', 'mochi/gradle.lockfile', 'navigation/liquidglass/gradle.lockfile', 'alwave/gradle.lockfile', 'diagnostics/gradle.lockfile']
VERIFICATION = 'gradle/verification-metadata.xml'
MANAGED = [CATALOG, *LOCKS, VERIFICATION, 'catalog/src/main/assets/components.json']
VERSION = re.compile(r'(\d+(?:\.\d+){1,3})(?:-(alpha|beta|milestone|m|rc)(\d+))?', re.I)
CHANNEL = {'alpha': 0, 'beta': 1, 'm': 2, 'milestone': 2, 'rc': 3, 'stable': 4}


def order(version):
    parts = VERSION.fullmatch(version)
    if not parts:
        raise ValueError(f'Not a fixed version: {version}')
    return (tuple(map(int, parts[1].split('.'))), CHANNEL[(parts[2] or 'stable').lower()], int(parts[3] or 0))


def inventory():
    data = versions()
    result = {}
    for alias, spec in data['libraries'].items():
        group = spec.get('version', {}).get('ref', 'compose')
        result[spec['module']] = (group, alias)
    result['com.android.tools.build:gradle'] = ('agp', 'agp')
    result['org.jetbrains.kotlin:kotlin-gradle-plugin'] = ('kotlin', 'kotlin')
    result['org.jetbrains.kotlin:compose-compiler-gradle-plugin'] = ('kotlin', 'kotlin')
    if {v[0] for v in result.values()} != set(data['versions']):
        raise ValueError('Unregistered dependency family')
    return result


def host_inventory():
    # Only the fixed, documented public Maven endpoints. No URLs from app builds.
    result = {}
    for coordinate, (server, versions) in json.loads((ROOT / 'registry/host-dependencies.json').read_text()).items():
        if (not re.fullmatch(r'[a-zA-Z0-9_.-]+:[a-zA-Z0-9_.-]+', coordinate)
                or server not in {'dl.google.com', 'repo.maven.apache.org', 'jitpack.io'}
                or not versions or not set(versions).issubset(HOSTS)):
            raise ValueError('Invalid host dependency record')
        result[coordinate] = (server, versions)
    return result


def baseline():
    digest = hashlib.sha256()
    for file in sorted([ROOT / name for name in MANAGED] + [ROOT / 'registry/components.json', ROOT/'registry/showcases.json',
                       ROOT/'catalog/src/main/kotlin/Samples.kt',
                       ROOT/'gradle/wrapper/gradle-wrapper.properties', ROOT/'settings.gradle.kts', ROOT/'registry/host-dependencies.json',
                       ROOT/'tools/registry.py', ROOT/'tools/upstream.py', ROOT/'build.gradle.kts',
                       ROOT/'apk/build.gradle', ROOT/'apk/settings.gradle', *(ROOT/'apk/src').rglob('*.groovy'),
                       *(ROOT / name / 'build.gradle.kts' for name in ('catalog', 'core', 'mochi', 'ui', 'navigation/liquidglass', 'alwave', 'diagnostics'))]):
        digest.update(file.read_bytes())
    return digest.hexdigest()


def resolved():
    result = {}
    for name in LOCKS:
        for line in (ROOT/name).read_text().splitlines():
            if 'releaseRuntimeClasspath' in line or 'debugUnitTestRuntimeClasspath' in line:
                artifact, version = line.split('=')[0].rsplit(':', 1)
                result.setdefault(artifact, {})[name] = version
    return result


def fetch(module, host=None):
    group, artifact = module.split(':')
    if host == 'jitpack.io':
        server = 'https://jitpack.io/'
    elif host == 'dl.google.com' or not host and group.startswith(('androidx.', 'com.android.')):
        server = 'https://dl.google.com/dl/android/maven2/'
    else:
        server = 'https://repo.maven.apache.org/maven2/'
    url = server + group.replace('.', '/') + '/' + artifact + '/maven-metadata.xml'
    with urllib.request.urlopen(url, timeout=12) as response:
        raw = response.read(2**22)
    data = ET.fromstring(raw)
    if data.findtext('groupId') != group or data.findtext('artifactId') != artifact:
        raise ValueError(f'Unexpected metadata for {module}')
    available = sorted({v.text for v in data.findall('versioning/versions/version')
                        if v.text and VERSION.fullmatch(v.text)}, key=order)
    if not available:
        raise ValueError('Empty metadata')
    stable = next((v for v in reversed(available) if '-' not in v), None)
    preview = next((v for v in reversed(available) if '-' in v and (not stable or order(v) > order(stable))), None)
    return dict(available=available, stable=stable, preview=preview, url=url,
                checked=datetime.now(timezone.utc).isoformat(timespec='seconds'))


def dump(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=path.parent, delete=False) as tmp:
        tmp.write(content)
    if path.exists():
        shutil.copymode(path, tmp.name)
    os.replace(tmp.name, path)


def check(groups, offline):
    all_modules = inventory()
    hosts = host_inventory()
    if set(groups) - set(versions()['versions']) - {'hosts', 'transitive'}:
        raise ValueError('Unknown component group')
    cached = REPORT/'metadata.json'
    cache = json.loads(cached.read_bytes()) if cached.exists() else {}
    dependencies = resolved()
    for module in hosts:
        all_modules.setdefault(module, ('hosts', None))
    if 'transitive' in groups:
        for module in dependencies:
            all_modules.setdefault(module, ('transitive', None))
    registry = components()
    changes = set()
    report = {'baseline': baseline(), 'modules': {}}

    def query(module):
        try:
            if offline:
                raise OSError('offline')
            return fetch(module, hosts.get(module, (None,))[0]), None
        except (OSError, ET.ParseError, ValueError) as error:
            return cache.get(module, {}), str(error)

    selected = [m for m, (group, _) in all_modules.items() if not groups or group in groups or ('hosts' in groups and m in hosts)]
    with ThreadPoolExecutor(max_workers=4) as pool:
        for module, (info, error) in zip(selected, pool.map(query, selected)):
            group, alias = all_modules[module]
            if not error:
                cache[module] = info
            host_versions = hosts.get(module, (None, {}))[1]
            declared = versions()['versions'].get(group)
            locks = dependencies.get(module, {})
            current = next(iter(locks.values()), declared)
            if current is None:
                current = ', '.join(sorted(set(host_versions.values())))
            affected = [key for key in registry if alias in aliases(key) or alias in ('kotlin', 'agp', 'bom', 'junit')]
            stable, preview = info.get('stable'), info.get('preview')
            candidates = list(host_versions.values()) if group == 'hosts' else [current]
            upgrades = [v for v in (stable, preview) if v and any(
                VERSION.fullmatch(c) and order(v) > order(c) for c in candidates)]
            if upgrades and not error:
                changes.update(affected)
            report['modules'][module] = dict(**info, error=error, group=group, current=current, resolved=locks,
                declared=declared, components=affected, hostDeclarations=host_versions,
                hosts=list(host_versions) if group == 'hosts' else list(HOSTS),
                upgrades=upgrades)
            print(f'{group} {module} {current} stable={stable} preview={preview} last={info.get("checked")} {error or ""}')
    dump(cached, json.dumps(cache, indent=2).encode())
    dump(REPORT/'report.json', json.dumps(report, indent=2).encode())
    dump(ROOT/'catalog/build/generated/updates/affected.txt', '\n'.join(sorted(changes)).encode())
    print('Report: build/upstream/report.json')


def proposal(selections, cross_major=False):
    report = json.loads((REPORT/'report.json').read_bytes())
    if report['baseline'] != baseline():
        raise ValueError('Baseline changed. Run checkUpstream again.')
    text = (ROOT/CATALOG).read_text()
    old = versions()['versions']
    if not selections:
        raise ValueError('Select group=version using -Pversions')
    for group, candidate in selections.items():
        if group not in old or not VERSION.fullmatch(candidate):
            raise ValueError(f'Unknown group or non-fixed version: {group}={candidate}')
        if order(candidate) < order(old[group]):
            raise ValueError(f'Refusing a downgrade of {group}')
        if group != 'compose' and order(candidate)[0][0] != order(old[group])[0][0] and not cross_major:
            raise ValueError(f'Cross-major change for {group} requires -PcrossMajor=true')
        for module, (family, alias) in inventory().items():
            if group != family or (group == 'compose' and alias != 'bom'):
                continue
            entry = report['modules'].get(module)
            if not entry or entry['error'] or candidate not in entry['available']:
                raise ValueError(f'No successful matching check for {module}:{candidate}')
        source = f'{group} = "{old[group]}"'
        if text.count(source) != 1:
            raise ValueError(f'No unique declaration for {group}')
        text = text.replace(source, f'{group} = "{candidate}"')
    return text


def hashes(path):
    root = ET.parse(path)
    return {(c.get('group'), c.get('name'), c.get('version'), a.get('name')): h.get('value')
            for c in root.findall('.//{*}component') for a in c.findall('{*}artifact') for h in a.findall('{*}sha256')}


def snapshot():
    return {name: (ROOT/name).read_bytes() for name in MANAGED}


def install(before, after):
    if snapshot() != before:
        raise ValueError('Concurrent changes detected')
    changed = []
    try:
        for name, data in after.items():
            path = ROOT/name
            if before[name] == data:
                continue
            if path.read_bytes() != before[name]:
                raise ValueError(f'Concurrent changes to {name}')
            dump(path, data)
            changed.append(name)
    except BaseException:
        for name in reversed(changed):
            if (ROOT/name).read_bytes() == after[name]:
                dump(ROOT/name, before[name])
        raise


def update(selections, apply, cross_major):
    before = snapshot()
    candidate = proposal(selections, cross_major)
    original = before[CATALOG].decode()
    print(''.join(difflib.unified_diff(original.splitlines(True), candidate.splitlines(True), CATALOG, CATALOG)))
    if not apply or original == candidate:
        return
    fingerprint = baseline()
    with tempfile.TemporaryDirectory(prefix='fuyaoui-update-') as tmp:
        stage = Path(tmp)
        shutil.copytree(ROOT, stage, dirs_exist_ok=True, ignore=shutil.ignore_patterns(
            '.git', '.idea', 'build', '.gradle', '.kotlin', '__pycache__', 'local.properties', 'signing.properties',
            '*.jks', '*.keystore', '*.p12', '*.pfx'))
        (stage/CATALOG).write_text(candidate)
        env = os.environ.copy()
        if not (env.get('ANDROID_HOME') or env.get('ANDROID_SDK_ROOT')):
            for line in (ROOT/'local.properties').read_text().splitlines():
                if line.startswith('sdk.dir='):
                    env['ANDROID_HOME'] = line.split('=', 1)[1]
        subprocess.run(['python3', 'tools/registry.py'], check=True, cwd=stage)
        tasks = ['./gradlew', '--no-daemon', ':core:test', ':mochi:test', ':ui:test', ':liquidglass:test', ':alwave:test', ':diagnostics:lintRelease',
                 ':catalog:assembleRelease', ':catalog:lintRelease',
                 ':core:lintRelease', ':ui:lintRelease', ':liquidglass:lintRelease', ':alwave:lintRelease',
                 *(':' + m + ':publishReleasePublicationToStagingRepository' for m in ('core', 'ui', 'liquidglass', 'alwave'))]
        subprocess.run(tasks + ['--write-locks', '--write-verification-metadata', 'sha256'], cwd=stage, env=env, check=True)
        known = hashes(ROOT/VERIFICATION)
        for key, value in hashes(stage/VERIFICATION).items():
            if key in known and known[key] != value:
                raise ValueError(f'Existing artifact changed: {key}')
        subprocess.run(tasks, cwd=stage, env=env, check=True)
        for host in ('FuyaoLocale', 'FuyaoPhotos', 'FuyaoColorPicker', 'Keyboard'):
            subprocess.run(['python3', 'tools/consumers.py', host, '--sources', str(ROOT.parent)],
                           cwd=stage, env=env, check=True)
        if fingerprint != baseline():
            raise ValueError('Project changed during validation')
        after = {name: (stage/name).read_bytes() for name in MANAGED}
        for name, data in before.items():
            dump(REPORT/'rollback'/name, data)
        dump(REPORT/'rollback.json', json.dumps({k: hashlib.sha256(v).hexdigest() for k, v in after.items()}).encode())
        install(before, after)
        print('Updated', ', '.join(name for name in MANAGED if before[name] != after[name]))


def rollback():
    current = snapshot()
    expected = json.loads((REPORT/'rollback.json').read_bytes())
    saved = {name: (REPORT/'rollback'/name).read_bytes() for name in MANAGED}
    changes = {name: data for name, data in saved.items() if hashlib.sha256(data).hexdigest() != expected[name]}
    if any(hashlib.sha256(current[name]).hexdigest() != expected[name] for name in changes):
        raise ValueError('Refusing to overwrite later changes')
    install(current, changes)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('task', choices=['check', 'update', 'rollback'])
    parser.add_argument('--groups', default='')
    parser.add_argument('--versions', default='')
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--apply', action='store_true')
    parser.add_argument('--cross-major', action='store_true')
    args = parser.parse_args()
    if args.task == 'check':
        check(args.groups.split(',') if args.groups else [], args.offline)
    elif args.task == 'update':
        pairs = args.versions.split(',') if args.versions else []
        requested = dict(pair.split('=', 1) for pair in pairs)
        if len(requested) != len(pairs):
            parser.error('Repeated group')
        update(requested, args.apply, args.cross_major)
    else:
        rollback()
