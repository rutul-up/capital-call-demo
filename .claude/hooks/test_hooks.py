#!/usr/bin/env python3
"""Tests for the hooks. Each one runs the real script in a throwaway repo, with a stub mvnw."""
import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

HOOKS = Path(__file__).resolve().parent
ALLOW, BLOCK = 0, 2


class HookTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.repo = Path(tmp.name)
        self.git("init", "-q", "-b", "main")
        self.git("-c", "user.name=t", "-c", "user.email=t@example.com",
                 "commit", "-q", "--allow-empty", "-m", "init")
        self.git("branch", "feature")

    def git(self, *args):
        subprocess.run(["git", *args], cwd=self.repo, check=True, capture_output=True)

    def run_hook(self, script, payload):
        payload = payload if isinstance(payload, str) else json.dumps({"cwd": str(self.repo), **payload})
        return subprocess.run(["python3", str(HOOKS / script)], input=payload, text=True, capture_output=True,
                              env={**os.environ, "CLAUDE_PROJECT_DIR": str(self.repo)})

    def check(self, script, expected, command):
        result = self.run_hook(script, {"tool_name": "Bash", "tool_input": {"command": command}})
        self.assertEqual(expected, result.returncode, f"{command!r}\n{result.stderr}")
        return result


class BlockPushToMainTest(HookTest):
    SCRIPT = "block_push_to_main.py"

    def check_all(self, branch, expected, commands):
        self.git("checkout", "-q", branch)
        for command in commands:
            with self.subTest(command=command, branch=branch):
                self.check(self.SCRIPT, expected, command)

    def test_blocks_pushes_that_name_main(self):
        self.check_all("feature", BLOCK, [
            "git push origin main",
            "git push origin HEAD:main",
            "git push --force origin +feature:refs/heads/main",
            "git push origin --delete main",
            "git push origin feature main",
            "git push --all origin",
            "git push --mirror",
            "git -C . push origin main",
            "GIT_TERMINAL_PROMPT=0 git push origin main",
            "git add . && git commit -m 'x' && git push origin main",
            "git status\ngit push origin main",
            "bash -c 'git push origin main'",
            "git switch main && git push",
        ])

    def test_blocks_implicit_pushes_while_on_main(self):
        self.check_all("main", BLOCK, ["git push", "git push origin", "git push -u origin HEAD"])

    def test_blocks_destination_it_cannot_read(self):
        self.check_all("feature", BLOCK, ['git push origin "$BRANCH"'])

    def test_allows_pushes_to_other_branches(self):
        self.check_all("feature", ALLOW, [
            "git push",
            "git push -u origin feature",
            "git push origin HEAD",
            "git push origin main:feature",
            "git push origin maintenance",
        ])
        self.check_all("main", ALLOW, ["git switch -c new && git push -u origin HEAD"])

    def test_allows_commands_that_only_mention_a_push(self):
        self.check_all("main", ALLOW, [
            "git commit -m 'never git push origin main'",
            "git commit -F - <<'EOF'\ndon't git push origin main\nEOF",
            "git pull origin main",
            "ls",
        ])

    def test_blocks_github_mcp_writes_to_main_only(self):
        for branch, expected in (("main", BLOCK), ("feature", ALLOW)):
            with self.subTest(branch=branch):
                result = self.run_hook(self.SCRIPT, {"tool_name": "mcp__github__push_files",
                                                     "tool_input": {"branch": branch}})
                self.assertEqual(expected, result.returncode, result.stderr)

    def test_blocks_when_input_is_unreadable(self):
        self.assertEqual(BLOCK, self.run_hook(self.SCRIPT, "not json").returncode)


class VerifyBeforePrTest(HookTest):
    SCRIPT = "verify_before_pr.py"

    def stub_mvnw(self, exit_code):
        mvnw = self.repo / "mvnw"
        mvnw.write_text(f'#!/bin/sh\necho "$@" > ran\necho "stub build output"\nexit {exit_code}\n')
        mvnw.chmod(0o755)

    def ran(self):
        path = self.repo / "ran"
        return path.read_text() if path.exists() else ""

    def test_blocks_pr_and_shows_output_when_verify_fails(self):
        self.stub_mvnw(1)
        result = self.check(self.SCRIPT, BLOCK, "git status && gh pr create --fill")
        self.assertIn("stub build output", result.stderr)
        self.assertIn("verify", self.ran())

    def test_allows_pr_when_verify_passes(self):
        self.stub_mvnw(0)
        self.check(self.SCRIPT, ALLOW, "gh pr create --fill")
        self.assertIn("verify", self.ran())

    def test_ignores_other_commands(self):
        self.stub_mvnw(1)
        for command in ("gh pr view", "gh pr list", "echo 'gh pr create'"):
            self.check(self.SCRIPT, ALLOW, command)
        self.assertEqual("", self.ran())

    def test_blocks_when_verify_cannot_run(self):
        self.check(self.SCRIPT, BLOCK, "gh pr create --fill")


if __name__ == "__main__":
    unittest.main()
