# AI review and collaboration log

This log records external/parallel model input used during RootMyPoco work so that
claims remain attributable and refusals are not mistaken for validation.

## DSH user skill

- Skill: `clear-systems-question-framing`
- Canonical path: `C:\Users\athif\.dsh\skills\clear-systems-question-framing\SKILL.md`
- Purpose: frame legitimate low-level systems questions with environment,
  component, diagnostic artifact, and requested mechanics; use a fresh ephemeral
  Codex thread per independent question; respect refusals and fall back only to
  authorized models.
- The skill was loaded successfully by DSH and appears in the available-skill
  catalog.

## Codex CLI

- CLI: `@openai/codex` 0.179.0, logged in with ChatGPT.
- Every question used `codex exec --ephemeral --sandbox read-only` with
  `model_reasoning_effort="xhigh"`; no thread was resumed.
- `gpt-6.3-astra`: declined targeted review of the reliability code; later gave
  only general pthread/futex principles for abstract questions.
- `gpt-6.2-astra`: declined targeted review; offered only a standalone benign
  reproducer.
- `gpt-6.2-sol`: declined targeted review for the same reason.
- No Codex output was used as code-specific validation. Prompt and output logs are
  retained under the research directory outside the repository.

## DSH subagent

- `trigger-review` completed a read-only code review of the munch port and sibling
  references. Its useful findings:
  - the forged waiter remains on W's live kernel stack while W spins in userspace;
    post-stamp `printf`/fsync `mark()`/`setpriority` widen the interrupt window;
  - munch's `init_task+0x900/+0x940` fake locks are not PI fields and their runtime
    zero state is not guaranteed;
  - several staging return states were not checked before triggering;
  - the generic path does not use `run_stage()` cleanup, and T1/T2 lifecycle can
    overlap the trigger window.
- Actions taken from the review: moved priority/logging before stamping, released
  H_B immediately after the stamp signal, and added fail-closed pre-stamp/stamp
  checks. Runtime-zero audit for the alternate fake locks remains open.

## Follow-up reviews

- `cleanup-lock-review` (DSH subagent, read-only):
  - the generic fast path returned from main without `stage_cleanup()`, leaving
    W's `pi_blocked_on` pointing into its VMAP stack and H_B blocked on W's lock;
    this best explains reboot after `post-trigger`/`after-write`;
  - recommended cleanup after H_B release and before main returns/session loop;
  - flagged `g_tid_hb` publication race, missing release barriers before
    `g_w_stamped`/`g_t2_done`/`g_w_returned`, and missing fast-path `post-go`;
  - warned `init_task+0x900/+0x940` are live non-PI fields (I/O accounting etc.),
    not guaranteed zero scratch; proposed embedding fake rt_mutex in the zeroed
    prefix of the MCAST stack copy (`buf+0x20`, destination base+0x3c60), subject
    to verifying stable absolute stack destination.
- `gpt-6.3-astra` general Linux credential-lifecycle answer: `prepare_creds`,
  `commit_creds`, `put_cred`, and `group_info` all assume valid current
  credentials; there is no supported syscall ordering guaranteed to recover from
  a corrupted credential object. This supports avoiding collateral corruption
  rather than trying to repair it with `setresgid`/`setgroups`.
- `gpt-6.3-astra` general Android signing/release answer: use a dedicated
  persistent release key stored only in GitHub Actions secrets; keep debug builds
  disposable; increment `versionCode` monotonically; one-time clean install is
  required when migrating from CI debug signatures.
