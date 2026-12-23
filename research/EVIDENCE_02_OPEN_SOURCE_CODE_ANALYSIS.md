# Evidence 02 — Open-source code analysis

Compiled 2026-12-22. Nine repositories were cloned into `/home/user/research-sources/uiux/`. The commits below are the commits present in those checkouts when inspected. Source reading was targeted; no Android project was built or run. This document is product and architecture evidence, not legal advice.

## Repository inventory

| Repository | Checkout commit | License in repository | Evidence level | Relevance |
|---|---|---|---|---|
| [DeveloperSarim/StatusCut](https://github.com/DeveloperSarim/StatusCut) | `b3345774c4fc989fb7824ed435fedd56c2d60582` | MIT | Targeted source read | Closest product shape: focused WhatsApp/status splitter |
| [tazztone/losslesscut-android](https://github.com/tazztone/losslesscut-android) | `d16dcb73a734554438b0ff8625aa0dd5e106fb51` | Apache-2.0 | Targeted source read and issue references | Timeline, keyframes, lossless editing and export states |
| [devhyper/open-video-editor](https://github.com/devhyper/open-video-editor) | `8433439dc2cfbb8946155c86a808a0587a6c2d6f` | GPL-3.0 | Targeted source read and issue references | Compose editor, range controls and export dialog |
| [SysAdminDoc/ClearCut](https://github.com/SysAdminDoc/ClearCut) | `b9e6430daba1fb781dc7bb9a1c532a78b63228dd` | MIT | Targeted source read | Adaptive Compose editor, accessibility and export testing |
| [zaitxcode/opencut](https://github.com/zaitxcode/opencut) | `89af7e7edeeebe432769064957f3d1a9deadcbb4` | MIT | Targeted source read | Home/editor/timeline/export navigation patterns |
| [tharunbirla/LibreCuts](https://github.com/tharunbirla/LibreCuts) | `a510390371fae96f0b44b833c941213bba8f3570` | MIT; linked FFmpeg build has separate licensing implications | Inventory plus targeted component inspection | Background export, timeline and output handling |
| [pisces312/StreamClip](https://github.com/pisces312/StreamClip) | `c02ae80bfb4aed0c9dc0450eea9bd870020ba9ca` | Apache-2.0; GPL build flavour is separate | Inventory and targeted trim/progress inspection | Simple trim, typed times and task/progress plumbing |
| [AndroidDeveloperLB/VideoTrimmer](https://github.com/AndroidDeveloperLB/VideoTrimmer) | `c15f1be0a1f9c7692318a1e78ce7680e2ae3bb65` | MIT | Inventory and sample/library inspection | Older trim interaction and range-seek-bar patterns |
| [brarcher/video-transcoder](https://github.com/brarcher/video-transcoder) | `f37bc013662c6075550674dc450129acf317f96d` | GPL-3.0 | Inventory and licensing inspection | Supporting reference for transcoding and issue history; not a code source for the planned app |

The checkout is the reproducibility boundary. Upstream repositories can change after this snapshot.

## Source-level findings

### StatusCut — the closest narrow-product reference

Observed in `app/src/main/java/app/statuscut/StatusCutScreen.kt`, `Components.kt`, `StatusViewModel.kt`, `SplitService.kt` and `VideoProcessor.kt`:

- A small screen state machine separates home, statuses/recent, editor, result, viewer and settings.
- The home surface puts the pick-video action, a running cut card and recent outputs in one vertical flow.
- The editor combines a real preview/player with clip-length pills, predicted part count and one primary cut action.
- `AnimatedContent`, `AnimatedVisibility` and `animateItem` are used for screen/state/list changes rather than permanent decorative movement.
- The result surface supports share-all, per-part share and posted markers. The share implementation sends ordered `ACTION_SEND` / `ACTION_SEND_MULTIPLE` video URIs and can target installed WhatsApp variants.
- `SplitService` keeps work at foreground priority, exposes notification progress and cancel, and removes the whole temporary split directory on cancellation or failure.
- `VideoProcessor` uses Media3 Transformer clipping/progress and attempts trim optimisation for an original-quality fast path, with a re-encode fallback.
- `Components.kt` centralises spacing, dark surfaces, selectable pills, error banners, labelled icon buttons and roughly 48dp interactive controls.

Useful product lesson: the result/share state is designed as deliberately as the split action. Risk to avoid: the inspected failure path deletes every generated part on one later error; the planned app should keep successfully validated parts when safe.

### LosslessCut Android — serious timeline affordances

Observed in `CustomVideoSeeker.kt`, `SeekerTouchHandler.kt`, `SeekerAccessibilityHelper.kt`, `EditorFragment.kt`, `PlaybackProgressTicker.kt`, `LoadingOverlay.kt` and `ExportSuccessScreen.kt`:

- The custom seeker renders keyframe markers and supports touch interaction, pinch/zoom and keyframe-aware snapping.
- A custom accessibility helper exposes virtual playhead/handle nodes with descriptions and scroll-forward/back actions; this is stronger than a raw pointer canvas with no semantics.
- Playback progress is updated separately from export state, avoiding a timeline that only moves when the user drags it.
- Export loading has determinate/indeterminate states, a confirmation step for cancel and polite progress descriptions; the success surface supports share/open actions for one or several outputs.
- The interaction model is explicitly non-destructive: edits describe segments rather than mutating the original file.

Useful product lesson: a custom timeline can be precise and accessible, but it has a substantial testing and semantics cost. Version 1 should prefer Material sliders and explicit time fields unless a custom timeline is proven necessary.

### Open Video Editor — Compose editor controls

Observed in `VideoEditorScreen.kt` and its main screen:

- Material 3 top-level navigation, a video preview and playback controls establish a clear editor frame.
- `RangeSlider` and `Slider` are used for range and point adjustments; small frame decrement/increment controls complement dragging.
- Filter/layer choices use modal bottom sheets, and export is a dialog with settings, progress, cancel and error states.
- The repository is GPL-3.0 and has a broad editor scope; its interaction ideas are references only unless the final app adopts a compatible license and performs a proper compliance review.

Useful product lesson: a range control should have a second precise input path and visible current values. Avoid inheriting its broad editor scope or GPL code.

### ClearCut — adaptive, semantic and performance-heavy editor

Observed in `MainActivity.kt`, `ui/editor/EditorScreen.kt`, `Timeline.kt`, `ExportProgressOverlay.kt` and `AdaptiveEditorLayoutPolicy.kt`:

- Window width/height classes choose single-, two- and three-pane arrangements rather than relying on phone/tablet labels.
- The timeline uses lazy thumbnail caching, `rememberUpdatedState` for rapidly changing callbacks, haptic feedback, custom accessibility actions and visible clip descriptions.
- The export overlay exposes a progress range, live-region description, elapsed/remaining estimates and a cancel action.
- The source contains extensive handling for gestures, adaptive panels and export interruption. That is evidence of the cost of a full editor, not a recommendation to reproduce it.

Useful product lesson: use window-size decisions, semantics and progress descriptions from the start; keep the first product far smaller.

### OpenCut — navigation and timeline concepts, wrong architecture for this brief

Observed in the app/navigation, home, editor/timeline and export sources:

- The route model separates onboarding, home, editor and export; the home screen shows recent work and an obvious add-media action.
- `TimelineView.kt` maps drag gestures to split, duplicate and delete operations; `ExportScreen.kt` reports percentage progress.
- The manifest includes `INTERNET`, and the project includes account/cloud-oriented scope. That conflicts with the approved offline/no-upload architecture.

Useful product lesson: separate setup, editing and export states. Do not copy its network/account architecture, branding or visual identity.

### Supporting references

- **LibreCuts:** `ExportService.kt` updates a foreground notification and broadcasts progress/cancel state; its large activity and timeline show how quickly a general editor becomes difficult to reason about.
- **StreamClip:** `TrimSimpleFragment.kt` provides typed time entry and preview; `Trim2Fragment.kt` uses a `RangeSlider` for live seeking; the inspected simple trim path has limited progress/cancel feedback.
- **VideoTrimmer:** the library’s `RangeSeekBarView.kt`, `TimeLineView.kt` and `TrimVideoUtils.kt` show an older range-seek interaction and background trim utility. It is a UI reference only, not a current engine choice.
- **video-transcoder:** used primarily for repository/license/issue inventory in this pass. Its GPL-3.0 status makes it unsuitable as an unreviewed code source for a differently licensed product.

## Reusable patterns versus exclusions

| Pattern | Decision for Video Splitter | Reason |
|---|---|---|
| Focused pick → preview → preset/custom split → result flow | Adopt as product structure | Matches the narrow job and reduces cognitive load |
| Numbered parts, share-all, share-next and per-part share | Adopt | Repeated market demand and StatusCut implementation evidence |
| Progress, cancel, foreground-safe processing and cleanup | Adopt, with stronger per-part retention | Reliability is a core differentiator |
| Keyframe-aware preview and explicit Fast/Exact trade-off | Adopt conceptually | Honest boundary communication matters more than a visually rich timeline |
| Material Slider/RangeSlider plus typed time fields | Adopt first | Built-in semantics and lower implementation risk |
| Full multi-track editor, filters, layers, account/cloud routes | Exclude from Version 1 | Scope and privacy conflict |
| Code copied from GPL-3.0 repositories | Exclude unless licensing is deliberately changed and reviewed | The planned product’s license/distribution decision is not a GPL adoption decision |
| Logos, project names, icons, screenshots and distinctive visual identity | Exclude | Not implied by open-source code licenses; avoid user confusion and attribution gaps |

## Architecture implication

The engine boundary should be owned by this project. Media3 Transformer is an Apache-2.0 library dependency and can provide asynchronous export, progress and cancellation, but the app must add its own planner, closed-file validation, cleanup, storage publication and error model. The UI should consume an export state model rather than call media APIs directly.

## Limits

- The source was inspected at pinned checkouts; no repository was compiled, installed or benchmarked here.
- “No free-space check found” is a targeted code-search result, not proof that no branch or dependency contains one.
- License identification is from repository metadata/LICENSE files and is not a substitute for a full dependency/license audit before distribution.
- A source pattern is not automatically a recommendation: it must still pass the A96 and hard-bound tests in the project roadmap.

## Source registry

The broader list of official Android pages, Media3 sources, issue links, repository URLs and access labels remains in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md).