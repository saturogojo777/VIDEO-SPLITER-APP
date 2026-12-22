# Project Status

Last updated: 2026-12-22

**Research and the revised planning pass are complete. No app code has been started. Waiting for explicit approval of [FINAL_REPORT.md](FINAL_REPORT.md) before implementation.**

| Phase | Work | State |
|---|---|---|
| 0 | Inspect the repository and Google Drive | Done |
| 1 | Competitor and user-problem research | Done |
| 2 | Open-source code analysis | Done (code read, nothing run) |
| 3 | Features and Version 1 scope | Done; revised with hard bounds and integrity rules |
| 4 | Architecture and video engine | Done on paper; Media3 overrun risks documented |
| 5 | Build roadmap and test plan | Done; revised with free-budget controls, web preview and A96 gates |
| — | Final research report | Done; revised final plan awaiting approval |
| — | Android implementation | Not started by instruction |

## Current branch and repository

- The repository (private) had one commit containing only `README.md`. There is no app code yet.
- Working branch: `arena/ca6f7ba0-video-spliter-app`, from `main` at `ca809c8`. Planning files are under `research/`; no implementation files have been added.
- The Android sandbox lacks Java/Android SDK, so no local Android build, emulator run or device test has been claimed.

## Settled scope

- General splitter and trimmer, not WhatsApp-only.
- Version 1: split by duration, split into equal parts, trim, WhatsApp Status preset, numbered batch export.
- Version 2: split by file size.
- Offline, no upload, no watermarks, no ads or paid APIs.
- Original source remains untouched.
- Failed, cancelled and over-limit exports must not leave corrupt gallery files.
- Fast and Exact are explicit modes with visible quality/speed/compatibility trade-offs.
- A simple web UI preview comes before the full Android interface.
- Every Android milestone requires a real Oppo A96 gate.
- Development/testing uses only free quotas; GitHub billing is checked before CI.
- Release signing credentials stay outside the repository.

## Research result that changed the design

Media3's clipping end is not a sufficient final-file maximum: the source review and issue [#3647](https://github.com/androidx/media/issues/3647) show a possible B-frame overrun, and the audio pipeline can leave a complete-frame tail. The implementation must plan safe boundaries and validate the closed output's video and audio tracks before gallery publication. Any failure is visible and cleaned up; there is no silent overrun.

The pinned Media3 grep found `minSdk = 29` in `demos/surface` only, not in the selected `transformer`, `common`, `exoplayer`, `muxer` or `inspector` library modules. M0 still verifies the resolved build and API-26 install.

## Mandatory gates still open

1. Check GitHub billing/budget settings and confirm no paid usage is enabled.
2. Receive explicit approval of the revised final plan.
3. Record the A96's installed Android and ColorOS version/build.
4. Choose app name and package ID.
5. Confirm whether batch export means all parts of one video.
6. After approval: M0 → web UI preview → M1 engine trial, with an A96 gate before continuing each Android milestone.

## Evidence rule

No test is called passed unless it actually ran and its evidence is recorded. Source inspection, a planned test, an emulator result or a CI configuration is not a real-device pass. Until implementation begins, all build and device results are **not run**.

## Files

- [FINAL_REPORT.md](FINAL_REPORT.md): recommendation, revised constraints and decisions needed.
- [FEATURES_AND_SCOPE.md](FEATURES_AND_SCOPE.md): Version 1 features, hard maximum and acceptance targets.
- [ARCHITECTURE.md](ARCHITECTURE.md): engine, clipping risks, validation, background export, storage and signing.
- [ROADMAP_AND_TEST_PLAN.md](ROADMAP_AND_TEST_PLAN.md): free-usage guardrails, milestones, A96 gates and test evidence.
- [USER_PROBLEMS.md](USER_PROBLEMS.md): what users struggle with, with evidence.
- [COMPETITOR_RESEARCH.md](COMPETITOR_RESEARCH.md): Play Store and open-source alternatives.
- [SOURCE_CODE_ANALYSIS.md](SOURCE_CODE_ANALYSIS.md): how others cut video, bugs to avoid, licensing.
- [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md): sources, commits, licences and access levels.

## Limits

- No app was built, installed or tested on a device.
- Reddit, WhatsApp help and a few other pages were seen only as search excerpts.
- Store reviews and GitHub issues were sampled, not read exhaustively.
- A96 performance, ColorOS background behaviour, exact audio/video end handling and WhatsApp posting remain unmeasured until the mandatory device gates.
