import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import release


class Metadata(unittest.TestCase):
    def test_section(self):
        log = '## 1.5.0\n\n- 更新\n\n### 细节\n\n- 项目\n\n## [1.4.0](link) · 日期\n\n- 历史'
        self.assertEqual(release.section(log, '1.5.0'), '- 更新\n\n### 细节\n\n- 项目')
        self.assertEqual(release.section(log, '1.4.0'), '- 历史')
        self.assertEqual(release.section(log, '1.4.1'), '')
        with self.assertRaises(ValueError):
            release.section(log + '\n## 1.5.0\n- 重复', '1.5.0')

    def test_increment_and_retry(self):
        with tempfile.TemporaryDirectory() as path:
            old = os.getcwd()
            self.addCleanup(os.chdir, old)
            os.chdir(path)
            g = release.git
            g('init', '-q', '-b', 'main')
            g('config', 'user.name', 'Test')
            g('config', 'user.email', 'test@example.invalid')
            g('config', 'commit.gpgsign', 'false')
            g('config', 'tag.gpgSign', 'false')
            log = Path('CHANGELOG.md')
            log.write_text('## [1.4.0](url) · 2026\n- 第一版\n')
            g('add', '.')
            g('commit', '-qm', 'base')
            g('tag', 'v1.4.0')
            self.assertEqual(release.resolve(), ('1.4.0', 5, '- 第一版', True))
            src = Path('app/src/main/sample')
            src.parent.mkdir(parents=True)
            src.write_text('one')
            g('add', '.')
            g('commit', '-qm', '改进读码')
            self.assertEqual(release.resolve(), ('1.4.1', 6, '- 改进读码', False))
            g('tag', '星钥-1.4.1')
            self.assertEqual(release.resolve(), ('1.4.1', 6, '- 改进读码', True))
            src.write_text('two')
            g('commit', '-qam', '增加导入入口')
            self.assertEqual(release.resolve(), ('1.4.2', 7, '- 增加导入入口', False))
            log.write_text('## 1.5.0\n- 新版说明\n\n' + log.read_text())
            with patch.dict(os.environ, {'GITHUB_OUTPUT': 'output', 'GITHUB_STEP_SUMMARY': 'summary'}):
                release.main()
            self.assertEqual(Path('build/notes.md').read_text(), '- 新版说明\n')
            self.assertIn('version=1.5.0', Path('output').read_text())
            self.assertIn('星钥 1.5.0', Path('summary').read_text())
            os.chdir(old)


if __name__ == '__main__':
    unittest.main()
