#!/usr/bin/env python3
"""PreToolUse hook: runs ./mvnw verify before `gh pr create`. Exit code 2 blocks the command."""
import json
import os
import subprocess
import sys

from shell_commands import simple_commands

TIMEOUT_SECONDS = 540  # below the hook timeout in settings.json, so a slow build blocks the PR
OUTPUT_LINES = 40


def block(reason):
    print(f"BLOCKED: {reason} Fix the build, then open the PR.", file=sys.stderr)
    sys.exit(2)


def main():
    payload = json.load(sys.stdin)
    command = payload["tool_input"]["command"]
    if "gh" not in command or not any(c[:3] == ["gh", "pr", "create"] for c in simple_commands(command)):
        return

    top = subprocess.run(["git", "rev-parse", "--show-toplevel"], cwd=payload.get("cwd"),
                         text=True, capture_output=True).stdout.strip()
    build = subprocess.run(["./mvnw", "-B", "-ntp", "verify"], cwd=top or os.environ["CLAUDE_PROJECT_DIR"],
                           text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=TIMEOUT_SECONDS)
    if build.returncode != 0:
        lines = [line for line in build.stdout.splitlines()
                 if "[ERROR]" in line or "Tests run:" in line] or build.stdout.splitlines()
        print("\n".join(lines[:OUTPUT_LINES]), file=sys.stderr)
        block("./mvnw verify failed.")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:  # any other exit code would let the command through
        block(f"./mvnw verify could not run ({error!r}).")
