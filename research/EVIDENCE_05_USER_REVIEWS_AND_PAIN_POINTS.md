# Evidence 05 — User reviews and pain points

Compiled 2026-12-22. This is a qualitative evidence log, not a statistically representative survey. Store reviews are a small visible sample; GitHub issues describe people who chose to report a problem; search-result excerpts were kept separate from directly fetched pages.

## Evidence strength

- **Strong:** a directly fetched store review/developer reply or a directly read GitHub issue.
- **Medium:** several direct reports across products, but small samples or mixed causes.
- **Weak:** search excerpt, isolated report or demand inferred from repeated product features.
- **Inference:** a design/technical explanation that was not directly stated by the reviewer.

## Ranked pain points

| Priority | Pain point | Evidence | Product consequence |
|---|---|---|---|
| P0 | Export fails, stalls, crashes, creates empty output or disappears | LibreCuts issues [#248](https://github.com/tharunbirla/LibreCuts/issues/248), [#223](https://github.com/tharunbirla/LibreCuts/issues/223), [#244](https://github.com/tharunbirla/LibreCuts/issues/244); Open Video Editor [#27](https://github.com/devhyper/open-video-editor/issues/27), [#110](https://github.com/devhyper/open-video-editor/issues/110); Compressor [#108](https://github.com/JoshAtticus/Compressor/issues/108) | Treat each part as a job; preserve validated earlier parts; show cause, retry and cleanup |
| P0 | Cut boundaries do not match the requested time | Story Cutter review reports 90 s parts 1–2 s long; Better Video Splitter review reports 10 s clips displayed as 11 s; Tushar review reports 6:55/6:57 for 6:56, a start skipping about 10 s and endings about 2 s early | Show predicted actual boundaries; make Fast versus Exact explicit; validate both output tracks |
| P0 | Ads, watermarks or monetization change the promised experience | PSMA listing says “never” watermark while a visible review says watermark appeared after an update and the developer says an ad can remove it; similar ad/IAP language appears on specialist listings | Make no ads/no watermark a testable product promise; do not gate a valid output behind a surprise unlock |
| P1 | Output quality or file size changes unexpectedly | PSMA review reports lower quality after an update; Approids review reports distortion; a split-status review reports much larger outputs; LibreCuts issues [#230](https://github.com/tharunbirla/LibreCuts/issues/230), [#202](https://github.com/tharunbirla/LibreCuts/issues/202) discuss size/bitrate | Prefer copy/remux when safe; label re-encode, codec and expected-size trade-offs |
| P1 | Processing is too slow or heat/battery cost is unclear | PSMA review says trimming became “extremely slow”; related store reports and issue discussions describe long jobs | Use Fast by default where safe; show mode, progress, elapsed time and cancellation; measure on A96 |
| P1 | Some valid media cannot be selected or opened | Better Video Splitter review says unsupported formats; Long Status review reports a relevant folder appearing empty; LosslessCut Android issue [#152](https://github.com/tazztone/losslesscut-android/issues/152) reports `.mkv` trouble | Use Photo Picker plus document fallback; inspect codec/container early and explain unsupported cases |
| P1 | Leaving the app or screen off kills/corrupts work | Compressor [#99](https://github.com/JoshAtticus/Compressor/issues/99); ffshare [#162](https://github.com/caydey/ffshare/issues/162) | Use a background-safe user-visible worker/service, persist state and clean partial files |
| P1 | Output is hard to find or save | StreamClip [#5](https://github.com/pisces312/StreamClip/issues/5); ffshare [#140](https://github.com/caydey/ffshare/issues/140); Open Video Editor [#109](https://github.com/devhyper/open-video-editor/issues/109) | State the final gallery/folder location; provide Open and Share on the result screen |
| P1 | Exact duration entry and precision are difficult | Story Cutter review wants typed seconds; Approids listing/review evidence points to preset/custom gaps; LibreCuts [#195](https://github.com/tharunbirla/LibreCuts/issues/195); Open Video Editor [#103](https://github.com/devhyper/open-video-editor/issues/103) | Provide typed time input, nudge controls and keyframe/boundary explanation rather than slider-only precision |
| P1 | Users need to share multiple parts in order | Long Status review says sharing was one at a time; multiple products advertise ordered posting, reminders or per-part share | Number outputs; offer Share all/next/one; show a posted marker without claiming delivery confirmation |
| P2 | No clear progress or cancel | Long Status review reports no done/stop; source inspection found simple trim paths with limited progress/cancel; this evidence is weaker than export failures | Always show current operation, progress state, cancel and cleanup outcome |
| P2 | Clutter and fiddly controls reduce simplicity | PSMA review says an update lost simplicity; Open Video Editor [#90](https://github.com/devhyper/open-video-editor/issues/90); Compressor [#111](https://github.com/JoshAtticus/Compressor/issues/111) | Keep the first flow single-purpose; use standard controls and large targets |
| P2 | Audio/video sync and VFR edge cases are hard to trust | Search excerpts mention variable-frame-rate drift and out-of-sync playback; source-level Media3 review found clipping/muxing edge cases | Validate video and audio ends; include VFR, AAC-tail and B-frame fixtures in testing; report limitations honestly |
| P2 | Storage exhaustion is not considered early | Targeted code search did not find a free-space preflight in the inspected open-source candidates; this is code-only evidence, not a user frequency claim | Estimate temporary/output space and fail before export when clearly insufficient |

## Direct review evidence, preserved as user language or close paraphrase

### Boundary trust

- A visible [Story Cutter review](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) says 90-second pieces run 1–2 seconds longer.
- A visible [Better Video Splitter review](https://play.google.com/store/apps/details?id=com.betteridea.video.split) says a requested 10-second split appears as 11 seconds.
- A visible [Video Cutter for Long Story review](https://play.google.com/store/apps/details?id=com.tushar.storysplitter) reports mixed 6:55/6:57 results for a 6:56 request, skipping at the beginning and ending early.

These are separate products and cannot prove one shared implementation cause. They do establish that users notice small time errors and treat them as a product failure.

### Trust and monetization

The [PSMA listing](https://play.google.com/store/apps/details?id=com.psma.videosplitter) presents “never” adding a watermark. A visible review says a recent update added one; the developer reply says it can be removed by watching an ad. The important UX lesson is the mismatch between a stable expectation and a changing export condition, not a claim about the developer’s intent.

### Picker/output reliability

The [Burgeon Media listing](https://play.google.com/store/apps/details?id=com.videosplitter.pro) contains a review describing a relevant folder as empty and a later update note saying blank folders were fixed. The [StreamClip issue](https://github.com/pisces312/StreamClip/issues/5) reports a trimmed video not appearing in the gallery on an OPPO device. A picker and a saved output are both part of the perceived product, not implementation details.

## Technical findings that change the UX

The Media3 source and issue review recorded in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md) found that a clipping end is not enough to certify a final file: B-frame samples or complete audio frames can create tails relative to a requested boundary. Therefore:

- the review screen must distinguish **requested** and **predicted/actual** boundaries;
- Fast must choose a safe boundary at or before the maximum, or explain that it is unavailable;
- Exact must still validate the closed output rather than trusting the requested clip end;
- an over-limit candidate must never be published to the gallery;
- errors must say what happened without blaming the user or silently changing modes.

## Design response matrix

| User need | Visible response | Engine/quality response | Evidence to collect later |
|---|---|---|---|
| “Cut where I asked” | Part list with start/end and warning | Fast safe boundary; Exact validation | Actual track ends on A96 fixtures |
| “Do not ruin my video” | Mode card and output metadata | Remux/copy where safe; disclose re-encode | Codec, bitrate, file size, frame/quality comparison |
| “Tell me it is still working” | Overall/current-part progress and notification | Persisted job state | Screen-off/app-switch/cancel evidence |
| “Do not lose earlier work” | Partial-success results and retry | Per-part outputs and cleanup | Failure injected after part N |
| “Let me share in order” | Numbered parts, Share next/all/one | Stable filenames and URI grants | Three-plus-part manual share test |
| “Do not surprise me” | No ad/watermark/upload messaging | No `INTERNET`; no hidden network path | Manifest and dependency audit |
| “Let me find the file” | Explicit gallery/folder location and Open | Pending publication after validation | MediaStore query and gallery check |

## Limitations

- Reviews are not a representative sample and review counts/install counts are page snapshots.
- Reddit and WhatsApp help evidence was available only through search excerpts because direct fetches returned 403; it is not treated as direct-page verification.
- A pain point being listed repeatedly means it is worth testing, not that its prevalence has been measured.
- No real-device test has yet measured A96 performance, background survival, audio tails, gallery behavior or WhatsApp posting.