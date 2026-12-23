# User Problems

Compiled 2026-12-22.

**Labels**
- **Recurring:** reported independently at least twice, ideally across different apps.
- **Isolated:** one report.
- **Code-only:** found by reading code; no user report found.

**Strength** reflects the evidence: GitHub issues and fetched store pages are direct; "excerpt" means only a search-result snippet was seen. All GitHub issues linked here were checked through the API on 2026-12-22. Store reviews are a tiny, self-selected sample, so this ranks problems but does not measure how common they are.

| # | Problem | Label | Strength |
|---|---|---|---|
| 1 | Export fails: crash, stuck, empty or missing file | Recurring | Strong |
| 2 | Cuts don't land where asked | Recurring | Strong |
| 3 | Ads, watermarks and paywalls | Recurring | Strong |
| 4 | Output quality or size changes | Recurring | Medium |
| 5 | Slow processing | Recurring | Medium |
| 6 | Some videos can't be opened | Recurring | Medium |
| 7 | Leaving the app kills or corrupts the export | Recurring | Medium |
| 8 | Output is hard to find | Recurring | Medium |
| 9 | Exact times are hard to set | Recurring | Medium |
| 10 | Posting parts one by one, in order | Recurring (mostly demand) | Weak |
| 11 | No progress or cancel | Isolated, plus code | Weak |
| 12 | Cluttered or fiddly screens | Recurring, mixed causes | Weak |
| 13 | Audio drifts out of sync | Recurring | Weak (excerpts only) |
| 14 | Re-trim and end-of-video quirks | Isolated | Weak |
| 15 | Running out of storage | Code-only | None from users |

## 1. Export fails — Recurring, strong

