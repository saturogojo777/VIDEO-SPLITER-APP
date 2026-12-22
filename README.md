# Video Splitter

Offline Android video splitter and trimmer plan, now at the approved M0/M0.5 starting point.

## Current status

- The revised plan is approved; see [`research/FINAL_REPORT.md`](research/FINAL_REPORT.md).
- M0 shell files and a manual-only CI workflow have been added.
- The local web flow preview is in [`preview/`](preview/README.md).
- No video processing, Android picker, full Compose UI, release signing or device test is claimed yet.
- The physical Oppo A96 is the mandatory device gate. Android 13 is recorded from the user; the exact ColorOS version/build must still be recorded at M0.
- Display name `Video Splitter` and package ID `com.saturogojo.videosplitter` are **provisional**. Confirm both before M0 release setup; nothing is published by this repository.

## Free-usage guardrail

Before manually running the GitHub Actions workflow, check GitHub billing and budgets and ensure the hard-stop/no-charge settings from [`research/ROADMAP_AND_TEST_PLAN.md`](research/ROADMAP_AND_TEST_PLAN.md) are in place. The workflow is intentionally `workflow_dispatch`-only so a push cannot start paid or metered work unexpectedly.

## Local web preview

The preview uses only static files and does not upload or process a video. From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Then open `http://localhost:4173` locally. In Arena, use the live preview started for this project instead of putting `localhost` into browser-facing app code.

## Android build

The sandbox does not include Java, the Android SDK or Maven access, so Android builds are designed for a free-quota, manual GitHub Actions run after the billing check. Release credentials never belong in this repository.
