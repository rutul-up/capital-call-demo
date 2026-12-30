"""Splits a Bash tool command into its simple commands, so hooks match what runs, not text that mentions it."""
import re
import shlex
from pathlib import PurePath

WRAPPERS = {"command", "env", "exec", "nohup", "sudo", "time"}
SHELLS = {"bash", "sh", "zsh"}
OPERATORS = set("();<>|&\n")
HEREDOC = re.compile(r"(<<-?\s*(['\"]?)(\w+)\2[^\n]*\n).*?^\s*\3[ \t]*$", re.DOTALL | re.MULTILINE)


def simple_commands(text):
    """Return a list of argument lists. Raises ValueError if the text can't be parsed."""
    text = HEREDOC.sub(r"\1", text).replace("\\\n", " ")
    lexer = shlex.shlex(text, posix=True, punctuation_chars="".join(OPERATORS))
    lexer.whitespace = " \t\r"
    lexer.whitespace_split = True
    lexer.commenters = ""

    commands, current = [], []
    for token in lexer:
        if token and set(token) <= OPERATORS:
            commands.append(current)
            current = []
        else:
            current.append(token)
    commands.append(current)

    result = []
    for args in commands:
        while args and (args[0] in WRAPPERS or args[0] in "{}!" or re.match(r"\w+=", args[0])):
            args = args[1:]
        if not args:
            continue
        args = [PurePath(args[0]).name, *args[1:]]
        if args[0] in SHELLS and "-c" in args[:-1]:
            result += simple_commands(args[args.index("-c") + 1])
        else:
            result.append(args)
    return result