- LibreCuts: nothing saved after export ([#248](https://github.com/tharunbirla/LibreCuts/issues/248)); stuck at 0% ([#223](https://github.com/tharunbirla/LibreCuts/issues/223)); muting causes a close or stall ([#193](https://github.com/tharunbirla/LibreCuts/issues/193)); FFmpeg failures ([#183](https://github.com/tharunbirla/LibreCuts/issues/183), [#188](https://github.com/tharunbirla/LibreCuts/issues/188)); crash reports including an out-of-memory error ([#244](https://github.com/tharunbirla/LibreCuts/issues/244), [#268](https://github.com/tharunbirla/LibreCuts/issues/268)).
- open-video-editor: trim export errors ([#27](https://github.com/devhyper/open-video-editor/issues/27), [#79](https://github.com/devhyper/open-video-editor/issues/79)); empty file after trim on Android 12 ([#110](https://github.com/devhyper/open-video-editor/issues/110)); a 65-minute video gives a 0 KB file when changing resolution ([#108](https://github.com/devhyper/open-video-editor/issues/108)).
- ffshare: most of one user's videos fail ([#167](https://github.com/caydey/ffshare/issues/167)).
- Compressor: long video fails near the end ([#108](https://github.com/JoshAtticus/Compressor/issues/108)); muxer error on a OnePlus ([#106](https://github.com/JoshAtticus/Compressor/issues/106)). Both are closed.

**For us:** treat every part as its own job, keep the parts that succeeded, say why one failed, and offer retry.

## 2. Cuts don't land where asked — Recurring, strong

- 90 s parts run 1–2 s long ([Story Cutter review](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter)).
- 10 s clips show as 11 s ([Better Video Splitter review](https://play.google.com/store/apps/details?id=com.betteridea.video.split)).
- A lossless cut lost the frames before the next keyframe ([open-video-editor #91](https://github.com/devhyper/open-video-editor/issues/91)).
- A review praises one app for matching exact times "which no other app managed to do" ([approids](https://play.google.com/store/apps/details?id=com.approids.videostatus.cutter.whatsapp)).
- Excerpts: [a 6 s cut became 10 s](https://www.reddit.com/r/mkvtoolnix/comments/xdmjzz/), [about 6 s extra](https://www.reddit.com/r/ffmpeg/comments/1cy5yy3/), [cuts off by more than 1 s](https://www.reddit.com/r/androiddev/comments/99yxsw/).

**Likely cause:** copying video without re-encoding can only start cleanly on a keyframe. A tool then starts either early (extra footage) or late (missing footage). The store reviews do not say how those apps cut, so the cause there is an inference.

**For us:** show the real start and end of each part before export, and offer an exact mode.

## 3. Ads, watermarks and paywalls — Recurring, strong

- A watermark appeared after an update; the developer says to watch an ad to remove it ([psma](https://play.google.com/store/apps/details?id=com.psma.videosplitter)).
- A subscriber still sees an ad on each shared part (same listing, seen only as a search excerpt).
- Excerpts from [AppBrain](https://www.appbrain.com/app/video-splitter/com.psma.videosplitter): ads with no clear way to close them; confusion over an unwanted subscription.
- Excerpt: "Ads keep popping up" ([AppBrain, betteridea](https://www.appbrain.com/app/video-splitter-trim-videos/com.betteridea.video.split)).

**For us:** no watermark, and no ads inside the split or share flow. How the app earns money is your decision.

## 4. Quality or size changes — Recurring, medium

- Lower quality since version 5.1 ([psma](https://play.google.com/store/apps/details?id=com.psma.videosplitter)).
- Distorted after cutting, 2023 ([approids](https://play.google.com/store/apps/details?id=com.approids.videostatus.cutter.whatsapp)).
- 3.3 MB became 35 MB, and 12 MB became 65 MB ([salmahmed](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter)).
- Exports too large; wants bitrate control ([LibreCuts #230](https://github.com/tharunbirla/LibreCuts/issues/230), [#202](https://github.com/tharunbirla/LibreCuts/issues/202)).

**For us:** copy the original video whenever possible, and show the expected size when re-encoding.

## 5. Slow processing — Recurring, medium

- "Extremely slow" since an update ([psma](https://play.google.com/store/apps/details?id=com.psma.videosplitter)).
- "Too slow" ([salmahmed](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter)).
- Excerpt: a 2-hour video takes over 15 minutes ([AppBrain, betteridea](https://www.appbrain.com/app/video-splitter-trim-videos/com.betteridea.video.split)).

**For us:** lossless copy by default.

## 6. Some videos can't be opened — Recurring, medium

- "Doesn't support any video format" ([betteridea](https://play.google.com/store/apps/details?id=com.betteridea.video.split)).
- The picker shows only some galleries; screen recordings are missing ([salmahmed](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter)).
- Error on `.mkv` ([losslesscut-android #152](https://github.com/tazztone/losslesscut-android/issues/152)).
- Vertical or H.265 videos crash or are rejected by two FOSS tools ([F-Droid weekly](https://f-droid.org/en/2024/01/25/twif.html), excerpt).

**For us:** offer both the photo picker and the file picker, and check codec support on import with a clear message.

## 7. Leaving the app kills or corrupts the export — Recurring, medium

- Compression killed in the background or with the screen off ([Compressor #99](https://github.com/JoshAtticus/Compressor/issues/99), closed).
- Backgrounding corrupts the output ([ffshare #162](https://github.com/caydey/ffshare/issues/162)).

**For us:** run exports in a foreground service with a notification, and clean up partial files.

## 8. Output is hard to find — Recurring, medium

- Trimmed video doesn't appear in the gallery on an OPPO Find X9 ([StreamClip #5](https://github.com/pisces312/StreamClip/issues/5)).
- Can't find the output; wants it saved locally ([ffshare #140](https://github.com/caydey/ffshare/issues/140)).
- Unclear how to save a trim ([open-video-editor #109](https://github.com/devhyper/open-video-editor/issues/109)).

**For us:** save to a named gallery folder, say where, and put Open and Share on the result screen.

## 9. Exact times are hard to set — Recurring, medium

- Wants to type custom seconds ([Story Cutter](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter)).
- Wants a 60 s option the custom control didn't give ([approids](https://play.google.com/store/apps/details?id=com.approids.videostatus.cutter.whatsapp)).
- Wants tenth-of-a-second trimming ([LibreCuts #195](https://github.com/tharunbirla/LibreCuts/issues/195)).
- Wants previous/next keyframe buttons ([open-video-editor #103](https://github.com/devhyper/open-video-editor/issues/103)).

**For us:** typed time entry, small nudge buttons and keyframe jumps.

## 10. Posting parts in order — Recurring, mostly demand, weak

- Has to share parts one by one ([salmahmed review](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter)).
- Several apps advertise ordered posting or reminders (technicles, approids, StatusCut, StatusSplitter), which suggests demand.
- Context: WhatsApp cuts a Status video to its first 90 seconds ([WhatsApp help](https://faq.whatsapp.com/896930805262380), excerpt).

**For us:** numbered parts, "share next part", and a posted marker.

## 11. No progress or cancel — Isolated, plus code, weak

- Can't tell when splitting is done, or stop it ([salmahmed](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter)).
- Code: StreamClip's trim screen has no percentage or cancel; open-video-editor's lossless path reports a fixed 50%.

## 12. Cluttered or fiddly screens — Recurring, mixed causes, weak

- Lost its simplicity after an update ([psma](https://play.google.com/store/apps/details?id=com.psma.videosplitter)).
- Trim controls vanish and are easy to mis-tap ([open-video-editor #90](https://github.com/devhyper/open-video-editor/issues/90)).
- Unusable at the largest font size ([Compressor #111](https://github.com/JoshAtticus/Compressor/issues/111), closed).
- Excerpt: weak open-source editors and laggy timelines ([r/Android](https://www.reddit.com/r/Android/comments/1s97dij/)).

## 13. Audio out of sync — Recurring, weak

- Excerpts: drift with variable-frame-rate recordings ([r/letsplay](https://www.reddit.com/r/letsplay/comments/8xwwoz/)); "audio is not sync in some player" ([AppBrain, betteridea](https://www.appbrain.com/app/video-splitter-trim-videos/com.betteridea.video.split)).

**For us:** include variable-frame-rate clips in testing.

## 14. Isolated

- Trimming a second time applies to the original, not the trimmed result ([open-video-editor #93](https://github.com/devhyper/open-video-editor/issues/93)).
- Can't select the very end of a video ([video-transcoder #163](https://github.com/brarcher/video-transcoder/issues/163)).

## 15. Running out of storage — Code-only

- None of StreamClip, losslesscut-android, Michaeldcs, StatusCut, simplestCUT, open-video-editor, LibreCuts or Compressor showed a free-space check (searched for the usual Android APIs).
- Related but weak: a report of large batches losing outputs to cache cleanup ([ffshare #169](https://github.com/caydey/ffshare/issues/169)) is AI-written and unverified.

**For us:** estimate the output size and check space before starting.
