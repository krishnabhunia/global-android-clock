"""Allocate a semantic version from unreleased commits and synchronize Android metadata."""
import datetime
import json
import os
import pathlib
import re
import subprocess


MAX_VERSION_CODE = 2_100_000_000
MODULE = 'android/app'
BADGE = 'src/main/java/com/krishna/globalclock/AppVersion.kt'


FIRST_VERSION = '1.0.0'


def latest_stable(tags):
    """Newest stable x.y.z tag as ((x, y, z), tag); (None, None) before the first release."""
    stable = []
    for tag in tags:
        match = re.fullmatch(r'v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)', tag)
        if match:
            stable.append((tuple(int(part) for part in match.groups()), tag))
    return max(stable, default=(None, None), key=lambda entry: entry[0])


def infer_bump(messages):
    """Conventional Commit subjects/footers decide the largest release bump."""
    feature = False
    for message in messages:
        lines = message.strip().splitlines()
        subject = lines[0] if lines else ''
        # Required assistant PR titles remain meaningful when GitHub uses them
        # verbatim for a squash-merge commit subject.
        subject = re.sub(r'^(?:cgpt-|cld-)', '', subject)
        # PR titles such as "Claude : Feature: add alarms (D2) — 1.1.0" use the
        # full type word; a squash merge makes that title the commit subject.
        subject = re.sub(r'^(?:Claude|ChatGPT)\s*:\s*', '', subject)
        if (re.match(r'^[A-Za-z][A-Za-z0-9_-]*(?:\([^)]+\))?!:', subject)
                or re.search(r'(?m)^BREAKING[ -]CHANGE:\s*\S', message)):
            return 'major'
        feature |= bool(re.match(r'^feat(?:ure)?(?:\([^)]+\))?:', subject, re.IGNORECASE))
    return 'minor' if feature else 'patch'


def allocate_version(base, bump):
    major, minor, patch = base
    if bump == 'major':
        major, minor, patch = major + 1, 0, 0
    elif bump == 'minor':
        minor, patch = minor + 1, 0
    elif bump == 'patch':
        patch += 1
    else:
        raise ValueError('VERSION_BUMP must be patch, minor, or major when set')
    return f'{major}.{minor}.{patch}'


def highest_tagged_code(tags):
    """Published beta/stable tags record the versionCode of the delivered APK."""
    highest = 0
    for tag in tags:
        if not re.fullmatch(r'v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-beta\.[0-9A-Za-z.-]+)?', tag):
            continue
        try:
            text = subprocess.check_output(['git', 'show', f'{tag}:{MODULE}/build.gradle'],
                                           text=True, encoding='utf-8', stderr=subprocess.DEVNULL)
        except subprocess.CalledProcessError:
            # A tag without Android source records no delivered APK.
            continue
        match = re.search(r'\bversionCode\s+(\d+)', text)
        if match:
            code = int(match.group(1))
            if not 1 <= code <= MAX_VERSION_CODE:
                raise ValueError(f'Invalid Android versionCode recorded in {tag}')
            highest = max(highest, code)
    return highest


def android_code(run, attempt, previous=0):
    # A retry is a newer beta too, so leave 99 attempts per run.
    if run < 1 or not 1 <= attempt <= 99:
        raise ValueError('GitHub run number must be positive and run attempt must be 1..99')
    # Publishing workflows are serialized and fetch tags before allocation.
    # A queued older run must still update a newer beta that published first.
    code = max(1000 + 100 * run + attempt, previous + 1)
    if code > MAX_VERSION_CODE:
        raise ValueError('Allocated Android versionCode exceeds the supported limit')
    return code


def android_module():
    """The Android module, or None while the repository has no Android source."""
    module = pathlib.Path(MODULE)
    return module if (module / 'build.gradle').is_file() else None


def replace_once(text, pattern, replacement, label):
    result, count = re.subn(pattern, replacement, text)
    if count != 1:
        raise ValueError(f'Expected exactly one {label} declaration, found {count}')
    return result


def head_is_already_released(tag):
    result = subprocess.run(['git', 'merge-base', '--is-ancestor', 'HEAD', tag],
                            capture_output=True, text=True, encoding='utf-8')
    if result.returncode not in (0, 1):
        raise ValueError(f'Could not compare the main source with released tag {tag}')
    return result.returncode == 0


def skip(reason):
    with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as output:
        output.write('skip=true\n')
    print('Skipping: ' + reason)


def main():
    module = android_module()
    if module is None:
        # Platforms without source are skipped, not failed.
        return skip(f'no Android source at {MODULE}; nothing to build.')
    tags = subprocess.check_output(['git', 'tag'], text=True, encoding='utf-8').splitlines()
    base, tag = latest_stable(tags)
    event_name = os.environ['GITHUB_EVENT_NAME']
    if event_name == 'push' and tag and head_is_already_released(tag):
        # GitHub's concurrency queue has no ordering guarantee. Do not package
        # an older main source as a new release after a newer push publishes.
        return skip(f'this main source was already delivered by {tag}.')
    bump = os.environ.get('VERSION_BUMP', '').strip().lower()
    if bump not in ('', 'patch', 'minor', 'major'):
        raise ValueError('VERSION_BUMP must be patch, minor, or major when set')
    if tag is None:
        # Nothing is released yet: every build belongs to the first version.
        bump, version = 'first', FIRST_VERSION
    else:
        if not bump:
            # This also excludes the released source when its tag points to a
            # metadata-only child commit that was never pushed back to main.
            messages = subprocess.check_output(['git', 'log', '--format=%B%x00', f'{tag}..HEAD'],
                                              text=True, encoding='utf-8').split('\0')
            bump = infer_bump(messages)
        version = allocate_version(base, bump)
    run, attempt = int(os.environ['GITHUB_RUN_NUMBER']), int(os.environ['GITHUB_RUN_ATTEMPT'])
    code = android_code(run, attempt, highest_tagged_code(tags))
    if event_name == 'pull_request':
        event = json.loads(pathlib.Path(os.environ['GITHUB_EVENT_PATH']).read_text(encoding='utf-8'))
        version += f'-beta.{int(event["number"])}.{run}.{attempt}'
    elif event_name == 'workflow_dispatch':
        version += f'-beta.manual.{run}.{attempt}'
    elif event_name != 'push':
        raise ValueError(f'Unsupported version allocation event: {event_name}')

    gradle = module / 'build.gradle'
    gradle_text = replace_once(gradle.read_text(encoding='utf-8'),
                              r'versionCode \d+; versionName "[^"]+"',
                              f'versionCode {code}; versionName "{version}"', 'Android version')
    badge = module / BADGE
    badge_text = replace_once(badge.read_text(encoding='utf-8'), r'const val NAME = "[^"]+"',
                             f'const val NAME = "{version}"', 'AppVersion.NAME')
    today = datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=5, minutes=30))).strftime('%d-%b-%Y')
    badge_text = replace_once(badge_text, r'const val RELEASE_DATE = "[^"]+"',
                             f'const val RELEASE_DATE = "{today}"', 'AppVersion.RELEASE_DATE')
    gradle.write_text(gradle_text, encoding='utf-8')
    badge.write_text(badge_text, encoding='utf-8')
    with open(os.environ['GITHUB_OUTPUT'], 'a', encoding='utf-8') as output:
        output.write(f'version={version}\ncode={code}\ndate={today}\nbump={bump}\nskip=false\n')
    print(f'Global Clock {version}, Android code {code} ({bump} update)')


if __name__ == '__main__':
    main()
