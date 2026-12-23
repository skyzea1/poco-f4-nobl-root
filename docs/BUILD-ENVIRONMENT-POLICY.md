# Build and processing environment policy

Effective 2026-12-22, at the user's explicit direction:

- **Never use WSL on this PC** for this project. This includes `wsl.exe`, any WSL
  distribution, WSL-backed Docker, and Linux commands run through WSL.
- **Do not compile, cross-build, or run heavy project processing on this PC.**
- Use **GitHub Actions** for automated builds, tests, and artifacts.
- Use **GitHub Codespaces** for interactive Linux work, toolchains, and analysis.
- Local Windows access is reserved for the explicitly device-dependent steps such as
  ADB/fastboot communication with the user's connected phone, plus editing small
  source and documentation files.
- Keep workspace data under `C:\dsh-workspace`, not in OneDrive-protected folders.
- Before any on-device run, complete the research/derivation and require a remote
  build artifact with a verified hash and fingerprint.

This policy supersedes any earlier project note that suggested local builds or WSL.
