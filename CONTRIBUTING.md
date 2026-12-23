# Contributing

This is a private, safety-sensitive research repository for the owner's device.
Contributions should improve correctness, auditability, and safety.

## Before contributing

- Use only a device you own or are explicitly authorized to test.
- Do not request or submit third-party binaries from untrusted file-sharing sites.
- Never commit credentials, private keys, personal device identifiers, or unrelated
  personal data.
- Keep builds and processing in GitHub Actions or Codespaces. Do not add WSL or
  local-compilation requirements.

## Evidence standard

- Separate device-observed facts from static analysis, upstream claims, and guesses.
- Include exact firmware/kernel identifiers for any result.
- Record panic/reboot outcomes honestly; do not label a partial stage as root.
- For write stages, include leak/geometry gates, artifact SHA-256, and cleanup or
  reboot status.

## Pull requests

- Keep changes focused and explain the safety impact.
- Update `CHANGELOG.md` for notable verified milestones or behavior changes.
- Add new Markdown files to the categorized index in `README.md`.
- Prefer updating existing documents over appending duplicate technical notes.

## Licensing

The repository includes Apache-2.0 terms in root `LICENSE`. Adapted source files may
carry their own upstream license headers; preserve them and update `NOTICE.md` when
bringing in new material.
