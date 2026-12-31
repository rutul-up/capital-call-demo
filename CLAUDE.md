# Working rules

- Work on one GitHub issue at a time, on its own branch. Never push to main.
- Write a failing test first, show it failing, and commit it before the implementation.
- Follow the test pyramid: mostly unit tests, some slice or integration tests, very few end-to-end tests.
- Use `BigDecimal` for money, never `double` or `float`. State the rounding rule in a test.
- Never delete, skip or weaken a test to make the build pass.
- Every PR links its issue, lists the acceptance criteria, and shows the test results.
- A human approves and merges every PR.

`./mvnw verify` runs the tests and fails below 80% line coverage. Hooks in `.claude/hooks` run it before
`gh pr create` and block pushes to main. Test the hooks with `python3 .claude/hooks/test_hooks.py`.

## Agent skills

### Issue tracker

Issues and specs live as GitHub issues in `rutul-up/capital-call-demo`, managed with the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

The five default labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.
