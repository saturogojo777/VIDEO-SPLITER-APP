# Final Research Report and Revised Plan

Compiled 2026-12-22. Research and planning are complete and have been revised with the user's constraints. The user approved this final plan on 2026-12-22. **M0 shell files and the local M0.5 web-flow preview now exist; no Android build, emulator run or real-device test has passed. The engine and full Android UI are not implemented.**

## Recommendation

Go ahead with a Kotlin Android app built on Google's Media3 library: **Fast** splitting with no quality loss by default, an explicit **Exact** option, and reliable offline export in the background. The first engine spike must happen before the full UI, and every Android milestone must pass on the user's Oppo A96.

The no-charge rule is part of the plan. Development/testing use only free quotas and open-source/free libraries. Google Play is not included by default because Play Console registration has a US$25 one-time fee. The default release route is a user-signed APK shared directly, which is free today, subject to checking current Android installation/developer-verification rules at release.

## What the research found

- Recurring complaints about existing apps include failed exports, cuts that land in the wrong place, and ads or watermarks. ([user problems](USER_PROBLEMS.md))
- Free, ad-supported “status splitter” apps are common; the biggest one checked has 5M+ installs. Open-source options are mostly large editors, toolkits or very young projects. ([competitors](COMPETITOR_RESEARCH.md))
- Where a new app can do better: show the real cut points before export, keep finished parts when one fails, check free space, carry no ads/watermarks, and never modify the source.
- The Oppo A96 (CPH2333) uses Snapdragon 680 hardware and is a sensible mandatory target for 1080p testing. 4K handling is not assumed until the real device is measured; the phone's installed Android/ColorOS version is still needed.

## The important Media3 limitation

The source review found that Media3's clipped sample stream stops reading at its configured end, but the Transformer/muxer path does not make that setting a final-file safety guarantee. In particular:

