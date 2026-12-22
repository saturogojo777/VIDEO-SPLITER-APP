# Project Status

Last updated: 2026-12-22

**Research and the revised planning pass are complete. The user approved [FINAL_REPORT.md](FINAL_REPORT.md) on 2026-12-22. M0 shell files and the static M0.5 web-flow preview have been started; no Android build or device test has passed.**

| Phase | Work | State |
|---|---|---|
| 0 | Inspect the repository and Google Drive | Done |
| 1 | Competitor and user-problem research | Done |
| 2 | Open-source code analysis | Done (code read, nothing run) |
| 3 | Features and Version 1 scope | Done; revised with hard bounds and integrity rules |
| 4 | Architecture and video engine | Done on paper; Media3 overrun risks documented |
| 5 | Build roadmap and test plan | Done; revised with free-budget controls, web preview and A96 gates |
| — | Final research report | Done; revised final plan approved |
| — | Android implementation | M0 shell started; engine/full UI not started |
| — | Web flow preview | Built as a static local preview; awaiting user review before full Android UI |

## Current branch and repository

- The repository (private) began with one commit containing only `README.md`. M0 project files, checks, workflow and `preview/` have now been added. The engine/full UI are not implemented.
- Working branch: `arena/ca6f7ba0-video-spliter-app`, from `main` at `ca809c8`.
- Provisional development identity: `Video Splitter` / `com.saturogojo.videosplitter`. Confirm the permanent identity before release setup or publication.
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
- Every Android milestone requires a real Oppo A96 gate; the user reports Android 13, while the exact ColorOS version/build remains to be recorded.
- Development/testing uses only free quotas; GitHub billing is checked before manually running CI.
- Batch export means all parts of one selected video in one run.
- Release signing credentials stay outside the repository.

## Research result that changed the design

Media3's clipping end is not a sufficient final-file maximum: the source review and issue [#3647](https://github.com/androidx/media/issues/3647) show a possible B-frame overrun, and the audio pipeline can leave a complete-frame tail. The implementation must plan safe boundaries and validate the closed output's video and audio tracks before gallery publication. Any failure is visible and cleaned up; there is no silent overrun.

The pinned Media3 grep found `minSdk = 29` in `demos/surface` only, not in the selected `transformer`, `common`, `exoplayer`, `muxer` or `inspector` library modules. M0 still verifies the resolved build and API-26 install.

## Mandatory gates still open

1. Check GitHub billing/budget settings and confirm no paid usage is enabled before manually running CI.
2. Review the static M0.5 web flow preview in `preview/`.
3. At the M0 device gate, record the A96's exact ColorOS version/build, free storage and model details; Android 13 is already reported.
4. Confirm the provisional display name and package ID before release setup or publication.
5. After M0/A96 and web-preview review: M1 engine trial, with an A96 gate before continuing each Android milestone.

## Evidence rule

No test is called passed unless it actually ran and its evidence is recorded. Source inspection, a planned test, an emulator result or a CI configuration is not a real-device pass. M0 source files exist, but the Android build, install and device results remain **not run**.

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

- M0 source files and the static web preview exist; no Android build, APK install or device test has run.
- Reddit, WhatsApp help and a few other pages were seen only as search excerpts.
- Store reviews and GitHub issues were sampled, not read exhaustively.
- A96 performance, ColorOS background behaviour, exact audio/video end handling and WhatsApp posting remain unmeasured until the mandatory device gates.
