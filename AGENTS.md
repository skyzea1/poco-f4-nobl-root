# Instructions for AI coding agents

These rules apply to the whole repository.

## Environment

- Build and process only in **GitHub Actions or GitHub Codespaces**.
- Do not use WSL or compile/run heavy toolchains on the user's PC.
- The connected phone is only an ADB test target; do not assume it is online or
  rooted. Check state before acting.

## Safety and evidence

- Target only the exact firmware/kernel profile in `ghostlock/munch_stamp/README.md`.
- Never copy offsets, stack depths, or binaries from another kernel hash.
- Read-only leak probes must pass before any write stage.
- Verify remote artifact SHA-256 locally, push over ADB, sync, and verify the
  on-device hash before execution. Post-panic `/data/local/tmp` files can be corrupt.
- Use a fresh boot and distinct fake-lock regions for multi-stage writes.
- Do not claim root from a partial stage; require direct device evidence such as
  uid/euid 0, capabilities, and a successful root child.
- Avoid blind retries after an unexplained panic. Preserve logs and markers.

## Documentation

- Keep `README.md` short and high-level.
- Put technical detail in `ghostlock/munch_stamp/README.md` or `docs/`.
- Register every new Markdown file in the README documentation index.
- Update `CHANGELOG.md` for notable verified milestones.

## Licensing and privacy

- Preserve upstream license headers and attribution in adapted files.
- Never commit credentials, signing keys, personal data, or untrusted third-party
  payload archives.

## External model review

- Before asking Codex or another research model, load the user-created DSH skill
  `clear-systems-question-framing` from
  `C:\Users\athif\.dsh\skills\clear-systems-question-framing\SKILL.md`.
- Start a fresh ephemeral Codex thread for each independent question; never resume
  a prior thread for a new question.
- Record model, prompt, refusal, or code-specific findings in `docs/AI-REVIEW-LOG.md`.
- Never treat a generic answer or a refusal as validation of the code.