- Media3 issue [#3647](https://github.com/androidx/media/issues/3647) reports copied H.264/B-frame output with frames past a requested clip end.
- Audio processing can drain complete encoded frames and leave an audio tail beyond the video boundary.
- `MuxerWrapper` coordinates samples and records track timestamps, but the app's selected maximum is not an independent muxer validation rule.

Therefore the final plan does **not** say “WhatsApp will drop a 20 ms tail.” It uses a safe-at-or-before boundary for Fast, an explicit bound for Exact, and a completed-file validator over both video and audio before gallery publication. Any over-limit candidate is deleted and reported as a failed part. No part silently exceeds the selected maximum.

## What we would build

| Area | Revised plan |
|---|---|
| Version 1 | Split by duration, split into equal parts, trim, WhatsApp Status preset, batch export with numbered files ([scope](FEATURES_AND_SCOPE.md)) |
| Version 2 | Split by file size |
| Modes | Fast copy/remux versus Exact decode/re-encode, with quality, speed, resource and compatibility trade-offs shown before export |
| Engine | Media3 Transformer first, with a Media3 copy-loop fallback behind one interface; no FFmpeg ([architecture](ARCHITECTURE.md)) |
| Phones | Android 8 and newer; mandatory physical Oppo A96 gate at every Android milestone. The user's A96 is reported as Android 13; exact ColorOS version/build is still recorded at M0 |
| Privacy | Offline, no `INTERNET`, no upload, no accounts, no watermarks or ads, no paid APIs |
| Integrity | Original read-only; private temporary outputs; validate before gallery; failed/cancelled/over-limit outputs cleaned up |
| UI route | The static local web UI flow preview is built in `preview/` and awaits review; only then does the full Compose UI begin |
| Delivery | M0–M6 with free-quota CI and explicit evidence rules ([roadmap and test plan](ROADMAP_AND_TEST_PLAN.md)) |

## Non-negotiable acceptance rules

1. **Maximum means maximum.** A selected duration/Status limit applies to the actual video and audio output. Fast backs up to a safe boundary; Exact is validated. A failure is visible, never silently repaired by merging, shortening or switching mode.
2. **The source stays untouched.** The app reads the picked URI and writes new files only.
3. **No corrupt gallery files.** Work happens privately first. Android 10+ uses pending MediaStore rows; Android 8/9 uses a non-media temporary name. A failed, cancelled or over-limit candidate is removed before publication.
4. **Fast and Exact stay honest.** Fast preserves bits but has keyframe/codec limits. Exact can cut more accurately but re-encodes, may lose quality, use more resources and change codec/HDR/size. The app explains the selected and actual path.
5. **Offline and free.** No network permission or paid API; CI stops at free-quota/budget boundaries. No tests are claimed until they actually run.
6. **A96 is a gate.** Emulator, source reading and CI output can find issues, but none can replace a physical A96 session.
7. **Credentials stay out.** The release keystore/passwords remain outside the repository and logs.

## Web preview and milestone order

The planned order is: free-billing check → M0 build shell/CI → local web UI flow preview → M1 engine trial → planner/preview → background export → trim/WhatsApp → polish → release candidate. The full Android interface is not implemented before the web preview is reviewed. See the [milestone table](ROADMAP_AND_TEST_PLAN.md#milestones-and-mandatory-a96-gates).

## Free usage and distribution decision

Before M0, the user checks GitHub billing and budgets and sets a hard zero budget/stop-usage control for metered Actions use where available. The workflow uses only included free quota, small artifacts and allowed runners. If the limit blocks CI, it must stop rather than enabling billing.

Google Play registration conflicts with “do not incur charges”: Google's current signup guidance lists a US$25 one-time fee. It is therefore an optional future route, not a hidden milestone. Direct APK sharing is free today and is the default release plan; the user will verify signing and the A96 smoke test before sharing. Play testing, Data Safety and foreground-service declarations remain documented only as a later checklist.

## Know these before M1

1. **Fast cannot cut anywhere.** It cuts on safe keyframe/sample boundaries, so parts can be shorter than asked and a short extra part can appear. The preview shows this before export.
2. **Exact may be slow and lossy.** Trim optimisation may fail or be abandoned, leaving a full re-encode. Codec/HDR/bitrate changes are possible and must be reported.
3. **A clip end is not enough.** B-frames and audio tails require post-export validation; over-limit files are rejected before the gallery.
4. **The sandbox cannot build Android.** Free-quota GitHub Actions and the user's A96 provide the build/device evidence.
5. **The user's A96 software version matters.** It must be recorded at M0; 4K support is not promised.
6. **Google Play is not free under this plan.** Do not register or pay unless the user explicitly changes the no-charge decision.

## How sure I am

- **Read in source code or official pages:** Media3 clipping/muxing behaviour, Transformer modes and fallback details, Android storage/foreground-service rules, GitHub budget controls, and Play/developer-verification rules.
- **Search excerpts only:** WhatsApp's 90-second limit, some Reddit posts, some store claims, and some A96 update reports. These are labelled in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md).
- **Measured on the target phone:** nothing yet. A96 codec speed, background survival, audio tails, actual output duration, ColorOS restrictions and WhatsApp behaviour are all gates, not assumptions.

## Approval and current inputs

- The revised final plan is **approved**. Implementation has started with M0 only; the full Android UI and engine remain gated by the roadmap.
- The user reports Android 13 on the Oppo A96. The exact ColorOS version/build, free storage and model details will be recorded from Settings at the M0 device gate.
- Provisional identity for development: display name `Video Splitter`; package ID `com.saturogojo.videosplitter`. The user explicitly asked to confirm both before M0 release setup; do not publish anything or treat this identity as permanent yet.
- “Batch export” means all parts of one selected video in one run.
- Direct APK sharing remains the default while avoiding the Play registration fee; Play is a separate future decision.

## Next approval gates

1. Check GitHub billing/budget settings before manually running the workflow; no paid CI is enabled.
2. Review the static M0.5 web flow preview in `preview/`.
3. At M0, record the exact A96 ColorOS version/build and install the debug shell.
4. Confirm the final display name and package ID before any release setup or signing.
5. After the web preview review and A96 M0 gate, proceed to M1 engine trial.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) for the current state and [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md) for the evidence list.
