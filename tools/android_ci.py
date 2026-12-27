"""Build and check Fuyao Android application artifacts. No network publishing here."""
import argparse
import base64
import hashlib
import json
import os
import re
import subprocess
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TYPES = {'release': '', 'debug': '.beta'}
MODES = {'release': ('release',), 'beta': ('debug',), 'both': ('release', 'debug')}
ABIS = ('arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64')
APPLICATIONS = {
    'FuyaoUI': 'ing.fuyaoskyrocket.ui.catalog',
    'FuyaoLocale': 'ing.fuyaoskyrocket.applocale',
    'FuyaoPhotos': 'ing.fuyaoskyrocket.photoinfo',
    'FuyaoColorPicker': 'ing.fuyaoskyrocket.colorpicker',
    'FuyaoKeyboard': 'ing.fuyaoskyrocket.keyboard',
}
FLAVORS = ('fuyaoLite', 'miuiLite', 'fuyaoUniversal', 'miuiUniversal')


def require(condition, message):
    if not condition:
        raise ValueError(message)


def sha(file):
    with file.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def module(repo, root):
    if repo == 'FuyaoKeyboard' and (root / 'Android').is_dir():
        root /= 'Android'
    if repo == 'FuyaoPhotos':
        root /= 'android'
    return root / ('catalog' if repo == 'FuyaoUI' else 'app')


def variants(repo, mode):
    require(mode in MODES, 'Unsupported APK mode')
    for kind in MODES[mode]:
        for flavor in FLAVORS if repo == 'FuyaoKeyboard' else ['']:
            variant = flavor + kind[0].upper() + kind[1:] if flavor else kind
            identity = 'com.baidu.input_mi' if flavor.startswith('miui') else APPLICATIONS[repo]
            yield kind, flavor, variant, identity + TYPES[kind]


def baseline_path(app, repo):
    return (app.parent.parent / 'shared/Version.xcconfig' if repo == 'FuyaoPhotos'
            else app.parent / 'build-baseline.properties')


def read_baseline(text):
    rows = re.findall(r'^[ \t]*(LAST_(?:VERSION|BUILD|COUNTER|CODE))[ \t]*=[ \t]*(\S+)[ \t]*$', text, re.MULTILINE)
    require(len(rows) == len(dict(rows)) == 4, 'Missing or duplicate release baseline field')
    return dict(rows)


def stable_version(version):
    require(re.fullmatch(r'(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}', version),
            f'Invalid production version: {version}')
    return tuple(map(int, version.split('.')))


