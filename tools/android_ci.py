"""Build and check Fuyao Android application artifacts. No network publishing here."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
TYPES = {'release': '', 'debug': '.debug', 'releaseUnsigned': '.unsigned', 'debugUnsigned': '.debug.unsigned'}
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
    if repo == 'FuyaoPhotos':
        root /= 'android'
    return root / ('catalog' if repo == 'FuyaoUI' else 'app')


def variants(repo, mode):
    for kind in TYPES if mode == 'all' else (('release', 'debug') if mode == 'both' else [mode]):
        for flavor in FLAVORS if repo == 'FuyaoKeyboard' else ['']:
            variant = flavor + kind[0].upper() + kind[1:] if flavor else kind
            identity = 'com.baidu.input_mi' if flavor.startswith('miui') else APPLICATIONS[repo]
            yield kind, flavor, variant, identity + TYPES[kind]


def run_gradle(app, repo, mode, floor):
    if repo == 'FuyaoKeyboard' and not (app / 'voice-pack').exists():
        subprocess.run(['bash', 'voice-native/fetch-qnn.sh'], cwd=app.parent, check=True)
    args = ['./gradlew', '--no-daemon', '--max-workers=3', '--no-build-cache', '--console=plain',
            '-Dorg.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8',
            f'-PfuyaoBuildFloor={floor}', '-PfuyaoExternalSigning=true']
    if repo != 'FuyaoUI':
        args.append('-PfuyaoRepository=' + (ROOT / 'build/repository').as_uri())
    if repo == 'FuyaoPhotos':
        subprocess.run(['python3', 'scripts/generate-motion-tokens.py', '--check'], cwd=app.parent.parent, check=True)
    checks = {
        'FuyaoUI': [':core:testDebugUnitTest', ':ui:testDebugUnitTest', ':liquidglass:testDebugUnitTest',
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
                   env=env, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    require(result.returncode == 0, f'{kind} signing failed. Check the key and signing credentials.')


def certificate(tool, apk, unsigned):
    result = subprocess.run([tool, 'verify', '--print-certs', apk], capture_output=True, text=True)
    if unsigned:
        require(result.returncode != 0 and 'DOES NOT VERIFY' in result.stderr + result.stdout,
                f'Unexpected signer or verification error for {apk.name}')
        with zipfile.ZipFile(apk) as z:
            require(not any(re.fullmatch(r'META-INF/[^/]+\.(RSA|DSA|EC|SF)', n, re.I)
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
    require(('application-debuggable' in info) == kind.startswith('debug'), f'Wrong build type in {apk.name}')
    tree = subprocess.check_output([tools / 'aapt2', 'dump', 'xmltree', apk, '--file', 'AndroidManifest.xml'], text=True)
    for component in ('DebugInitializer', 'ReportActivity'):
        require(('ing.fuyaoskyrocket.ui.diagnostics.' + component in tree) == kind.startswith('debug'),
                f'Incorrect debug component {component} in {apk.name}')
    expected = set(ABIS) if abi == 'universal' else {abi}
    with zipfile.ZipFile(apk) as z:
        names = z.namelist()
        actual = {n.split('/')[1] for n in names if n.startswith('lib/') and n.endswith('.so')}
        require(actual == expected, f'Wrong ABIs for {apk.name}: {actual}')
        require(any(n.startswith('assets/fuyaoui/NOTICE') for n in names), 'Missing FuyaoUI notices')
    return certificate(tools / 'apksigner', apk, kind.endswith('Unsigned'))


def collect(app, repo, mode, destination=None, release_tag=None):
    tools = Path(os.environ['ANDROID_HOME']) / 'build-tools/37.0.0'
    pins = {k: os.environ.get(k.upper() + '_CERT_SHA256', '').lower().replace(':', '')
            for k in ('release', 'debug')}
    if release_tag:
        require(mode == 'both' and re.fullmatch(r'v\d+\.\d+\.\d+', release_tag), 'Invalid Release request')
    if destination:
        for kind in pins:
            if mode in (kind, 'both', 'all'):
                require(re.fullmatch('[0-9a-f]{64}', pins[kind]), f'Missing or invalid {kind} fingerprint')
        require(not pins['release'] or pins['release'] != pins['debug'], 'Release and Debug keys must differ')
        destination.mkdir(parents=True, exist_ok=False)
    versions, files, signers = set(), [], {}
    commit = None
    if repo == 'FuyaoKeyboard':
        commit = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=app, text=True).strip()
    with tempfile.TemporaryDirectory() as tmp:
        for kind, flavor, variant, identity in variants(repo, mode):
            folder = app / 'build/outputs/apk' / flavor / kind
            meta = json.loads((folder / 'output-metadata.json').read_text())
            require(meta['variantName'] == variant and meta['applicationId'] == identity, 'Wrong variant metadata')
            if flavor:
                build = json.loads((folder / 'build-metadata.json').read_text())
                require(build['commitHash'] == commit, f'Stale keyboard metadata in {variant}')
            found = set()
            for item in meta['elements']:
                abi = next((x['value'] for x in item['filters'] if x['filterType'] == 'ABI'), 'universal')
                require(abi not in found, f'Duplicate {abi} in {variant}')
                found.add(abi)
                source = folder / item['outputFile']
                require(source.parent == folder and source.is_file() and not source.is_symlink(), 'Unsafe output path')
                m = re.fullmatch(r'[A-Za-z]+-' + re.escape(identity) + r'-(\d+\.\d+(?:\.\d+)?)\(([0-9A-Z]+)\)-'
                                 + re.escape(abi + '-' + variant) + r'\.apk', source.name)
                require(m, f'Unexpected APK name: {source.name}')
                marketing, number = m.groups()
                code = item['versionCode']
                if repo == 'FuyaoColorPicker':
                    require(number == str(code) and item['versionName'].split('-')[0] == marketing, 'Color version mismatch')
                else:
                    require(item['versionName'].split('-')[0] == number, f'Build number mismatch in {variant}')
                versions.add((marketing, number, code))
                if release_tag:
                    require(marketing == release_tag[1:].removesuffix('.0'), 'Release tag does not match app version')
                target = source
                if destination:
                    # GitHub normalizes parentheses in uploaded asset names.
                    target = destination / source.name.replace('(', '-').replace(')', '')
                    if kind in pins:
                        certificate(tools / 'apksigner', source, True)
                        sign(tools / 'apksigner', source, target, Path(tmp) / (kind + '.store'), kind)
                    else:
                        shutil.copyfile(source, target)
                fingerprint = verify_apk(tools, target, identity, abi, kind, item)
                if destination and kind in pins:
                    require(fingerprint == pins[kind], f'Wrong {kind} certificate')
                require(signers.setdefault(kind, fingerprint) == fingerprint, 'Mixed signers')
                files.append(target)
            require(found == {*ABIS, 'universal'}, f'Missing ABI for {variant}')
            print(f'{variant}: verified four ABIs and universal', flush=True)
    require(len(versions) == 1, 'Mixed build numbers across variants')
    if destination:
        if 'release' in signers:
            require(signers['release'] != signers.get('debug'), 'Release and Debug must use distinct keys')
        (destination / 'SHA256SUMS').write_text(''.join(f'{sha(f)}  {f.name}\n' for f in sorted(files)))
    print(repo, len(files), 'APKs', versions.pop(), flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('command', choices=['build', 'collect', 'check'])
    parser.add_argument('repo', choices=APPLICATIONS)
    parser.add_argument('root', type=Path)
    parser.add_argument('mode', choices=[*TYPES, 'both', 'all'])
    parser.add_argument('--out', type=Path)
    parser.add_argument('--tag')
    parser.add_argument('--floor', type=int, default=0)
    args = parser.parse_args()
    app = module(args.repo, args.root.resolve())
    if args.command == 'build':
        run_gradle(app, args.repo, args.mode, args.floor)
    else:
        if args.command == 'collect' and not args.out:
            parser.error('collect requires a fresh --out directory')
        collect(app, args.repo, args.mode, args.out, args.tag)
