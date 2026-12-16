"""Reproduce the unmodified AppleLikeWavesKotlin snapshot from a local checkout."""
import argparse
import hashlib
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parents[1]

# Source and audio attribution stay fixed when consumer test revisions change.
SOURCE = 'AppleLikeWavesKotlin'
WAVE_REVISION = 'b86fbe352684f90484d842d272a73d78c0f9739c'
SAMPLE_REVISION = '6047cf9ab7ee3611302651ea152745a074ccec30'
UPSTREAM = ROOT / 'alwave/upstream'
SAMPLE = 'app/src/voice/assets/voice/jfk.pcm'
AUDIO = ROOT / 'catalog/src/main/assets/alwave/jfk.pcm'
MANIFEST = ROOT / 'alwave/sources.sha256'


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def snapshot():
    files = sorted(p for p in UPSTREAM.rglob('*') if p.is_file())
    if not files or not AUDIO.is_file():
        raise ValueError('Missing ALWave checkout or Catalog audio')
    return ''.join(f'{digest(p)}  {p.relative_to(ROOT).as_posix()}\n' for p in files + [AUDIO])


def sync(sources):
    def git(name, *args):
        return subprocess.check_output(['git', '-C', sources / name, *args])
    files = git(SOURCE, 'ls-tree', '-r', '--name-only', WAVE_REVISION, '--',
                'src/main/kotlin', 'src/main/resources', 'LICENSE', 'THIRD_PARTY_NOTICES.md').decode().splitlines()
    inputs = {UPSTREAM / f: git(SOURCE, 'show', WAVE_REVISION + ':' + f) for f in files}
    inputs[AUDIO] = git('Keyboard', 'show', SAMPLE_REVISION + ':' + SAMPLE)
    if {p for p in UPSTREAM.rglob('*') if p.is_file()} - inputs.keys():
        raise ValueError('Review stale or locally added files before importing the snapshot')
    for path, data in inputs.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    MANIFEST.write_text(snapshot())


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--sync', type=Path, metavar='REPOSITORY_PARENT')
    args = parser.parse_args()
    if args.sync:
        sync(args.sync)
    if MANIFEST.read_text() != snapshot():
        raise ValueError('ALWave snapshot changed. Sync the pinned sources instead of editing the copy.')
    print('Verified ALWave sources, MIT notices and the Catalog PCM excerpt')
