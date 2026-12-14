"""Import pinned, already converted Android resources or audit a standalone checkout."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
import tarfile
import tempfile

ROOT = Path(__file__).resolve().parents[1]
PIN = 'd0131de63b573cdfca9f6a005fb36079742be432'
PREFIXES = ('eclair_', 'froyo_', 'gingerbread_', 'honeycomb_', 'holo_ics_', 'kitkat_', 'lollipop_', 'material_classic_')
DOCS = ROOT / 'docs/assets'


def digest(data):
    return hashlib.sha256(data).hexdigest()


def resources(directory):
    return {f.relative_to(directory).as_posix(): f for f in directory.glob('*/*')
            if f.name.startswith(PREFIXES) and f.is_file()}


def import_assets(repo, dest):
    with tempfile.TemporaryDirectory() as tmp:
        archive = Path(tmp) / 'source.tar'
        subprocess.run(['git', '-C', repo, 'archive', '-o', archive, PIN,
                        'app/src/main/res', 'docs/android-themes', 'docs/holo-ics'], check=True)
        with tarfile.open(archive) as tar:
            tar.extractall(tmp, filter='data')
        root = Path(tmp)
        files = resources(root / 'app/src/main/res')
        records = {}
        rewrites = {}
        for path in sorted((root / 'docs').glob('**/asset-manifest.json')):
            manifest = json.loads(path.read_bytes())
            era = path.parent.name
            for item in manifest['files']:
                key = item['target'].removeprefix('app/src/main/res/')
                if key in records or digest(files[key].read_bytes()) != item['sha256']:
                    raise ValueError(key)
                records[key] = dict(item, target=key, era=era)
            for item in manifest.get('xml_drawables_rewritten', []):
                key = item['target'].removeprefix('app/src/main/res/')
                if key.endswith(' (+qualifier dirs)'):
                    for candidate in files:
                        if candidate.endswith('/holo_ics_dimens.xml'):
                            rewrites[candidate] = item
                else:
                    rewrites[key] = item
            target = DOCS / era
            target.mkdir(parents=True, exist_ok=True)
            (target / 'source.json').write_text(json.dumps(manifest['source'], indent=2) + '\n')
            for notice in path.parent.glob('*NOTICE*'):
                (target / notice.name).write_bytes(notice.read_bytes())
        if len(records) != 2655 or len(files) != 2682 or rewrites.keys() - files.keys():
            raise ValueError('Unexpected source inventory')
        for key, path in sorted(files.items()):
            data = path.read_bytes()
            if key not in records:
                rule = 'FuyaoLocale translation of framework switch labels'
                if 'dimens' in key:
                    rule = 'FuyaoLocale qualifier-specific framework measurements'
                elif 'lollipop' in key or 'material_classic' in key:
                    rule = 'FuyaoLocale drawable theme or application palette'
                records[key] = dict(target=key, source='app/src/main/res/' + key, sourceCommit=PIN,
                                    sha256=digest(data), change=rule, license='See FuyaoLocale-NOTICE')
            if key in rewrites:
                records[key]['adaptation'] = {k: v for k, v in rewrites[key].items() if k != 'target'}
            if path.suffix == '.xml':
                # Original Eclair selectors contain U+FEFF inside XML elements.
                # Keep a verbatim input when adapting framework files for AAPT.
                output_bytes = data.replace(b'\xef\xbb\xbf', b'')
                if path.name == 'holo_ics_strings.xml':
                    output_bytes = b''.join(line for line in output_bytes.splitlines(keepends=True)
                                            if b'<string name="appearance_mode' not in line)
                if output_bytes != data:
                    original = DOCS / 'inputs' / key
                    original.parent.mkdir(parents=True, exist_ok=True)
                    original.write_bytes(data)
                    records[key]['inputSha256'] = digest(data)
                    records[key]['conversion'] = ('Keep only ON and OFF. The host owns the appearance labels.'
                                                   if path.name == 'holo_ics_strings.xml' else 'Remove embedded U+FEFF.')
                    data = output_bytes
                    records[key]['sha256'] = digest(data)
            output = dest / key
            output.parent.mkdir(parents=True, exist_ok=True)
            output.write_bytes(data)
        (DOCS / 'manifest.json').write_text(json.dumps([records[k] for k in sorted(records)],
                                                      indent=2, ensure_ascii=False) + '\n')


def verify(dest):
    records = json.loads((DOCS / 'manifest.json').read_bytes())
    files = resources(dest)
    if len(records) != 2682 or files.keys() != {row['target'] for row in records}:
        raise ValueError('Unexpected inventory or duplicate resource paths')
    for row in records:
        key = row['target']
        if 'inputSha256' in row and digest((DOCS / 'inputs' / key).read_bytes()) != row['inputSha256']:
            raise ValueError(f'Invalid conversion source {key}')
        if digest(files[key].read_bytes()) != row['sha256']:
            raise ValueError(key)
    print(f'{len(files)} resources verified')


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--from-repo', type=Path)
    parser.add_argument('--module', type=Path, default=ROOT / 'ui')
    parser.add_argument('--res', type=Path)
    args = parser.parse_args()
    dest = args.res or args.module / 'src/main/res'
    if args.from_repo:
        import_assets(args.from_repo, dest)
    verify(dest)
