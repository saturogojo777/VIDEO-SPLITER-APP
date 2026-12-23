# Evidence 04 — Animation and interaction research

Compiled 2026-12-22. The recommendations below combine official Android/Material guidance with source inspection of focused and full-editor projects. Durations in the proposal are starting values for a prototype, not official Material constants and not device measurements.

## Evidence inputs

- [Material 3 motion overview](https://m3.material.io/styles/motion/overview/how-it-works): standard versus expressive spring schemes; spatial motion may move or reshape elements, while effect motion should not overshoot.
- [Material 3 applying transitions](https://m3.material.io/styles/motion/transitions/applying-transitions): keep layouts stable, use unified/simple movement, avoid jarring jumps and respect reduced-motion preferences.
- [Compose animation quick guide](https://developer.android.com/develop/ui/compose/animation/quick-guide): use `AnimatedVisibility` for removal, `animateContentSize`/`AnimatedContent` for content changes and avoid unnecessary expensive animated reads.
- [Compose animation performance](https://developer.android.com/agents/skills/jetpack-compose/jetpack-compose-performance/references/animation): prefer draw-phase `graphicsLayer` for alpha/scale/rotation, lambda offsets for movement/layout, and avoid shared transitions on offscreen list items.
- [Compose semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics), [accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) and [gesture guidance](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures): use built-in controls where possible and expose custom actions when a gesture is not otherwise reachable.
- Source patterns in StatusCut, LosslessCut Android, Open Video Editor, ClearCut and OpenCut are recorded in [EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md](EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md).

## Motion goals for a utility splitter

1. **Orient:** show what changed without moving the user’s mental model of the screen.
2. **Confirm:** make preset selection, mode choice and completion feel responsive.
3. **Preserve attention:** progress motion should communicate work, not entertain or distract.
4. **Stay reversible:** cancellation, back navigation and error recovery must not be hidden by animation.
5. **Remain accessible:** reduced motion, TalkBack, keyboard focus and low-end performance are first-class paths.

The right direction is restrained Material 3 standard motion, not a cinematic editor look.

## Recommended motion budget

| Interaction | Starting recommendation | Purpose | Failure mode to avoid |
|---|---:|---|---|
| Home ↔ setup/result navigation | 180–240 ms fade plus small spatial movement | Establish hierarchy without a hard cut | Large slides that make a short utility feel like a carousel |
| Preset/mode selection | 120–180 ms color/container change | Confirm selection immediately | Bouncy overshoot that makes a value look unstable |
| Part-count or summary change | 160–220 ms content-size/text update | Let the eye track the changed number | Reflowing the entire page while the user is still choosing |
| Optional warning/banner | 160–220 ms enter/exit | Make a new warning noticeable | Snackbars that disappear before the user can understand the boundary risk |
| Export start/finish | Short crossfade/state replacement | Move from action to progress, then results | Keeping the Export button visually active after work started |
| Progress indicator | Determinate value updates; no decorative loop | Communicate measurable work | Indeterminate shimmer or “busy” loops when the actual progress is available |
| Results list insertion | 160–220 ms item placement | Show validated parts arriving | Reordering already completed parts as late parts finish |
| Cancel/error | Immediate readable state, optional 120 ms fade | Keep control and cause visible | Waiting for a long exit animation before showing failure or cleanup |

A final duration/timing pass belongs on the Oppo A96, especially while video preview and export state updates are active.

## State transition map

### Choosing and configuration

- `Empty → Picking`: launch the system picker; no custom animated gallery is needed.
- `Picking → Inspecting`: show a stable preview placeholder, then crossfade metadata when available.
- `Inspecting → Ready`: animate only the enablement/appearance of configuration controls; do not shift the preview unexpectedly.
- `Ready → Reviewing`: keep the selected mode/preset visible while the predicted part list appears below or in the next pane.

### Export

- `Reviewing → Exporting`: replace the primary action with a progress surface and a clearly labelled Cancel action. Preserve the source title, selected mode and part count.
- `Exporting → Validating`: use a text/status change rather than a new animated screen; validation is meaningful work and should not look like a frozen export.
- `Validating → Results`: show a completion summary only after every published output passed its checks.
- `Exporting → PartialSuccess/Error`: retain the completed validated rows, mark the failed row, explain cleanup and offer Retry. Do not animate failed content away.

## Interaction recommendations

### Use standard controls first

Material `Slider`, `RangeSlider`, `Button`, `Selectable`/radio semantics, dialogs and bottom sheets already provide focus, interaction indication and much of the accessibility contract. This is preferable to a raw `pointerInput` surface for Version 1.

If a custom timeline is later justified:

- give the start and end handles distinct accessible nodes;
- expose current time and range in the label;
- add semantic increment/decrement or custom actions for small nudges;
- support keyboard, switch access and TalkBack actions in addition to drag;
- keep touch targets at least 48dp even when the visual handle is smaller;
- test overlapping handles and the video-end boundary explicitly.

### Haptics and feedback

A small selection tick or confirm feedback can help users notice a mode or preset change. Haptics must be optional and must not be the only signal. Avoid continuous haptics while scrubbing or exporting, especially on a lower-end device.

### Progress and cancellation

- Expose a semantic progress range and a concise live-region status such as “Exporting part 3 of 7, 42 percent”.
- Update progress at a readable cadence; do not animate old values slowly enough to hide actual progress.
- Cancel should be a real engine cancellation, not merely a hidden UI flag. The UI should report whether cleanup completed.
- Mirror the in-app state in the notification when the export is allowed to continue in the background.
- If a progress estimate becomes unreliable, show elapsed time and “still working” rather than a misleading ETA.

## Performance rules from source evidence

- Keep expensive thumbnail/waveform work limited to visible content; ClearCut’s lazy/cache and visibility policies are useful patterns if the product later grows a timeline.
- Use `rememberUpdatedState` or stable callbacks for pointer handlers that observe fast-changing playback state; avoid restarting gesture scopes on every progress tick.
- Use draw-phase techniques for frequently changing alpha/scale/translation where appropriate; keep layout changes intentional.
- Do not attach shared-element or complex transition work to offscreen list items.
- Avoid infinite decorative animations in the export screen. LosslessCut’s inspected loading overlay demonstrates that such effects are possible, but the narrow product should spend the frame budget on preview, progress and accessibility.
- Measure recomposition, frame pacing, memory and thermal behavior during a real A96 export before approving motion polish.

## Reduced-motion behavior

When the device requests reduced motion or when the project’s accessibility setting disables motion:

- replace spatial slides with fades or immediate state replacement;
- remove decorative pulses, sweeping waveform effects and bouncing selection indicators;
- keep progress values and state labels updating normally;
- do not remove confirmation, error or cancellation feedback;
- preserve focus order and layout stability.

## Interaction test cases

The prototype and later Compose UI should cover:

1. Select a preset, switch to custom, type a duration and return to a preset without stale summaries.
2. Drag each trim handle at normal speed and near the other handle; verify accessible labels and non-overlap rules.
3. Start export, background the app, return, cancel, confirm cleanup and retry.
4. Force a partial failure; verify completed rows remain and failed output is not published.
5. Enable large font/TalkBack/keyboard navigation; verify every primary action, progress value and boundary warning is reachable.
6. Enable reduced motion; verify no essential state depends on movement.
7. Run the flow on compact portrait, short-height landscape and a wider window.

## Conclusion

Motion should make Video Splitter feel dependable: quick selection feedback, calm state transitions, readable progress and no decorative noise during expensive work. The design should adopt standard Material motion and built-in Compose semantics first, then add custom timeline interaction only after real engine and device evidence justify it.