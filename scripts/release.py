#!/usr/bin/env python3
"""Resolve a release without modifying the working tree or creating a tag."""
import os
import re
import subprocess
from pathlib import Path

BASE = 'v1.4.0'
VERSION = r'(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)'
TAG = re.compile(r'(?:星钥-|v)(' + VERSION + r')$')
HEADING = re.compile(r'^## +\[?(' + VERSION + r')(?=\]|\s|$)', re.M)


def git(*args):
    return subprocess.check_output(['git', *args], text=True).strip()


def parts(version):
    return tuple(map(int, version.split('.')))


def section(log, version):
    matches = [m for m in HEADING.finditer(log) if m[1] == version]
    if len(matches) > 1:
        raise ValueError('Duplicate CHANGELOG entry: ' + version)
    if not matches:
        return ''
    return re.split(r'^## +', log[matches[0].end():].partition('\n')[2], 1, flags=re.M)[0].strip()


def resolve():
    # The fallback floor also allows a standalone source archive to build locally.
    log = Path('CHANGELOG.md').read_text(encoding='utf-8')
    heading = HEADING.search(log)
    if not heading:
        raise ValueError('Missing version heading in CHANGELOG.md')
    if not Path('.git').exists():
        if os.getenv('GITHUB_ACTIONS'):
            raise ValueError('CI needs a complete checkout')
        return heading[1], 5, section(log, heading[1]), False
    refs = git('tag', '--merged', 'HEAD').splitlines()
    known = {parts(m[1]): t for t in refs if (m := TAG.fullmatch(t))}
    if BASE not in refs or git('rev-parse', '--is-shallow-repository') != 'false':
        raise ValueError('Fetch the complete history and tags (git fetch --tags)')
    latest = max(known)
    tag = known[latest]
    exact = git('rev-parse', tag + '^{commit}') == git('rev-parse', 'HEAD')
    requested = parts(heading[1])
    if exact:
        current = latest
    elif requested > latest:
        current = requested
    else:
        current = (*latest[:2], latest[2] + 1)
    version = '.'.join(map(str, current))
    # The last legacy APK was versionCode 5. First-parent distance is stable on retries.
    code = 5 + int(git('rev-list', '--first-parent', '--count', BASE + '..HEAD'))
    if not 5 <= code <= 2100000000:
        raise ValueError('Invalid Android versionCode')
    notes = section(log, version)
    if not notes:
        before = max((k for k in known if k < current), default=None)
        span = known[before] + '..HEAD' if before else 'HEAD'
        subjects = git('log', '--no-merges', '--format=%s', span, '--', 'app/src/main').splitlines()
        if not subjects:
            subjects = [git('log', '-1', '--format=%s')]
        # Treat arbitrary commit text as data, never as a shell command or HTML.
        import html
        notes = '\n'.join('- ' + html.escape(s).replace('@', '@\u200b') for s in dict.fromkeys(subjects))
    if not notes.strip() or len(notes) > 60000:
        raise ValueError('Provide a concise changelog for ' + version)
    return version, code, notes, exact


def main():
    version, code, notes, exact = resolve()
    title = '星钥 ' + version
    out = Path('build'); out.mkdir(exist_ok=True)
    (out / 'notes.md').write_text(notes + '\n', encoding='utf-8')
    (out / 'version.txt').write_text(version + '\n')
    (out / 'code.txt').write_text(str(code) + '\n')
    summary = f'## {title}\n\n{notes}\n'
    print(summary)
    if os.getenv('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as f:
            f.write(summary)
    if os.getenv('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
            print('version=' + version, 'code=' + str(code), 'already=' + str(exact).lower(), sep='\n', file=f)


if __name__ == '__main__':
    main()