def release_receipt(repo, tag, before, names):
    """Recover the reservation from BOTH channels, including historical train corrections."""
    require(tag.startswith('v'), 'Expected a stable vY.M.P tag')
    version = tag[1:]
    current, previous = stable_version(version), stable_version(before['LAST_VERSION'])
    require(current >= previous, 'Published version precedes its checkpoint')
    display = version.removesuffix('.0').removesuffix('.0')
    product = 'FuyaoUICatalog' if repo == 'FuyaoUI' else repo
    numbers = {}
    remaining = set(names)
    for kind, _, variant, identity in variants(repo, 'both'):
        for abi in (*ABIS, 'universal'):
            prefix = f'{product}-{identity}-{display}-'
            suffix = '-' + abi + '-' + re.sub('[dD]ebug$', 'Beta', variant) + '.apk'
            matches = [name for name in remaining if name.startswith(prefix) and name.endswith(suffix)]
            require(len(matches) == 1, f'Expected one {variant} {abi} APK in {tag}')
            name = matches[0]
            remaining.remove(name)
            number = name[len(prefix):-len(suffix)]
            require(numbers.setdefault(kind, number) == number, 'Mixed published build numbers')
    require(not remaining, 'Unexpected release assets')
    old = re.fullmatch(r'([1-9][0-9]*[A-Z]+)([1-9][0-9]{0,3})', before['LAST_BUILD'])
    release = re.fullmatch(r'[1-9][0-9]*[A-Z]+([1-9][0-9]{0,3})', numbers['release'])
    require(old and release, 'Invalid release build number')
    beta = re.fullmatch(old[1] + r'9([1-9][0-9]{0,3})', numbers['debug'])
    require(beta and int(beta[1]) >= int(old[2]), 'Invalid Beta reservation')
    n, r = int(beta[1]), int(old[2])
    if current[:2] != previous[:2]:
        serial = n - r + 1
    else:
        serial = n + 1 if current == previous else max(n, r + 1)
    require(int(release[1]) == serial, 'Published channels do not share a reservation')
    code = (int(before['LAST_CODE']) // 100000 + (1 if current == previous else 2)) * 100000 + serial
    require(0 < int(before['LAST_CODE']) < code <= 2100000000, 'Invalid published versionCode')
    return {'LAST_VERSION': version, 'LAST_BUILD': numbers['release'],
            'LAST_COUNTER': str(int(before['LAST_COUNTER']) + n - r + 1), 'LAST_CODE': str(code)}


def verify_baseline(app, repo, write=False, target=None):
    """Match the latest published pair and its checksums to the source at that tag."""
    path = baseline_path(app, repo)
    source = path.read_text()
    local = read_baseline(source)

    def api(endpoint, accept='application/vnd.github+json'):
        return subprocess.check_output(['gh', 'api', f'repos/skyrocketingHong/{repo}/{endpoint}',
                                        '-H', f'Accept: {accept}'])

    release = json.loads(api('releases/latest'))
    tag = release['tag_name']
    require(not release['draft'] and not release['prerelease'] and release['published_at'], 'Not a stable release')
    stable_version(tag.removeprefix('v'))
    if target:
        require(target.startswith('v') and stable_version(target[1:]) > stable_version(tag[1:]),
                'Target must be newer than the latest published release')
    relative = ('Android/' if repo == 'FuyaoKeyboard' else '') + (
        'shared/Version.xcconfig' if repo == 'FuyaoPhotos' else 'build-baseline.properties')
    previous = read_baseline(api(f'contents/{relative}?ref={tag}', 'application/vnd.github.raw+json').decode())
    assets = {a['name']: a for a in release['assets'] if a['state'] == 'uploaded'}
    require(len(assets) == len(release['assets']) and 'SHA256SUMS' in assets, 'Incomplete release assets')
    manifest = assets.pop('SHA256SUMS')
    sums = api(f"releases/assets/{manifest['id']}", 'application/octet-stream')
    require(manifest['digest'] == 'sha256:' + hashlib.sha256(sums).hexdigest(), 'Invalid checksum manifest')
    expected = {asset['digest'].removeprefix('sha256:') + '  ' + name for name, asset in assets.items()}
    require(sorted(sums.decode().splitlines()) == sorted(expected), 'Release asset digests differ from SHA256SUMS')
    receipt = release_receipt(repo, tag, previous, assets)
    print(repo, tag, receipt, flush=True)
    if local == receipt:
        return
    require(write, 'Baseline differs from the published receipt. Review and sync with baseline --write.')
    require(stable_version(receipt['LAST_VERSION']) > stable_version(local['LAST_VERSION']) and
            int(receipt['LAST_COUNTER']) >= int(local['LAST_COUNTER']) and
            int(receipt['LAST_CODE']) > int(local['LAST_CODE']), 'Refusing to replace a conflicting checkpoint')
    updated = source
    for key, value in receipt.items():
        updated = re.sub(rf'^([ \t]*{key}[ \t]*=[ \t]*)\S+', r'\g<1>' + value, updated, flags=re.MULTILINE)
    with tempfile.TemporaryDirectory(dir=path.parent) as tmp:
        pending = Path(tmp) / path.name
        pending.write_text(updated)
        pending.chmod(path.stat().st_mode)
        require(not path.is_symlink() and path.read_text() == source and read_baseline(updated) == receipt,
                'Baseline file changed during verification')
        pending.replace(path)


def run_gradle(app, repo, mode, floor):
    require(mode in MODES, 'Unsupported APK mode')
    if repo == 'FuyaoKeyboard' and not (app / 'voice-pack').exists():
        subprocess.run(['bash', 'voice-native/fetch-qnn.sh'], cwd=app.parent, check=True)
    args = ['./gradlew', '--no-daemon', '--max-workers=3', '--no-build-cache', '--console=plain',
            '-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8',
            f'-PfuyaoBuildFloor={floor}', '-PfuyaoExternalSigning=true',
            '-PfuyaoBuildRound=' + os.environ.get('GITHUB_RUN_NUMBER', '1')]
    if repo != 'FuyaoUI':
        args.append('-PfuyaoRepository=' + (ROOT / 'build/repository').as_uri())
    if repo == 'FuyaoPhotos':
        subprocess.run(['python3', 'scripts/generate-motion-tokens.py', '--check'], cwd=app.parent.parent, check=True)
    checks = {
        'FuyaoUI': [':core:testDebugUnitTest', ':mochi:testDebugUnitTest', ':ui:testDebugUnitTest', ':liquidglass:testDebugUnitTest',
                    ':alwave:testDebugUnitTest', 'verifyComponents', 'verifyAssets', 'verifyALWave'],
        'FuyaoLocale': [':app:testDebugUnitTest'],
        'FuyaoPhotos': [':app:testDebugUnitTest', ':app:testAndroidDom', ':app:lintDebug', ':app:lintRelease'],
        'FuyaoColorPicker': [':app:lintRelease'],
        'FuyaoKeyboard': [':app:testFuyaoReleaseUnitTest'],
    }
    tasks = [f':{app.name}:assemble{v[0].upper()}{v[1:]}' for _, _, v, _ in variants(repo, mode)]
    subprocess.run(args + checks[repo] + tasks, cwd=app.parent, check=True)


def sign(tool, source, target, store, kind):
    # Gradle never receives the two signing keys. Only this short-lived process signs.
    env = os.environ.copy()
    for field in ('STORE_PASSWORD', 'KEY_PASSWORD', 'KEY_ALIAS', 'KEYSTORE_BASE64'):
        env[field] = env.get(kind.upper() + '_' + field, '')
        require(env[field], f'Missing {kind} signing input {field}')
    if not store.exists():
        with store.open('xb') as stream:
            stream.write(base64.b64decode(''.join(env['KEYSTORE_BASE64'].split()), validate=True))
    # Do not pass the other signing identity to the signer subprocess.
    env = {k: v for k, v in env.items() if k in ('PATH', 'HOME', 'JAVA_HOME', 'TMPDIR', 'LANG',
                                               'STORE_PASSWORD', 'KEY_PASSWORD', 'KEY_ALIAS')}
    result = subprocess.run([tool, 'sign', '--ks', store, '--ks-key-alias', env['KEY_ALIAS'],
                    '--ks-pass', 'env:STORE_PASSWORD', '--key-pass', 'env:KEY_PASSWORD',
                    '--v1-signing-enabled', 'true', '--v2-signing-enabled', 'true',
                    '--v4-signing-enabled', 'false', '--out', target, source],
                   env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=False)
    require(result.returncode == 0, f'{kind} signing failed. Check the key and signing credentials.')


def certificate(tool, apk, unsigned):
    result = subprocess.run([tool, 'verify', '--print-certs', apk], capture_output=True, text=True, check=False)
    if unsigned:
        require(result.returncode != 0 and 'DOES NOT VERIFY' in result.stderr + result.stdout,
                f'Unexpected signer or verification error for {apk.name}')
        with zipfile.ZipFile(apk) as z:
            require(not any(re.fullmatch(r'META-INF/[^/]+\.(RSA|DSA|EC|SF)', n, re.IGNORECASE)
                            for n in z.namelist()), 'Unexpected signature file')
        with apk.open('rb') as stream:
            stream.seek(max(0, z.start_dir - 16))
            require(stream.read(16) != b'APK Sig Block 42', 'Unexpected APK signing block')
        return None
    hashes = set(re.findall(r'certificate SHA-256 digest: ([a-f0-9]{64})', result.stdout))
    require(result.returncode == 0 and len(hashes) == 1, f'Signature verification failed for {apk.name}')
    return hashes.pop()


def verify_apk(tools, apk, identity, abi, kind, meta):
    subprocess.run([tools / 'zipalign', '-c', '-P', '16', '4', apk], check=True, stdout=subprocess.DEVNULL)
    info = subprocess.check_output([tools / 'aapt2', 'dump', 'badging', apk], text=True)
    header = info.splitlines()[0]
    require(all(f"{k}='{v}'" in header for k, v in [('name', identity), ('versionCode', meta['versionCode']),
                ('versionName', meta['versionName'])]), f'Manifest mismatch for {apk.name}')
    beta = kind.startswith('debug')
    require(('application-debuggable' in info) == beta, f'Wrong debug flag in {apk.name}')
    label = re.search(r"^application-label:'([^']+)'", info, re.MULTILINE)
    require(label and ('Beta' in label[1].split()) == beta
            and 'Debug' not in label[1].split(), f'Wrong channel label in {apk.name}')
    tree = subprocess.check_output([tools / 'aapt2', 'dump', 'xmltree', apk, '--file', 'AndroidManifest.xml'], text=True)
    for component in ('DebugInitializer', 'ReportActivity'):
        require(('ing.fuyaoskyrocket.ui.diagnostics.' + component in tree) == beta,
                f'Incorrect debug component {component} in {apk.name}')
    expected = set(ABIS) if abi == 'universal' else {abi}
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        actual = {n.split('/')[1] for n in names if n.startswith('lib/') and n.endswith('.so')}
        require(actual == expected, f'Wrong ABIs for {apk.name}: {actual}')
        require(any(n.startswith('assets/fuyaoui/NOTICE') for n in names), 'Missing FuyaoUI notices')
    return certificate(tools / 'apksigner', apk, False)


def train_letters(minor):
    letters = ''
    index = minor + 1
    while index:
        index, digit = divmod(index - 1, 26)
        letters = chr(65 + digit) + letters
    return letters


def check_number(number, code, beta, baseline, n, marketing):
    """Independently verify both channel IDs against one Gradle reservation."""
    last = re.fullmatch(r'([1-9][0-9]*)([A-Z]+)([1-9][0-9]*)', baseline['LAST_BUILD'])
    require(last and int(last[3]) <= n <= 9999, 'Invalid build reservation')
    year, letters, serial = last.groups()
    core = marketing.split('+', 1)[0].split('-', 1)[0].split('.')
    current = tuple(map(int, core + ['0'] * (3 - len(core))))
    previous = stable_version(baseline['LAST_VERSION'])
    last_code = int(baseline['LAST_CODE'])
    require(0 < last_code <= 2100000000 and last_code % 100000 == int(serial), 'Invalid baseline versionCode')
    require(current >= previous, 'Product version regressed')
    if current[0] != previous[0]:
        require(current[1:] == (0, 0), 'Annual change must reset minor and patch')
    elif current[1] != previous[1]:
        require(current[2] == 0, 'Minor change must reset patch')
    prefix = (last_code // 100000 + 1) * 100000
    if beta:
        digits = '9' + str(n)
    elif current == previous:
        digits = str(n + 1)
    else:
        prefix += 100000
        digits = str(n - int(serial) + 1)
        if current[0] != previous[0]:
            year, letters = str(int(year) + 1), 'A'
        else:
            target = train_letters(current[1])
            require((len(target), target) >= (len(letters), letters), 'Release train would regress')
            letters = target
            if current[1] == previous[1]:
                digits = str(max(int(serial) + 1, n))
    require(number == year + letters + digits and code == prefix + int(digits)
            and 0 < code <= 2100000000, f'Build number or versionCode mismatch: {number}')


def collect(app, repo, mode, destination=None, release_tag=None):
    tools = Path(os.environ['ANDROID_HOME']) / 'build-tools/37.0.0'
    pins = {k: os.environ.get(k.upper() + '_CERT_SHA256', '').lower().replace(':', '')
            for k in ('release', 'debug')}
    if release_tag:
        require(mode == 'both' and re.fullmatch(r'v(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}', release_tag), 'Invalid Release request')
    require(mode in MODES, 'Unsupported APK mode')
    if destination:
        for kind, pin in pins.items():
            if kind in MODES[mode]:
                require(re.fullmatch('[0-9a-f]{64}', pin), f'Missing or invalid {kind} fingerprint')
        require(not pins['release'] or pins['release'] != pins['debug'], 'Release and Beta keys must differ')
        destination.mkdir(parents=True, exist_ok=False)
    baseline = read_baseline(baseline_path(app, repo).read_text())
    n = int((app / 'build/intermediates/build-number/sequence.txt').read_text())
    versions, files, signers = {}, [], {}
    commit = None
    timestamps = set()
    if repo == 'FuyaoKeyboard':
        commit = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=app, text=True).strip()
    with tempfile.TemporaryDirectory() as tmp:
        for kind, flavor, variant, identity in variants(repo, mode):
            folder = app / 'build/outputs/apk' / flavor / kind
            meta = json.loads((folder / 'output-metadata.json').read_text())
            require(meta['variantName'] == variant and meta['applicationId'] == identity, 'Wrong variant metadata')
            if flavor:
                build = json.loads((folder / 'build-metadata.json').read_text())
                timestamps.add(build['timestamp'])
                require(len(timestamps) == 1 and build['commitHash'] == commit, f'Stale keyboard metadata in {variant}')
                if release_tag:
                    require(build['versionName'] == release_tag[1:], 'Keyboard version mismatch')
            found = set()
            for item in meta['elements']:
                abi = next((x['value'] for x in item['filters'] if x['filterType'] == 'ABI'), 'universal')
                require(abi not in found, f'Duplicate {abi} in {variant}')
                found.add(abi)
                source = folder / item['outputFile']
                require(source.parent == folder and source.is_file() and not source.is_symlink(), 'Unsafe output path')
                m = re.fullmatch(r'[A-Za-z]+-' + re.escape(identity) + r'-([0-9]+(?:\.[0-9]+){0,2}(?:[-+][0-9A-Za-z.+-]+)?)\(([0-9A-Z]+)\)-'
                                 + re.escape(abi + '-' + variant) + r'\.apk', source.name)
                require(m, f'Unexpected APK name: {source.name}')
                marketing, number = m.groups()
                code = item['versionCode']
                beta = kind.startswith('debug')
                check_number(number, code, beta, baseline, n, marketing)
                require(item['versionName'] == number, f'Build number mismatch in {variant}')
                key = (marketing, number, code)
                require(versions.setdefault(beta, key) == key, 'Mixed builds within a channel')
                if release_tag:
                    require(marketing == release_tag[1:].removesuffix('.0').removesuffix('.0'),
                            'Release tag does not match app version')
                target = source
                if destination:
                    # GitHub normalizes parentheses in uploaded asset names.
                    filename = source.name.replace('(', '-').replace(')', '')
                    target = destination / re.sub(r'[dD]ebug(?=\.apk$)', 'Beta', filename)
                    certificate(tools / 'apksigner', source, True)
                    sign(tools / 'apksigner', source, target, Path(tmp) / (kind + '.store'), kind)
                fingerprint = verify_apk(tools, target, identity, abi, kind, item)
                if destination:
                    require(fingerprint == pins[kind], f'Wrong {kind} certificate')
                require(signers.setdefault(kind, fingerprint) == fingerprint, 'Mixed signers')
                files.append(target)
            require(found == {*ABIS, 'universal'}, f'Missing ABI for {variant}')
            print(f'{variant}: verified four ABIs and universal', flush=True)
    require(len({v[0] for v in versions.values()}) == 1, 'Mixed product versions')
    if destination:
        if 'release' in signers:
            require(signers['release'] != signers.get('debug'), 'Release and Beta must use distinct keys')
        (destination / 'SHA256SUMS').write_text(''.join(f'{sha(f)}  {f.name}\n' for f in sorted(files)))
    print(repo, len(files), 'APKs', list(versions.values()), flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('command', choices=['build', 'collect', 'check', 'baseline'])
    parser.add_argument('repo', choices=APPLICATIONS)
    parser.add_argument('root', type=Path)
    parser.add_argument('mode', nargs='?', choices=MODES)
    parser.add_argument('--write', action='store_true', help='Sync the confirmed published baseline')
    parser.add_argument('--out', type=Path)
    parser.add_argument('--tag')
    parser.add_argument('--floor', type=int, default=0)
    args = parser.parse_args()
    app = module(args.repo, args.root.resolve())
    if args.write and (args.command != 'baseline' or args.tag):
        parser.error('--write is only available with baseline and no tag')
    if args.command == 'baseline':
        verify_baseline(app, args.repo, args.write, args.tag)
    elif not args.mode:
        parser.error('Select beta, release or both')
    elif args.command == 'build':
        run_gradle(app, args.repo, args.mode, args.floor)
    else:
        if args.command == 'collect' and not args.out:
            parser.error('collect requires a fresh --out directory')
        collect(app, args.repo, args.mode, args.out, args.tag)
