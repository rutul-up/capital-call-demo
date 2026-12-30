#!/usr/bin/env python3
"""PreToolUse hook: blocks direct pushes to main. Exit code 2 blocks the command."""
import json
import os
import subprocess
import sys

from shell_commands import simple_commands

PROTECTED = "main"
GIT_OPTIONS_WITH_VALUE = {"-C", "-c", "--git-dir", "--work-tree", "--namespace"}
PUSH_OPTIONS_WITH_VALUE = {"-o", "--push-option", "--receive-pack", "--exec", "--repo"}
PUSH_EVERYTHING = {"--all", "--branches", "--mirror"}


def block(reason):
    print(f"BLOCKED: {reason} Push a feature branch and open a PR instead.", file=sys.stderr)
    sys.exit(2)


def git(cwd, *args):
    return subprocess.run(["git", *args], cwd=cwd, text=True, capture_output=True)


def split_git(args, cwd):
    """Return (directory, subcommand, its arguments) for the arguments after `git`."""
    while args and args[0].startswith("-"):
        if args[0] == "-C" and len(args) > 1:
            cwd = os.path.join(cwd, os.path.expanduser(args[1]))
        args = args[2 if args[0] in GIT_OPTIONS_WITH_VALUE else 1:]
    return cwd, args[0] if args else "", args[1:]


def branch_after_switch(args, cwd):
    """Return the branch a checkout or switch moves to, or None if it only touches files."""
    for flag in ("-b", "-B", "-c", "-C"):
        if flag in args[:-1]:
            return args[args.index(flag) + 1]
    names = [a for a in args if not a.startswith("-")]
    if len(names) == 1 and "--" not in args:
        if names[0] == PROTECTED or git(cwd, "rev-parse", "-q", "--verify", f"refs/heads/{names[0]}").returncode == 0:
            return names[0]
    return None


def check_push(args, cwd, switched_to):
    if PUSH_EVERYTHING & set(args):
        block(f"this pushes every branch, including {PROTECTED}.")

    positional, skip = [], False
    for arg in args:
        if skip:
            skip = False
        elif arg in PUSH_OPTIONS_WITH_VALUE:
            skip = True
        elif not arg.startswith("-"):
            positional.append(arg)

    current = switched_to or git(cwd, "branch", "--show-current").stdout.strip()
    refspecs = positional[1:]
    if not refspecs:
        target = git(cwd, "rev-parse", "--abbrev-ref", "@{push}").stdout.strip()
        if current == PROTECTED or (not switched_to and target.endswith(f"/{PROTECTED}")):
            block(f"this pushes the current branch to {PROTECTED}.")

    for refspec in refspecs:
        destination = refspec.lstrip("+").split(":")[-1].removeprefix("refs/heads/")
        if destination in ("HEAD", "@"):
            destination = current
        if destination == PROTECTED:
            block(f"direct pushes to {PROTECTED} are not allowed.")
        if not destination or any(c in destination for c in "$`*"):
            block(f"can't tell whether '{refspec}' is {PROTECTED}. Write the branch name out.")


def main():
    payload = json.load(sys.stdin)
    tool_input = payload["tool_input"]
    if payload["tool_name"].startswith("mcp__github__"):
        if tool_input.get("branch", PROTECTED).removeprefix("refs/heads/") == PROTECTED:
            block(f"this commits straight to {PROTECTED} on GitHub.")
        return

    command = tool_input["command"]
    if "push" not in command:
        return
    cwd, switched_to = payload.get("cwd") or os.getcwd(), None
    for name, *args in simple_commands(command):
        if name == "cd" and args:
            cwd, switched_to = os.path.join(cwd, os.path.expanduser(args[-1])), None
        elif name == "git":
            directory, subcommand, rest = split_git(args, cwd)
            if subcommand in ("checkout", "switch"):
                switched_to = branch_after_switch(rest, directory) or switched_to
            elif subcommand == "push":
                check_push(rest, directory, switched_to)


if __name__ == "__main__":
    try:
        main()
    except Exception as error:  # any other exit code would let the command through
        block(f"the push check could not read this command ({error!r}).")
