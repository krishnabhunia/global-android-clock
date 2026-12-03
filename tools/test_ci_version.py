import contextlib
import json
import os
import pathlib
import runpy
import subprocess
import tempfile
import unittest
from unittest.mock import patch

import ci_version


SCRIPT = pathlib.Path(__file__).with_name('ci_version.py')


class VersionTest(unittest.TestCase):
    def check_version(self, event, tags, expected, bump='', messages='fix: resolve installer conflict\0',
                      run=10, attempt=2, module='android/app', real_git=False, tag_metadata=None, expected_code=None,
                      expect_skip=False, with_source=True):
        root = pathlib.Path.cwd() if real_git else None
        with contextlib.ExitStack() as stack:
            if root is None:
                root = pathlib.Path(stack.enter_context(tempfile.TemporaryDirectory()))
            gradle = root / module / 'build.gradle'
            badge = root / module / 'src/main/java/com/krishna/globalclock/AppVersion.kt'
            if with_source:
                badge.parent.mkdir(parents=True, exist_ok=True)
                gradle.write_text('versionCode 1; versionName "0.0.0"\n// Bengali বাংলা', encoding='utf-8')
                badge.write_text('const val NAME = "0.0.0"\nconst val RELEASE_DATE = "01-Dec-2026"\n// বাংলা', encoding='utf-8')
            (root / 'event.json').write_text(json.dumps({'number': 7}), encoding='utf-8')
            (root / 'output').write_text('', encoding='utf-8')
            env = dict(VERSION_BUMP=bump, GITHUB_EVENT_NAME=event, GITHUB_EVENT_PATH=str(root / 'event.json'),
                       GITHUB_RUN_NUMBER=str(run), GITHUB_RUN_ATTEMPT=str(attempt), GITHUB_OUTPUT=str(root / 'output'))
            stack.enter_context(contextlib.chdir(root))
            stack.enter_context(patch.dict(os.environ, env))
            if not real_git:
                stack.enter_context(patch('subprocess.run', return_value=subprocess.CompletedProcess([], 1)))
                def git_output(command, **kwargs):
                    self.assertEqual('utf-8', kwargs['encoding'])
                    if command == ['git', 'tag']:
                        return tags
                    if command[:2] == ['git', 'log']:
                        return messages
                    if command[:2] == ['git', 'show'] and command[2] in (tag_metadata or {}):
                        return tag_metadata[command[2]]
                    raise subprocess.CalledProcessError(128, command)
                mocked_git = stack.enter_context(patch('subprocess.check_output', side_effect=git_output))
            runpy.run_path(str(SCRIPT), run_name='__main__')
            if expect_skip:
                self.assertEqual('skip=true\n', (root / 'output').read_text(encoding='utf-8'))
                if with_source:
                    self.assertIn('versionCode 1; versionName "0.0.0"', gradle.read_text(encoding='utf-8'))
                    self.assertIn('NAME = "0.0.0"', badge.read_text(encoding='utf-8'))
                return []
            code = expected_code if expected_code is not None else 1000 + 100 * run + attempt
            self.assertIn(f'versionName "{expected}"', gradle.read_text(encoding='utf-8'))
            self.assertIn(f'versionCode {code};', gradle.read_text(encoding='utf-8'))
            self.assertIn(f'NAME = "{expected}"', badge.read_text(encoding='utf-8'))
            self.assertIn('বাংলা', badge.read_text(encoding='utf-8'))
            self.assertTrue((root / 'output').read_text(encoding='utf-8').startswith(f'version={expected}\ncode={code}\ndate='))
            self.assertIn('skip=false\n', (root / 'output').read_text(encoding='utf-8'))
            return mocked_git.call_args_list if not real_git else []

    def test_repository_without_android_source_is_skipped_not_failed(self):
        for event in ('pull_request', 'push', 'workflow_dispatch'):
            with self.subTest(event=event):
                self.check_version(event, '', '', expect_skip=True, with_source=False)

    def test_everything_before_the_first_release_is_version_one(self):
        # No stable tag yet: the commit types cannot move the first version.
        for messages in ('fix: small repair\0', 'feat: the whole app\0', 'feat!: breaking\0'):
            with self.subTest(messages=messages):
                self.check_version('pull_request', '', '1.0.0-beta.7.10.2', messages=messages)
                self.check_version('push', 'v1.0.0-beta.manual.3.1\n', '1.0.0', messages=messages)
        self.check_version('workflow_dispatch', '', '1.0.0-beta.manual.10.2')
        self.check_version('push', '', '1.0.0', bump='major')

    def test_unreleased_commits_since_the_latest_stable_tag_decide_the_bump(self):
        calls = self.check_version('push', 'v1.0.0\n', '1.0.1')
        self.assertEqual(['git', 'log', '--format=%B%x00', 'v1.0.0..HEAD'], calls[1].args[0])

    def test_latest_stable_excludes_betas_and_malformed_tags(self):
        self.check_version('push', 'v1.0.1\nv1.0.2\nv1.1.0-beta.7\nv9\n1.5.0\nv01.2.3\n', '1.0.3')
        self.assertEqual(((1, 10, 0), 'v1.10.0'), ci_version.latest_stable(['v1.9.0', 'v1.10.0', 'v1.2.0']))
        self.assertEqual((None, None), ci_version.latest_stable(['v1.0.0-beta.1.2.3', 'nightly']))

    def test_manual_beta_channel(self):
        self.check_version('workflow_dispatch', 'v1.23.0\n', '1.24.0-beta.manual.10.2',
                           messages='feat(updates): add daily checks\0')

    def test_override_patch_minor_and_major(self):
        for bump, expected in [('patch', '1.23.5'), ('minor', '1.24.0'), ('major', '2.0.0')]:
            with self.subTest(bump=bump):
                self.check_version('push', 'v1.23.4\n', expected, bump=bump,
                                   messages='feat!: change application storage\0')
        for tags in ('v1.23.0\n', ''):
            with self.subTest(tags=tags), self.assertRaisesRegex(ValueError, 'VERSION_BUMP'):
                self.check_version('push', tags, '', bump='invalid')

    def test_commit_classification_uses_largest_unreleased_change(self):
        cases = [
            (['fix: installer conflict', 'docs: update help'], 'patch'),
            (['fix: bug', 'feat(clocks): backup clocks'], 'minor'),
            (['cgpt-feat: add daily GitHub updates'], 'minor'),
            (['cgpt-feat!: replace storage format'], 'major'),
            (['cld-feat(updates): add update checks'], 'minor'),
            (['docs-cgpt-feat: quoted title'], 'patch'),
            (['Claude : Feature: add alarms to clocks (D2 A, GC7) — 1.1.0'], 'minor'),
            (['Claude : Fix: weather stays stale after refresh (GC9) — 1.0.1'], 'patch'),
            (['Claude : Chore: scaffold repo with docs and CI'], 'patch'),
            (['Claude : Feature!: replace the clock storage format'], 'major'),
            (['ChatGPT : Feature: add widgets'], 'minor'),
            (['Docs: mention Claude : Feature: in the guide'], 'patch'),
            (['feat!: replace storage format', 'fix: bug'], 'major'),
            (['fix(storage)!: change identifiers'], 'major'),
            (['feat: add updates\n\nBREAKING CHANGE: replace the package identity'], 'major'),
            (['chore: clean API\n\nBREAKING-CHANGE: changed persisted fields'], 'major'),
            (['docs: explain conventional commits\n\nfeat: quoted example'], 'patch'),
        ]
        for messages, bump in cases:
            with self.subTest(messages=messages):
                self.assertEqual(bump, ci_version.infer_bump(messages))

    def test_retry_and_next_run_codes_are_strictly_increasing(self):
        self.assertEqual(1101, ci_version.android_code(1, 1))
        self.assertGreater(ci_version.android_code(10, 2), ci_version.android_code(10, 1))
        self.assertGreater(ci_version.android_code(11, 1), ci_version.android_code(10, 99))
        self.check_version('pull_request', 'v1.23.0\n', '1.23.1-beta.7.10.3', attempt=3)
        for run, attempt in [(0, 1), (1, 0), (1, 100), (21_000_000, 1)]:
            with self.subTest(run=run, attempt=attempt), self.assertRaises(ValueError):
                ci_version.android_code(run, attempt)

    def test_older_run_publishing_after_newer_beta_increases_tagged_code(self):
        metadata = {
            'v1.23.0:android/app/build.gradle': 'versionCode 33; versionName "1.23.0"',
            'v1.24.0-beta.manual.40.1:android/app/build.gradle':
                'versionCode 5001; versionName "1.24.0-beta.manual.40.1"',
        }
        self.check_version('push', 'v1.23.0\nv1.24.0-beta.manual.40.1\n', '1.24.0',
                           messages='feat(updates): add daily checks\0', run=10, attempt=2,
                           tag_metadata=metadata, expected_code=5002)
        self.assertEqual(5002, ci_version.android_code(10, 2, previous=5001))
        with self.assertRaisesRegex(ValueError, 'supported limit'):
            ci_version.android_code(10, 2, previous=ci_version.MAX_VERSION_CODE)

    def test_metadata_tag_child_excludes_its_released_source_commits(self):
        # Publish historically tags a metadata-only child of main. A later main
        # commit is a sibling: tag..HEAD must not count the released feat again.
        with tempfile.TemporaryDirectory() as directory, contextlib.chdir(directory):
            def git(*args):
                return subprocess.run(['git', *args], check=True, capture_output=True, text=True, encoding='utf-8').stdout.strip()
            git('init')
            git('config', 'user.name', 'Version Test')
            git('config', 'user.email', 'version-test@example.invalid')
            pathlib.Path('source.txt').write_text('released feature', encoding='utf-8')
            git('add', 'source.txt')
            git('commit', '-m', 'feat: already released feature')
            source_commit = git('rev-parse', 'HEAD')
            pathlib.Path('metadata.txt').write_text('stable 1.23.0', encoding='utf-8')
            git('add', 'metadata.txt')
            git('commit', '-m', 'Record delivered Global Clock 1.23.0 metadata')
            git('tag', 'v1.23.0')
            git('checkout', '--detach', source_commit)
            self.check_version('push', '', '', real_git=True, expect_skip=True)
            pathlib.Path('source.txt').write_text('fixed feature', encoding='utf-8')
            git('commit', '-am', 'fix: correct existing behavior')
            self.check_version('push', '', '1.23.1', real_git=True)


if __name__ == '__main__':
    unittest.main()
