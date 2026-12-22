# Features and Version 1 Scope

Compiled 2026-12-22. This is the **revised final plan**, not an implementation report. Nothing in this file means that a test has passed yet. P-numbers refer to the problems in [USER_PROBLEMS.md](USER_PROBLEMS.md).

## The app

A general video splitter and trimmer for Android: one video in, MP4 files out. It works offline, has no watermarks, no ads or paid APIs in Version 1, and never changes the source video.

Development and testing must stay within free usage limits. No paid service, paid runner, paid API, or charge is enabled as part of this plan. Before CI is used, the user must check the GitHub billing and budget settings described in [ROADMAP_AND_TEST_PLAN.md](ROADMAP_AND_TEST_PLAN.md).

## Version 1: your five features

| # | Feature | What you do | Rule |
|---|---|---|---|
| 1 | Split by duration | Type a maximum length in seconds or mm:ss | Every published part is no longer than that maximum; the last part holds the remainder |
| 2 | Split into equal parts | Type a number of parts (2 or more) | Parts are as equal as the selected cut mode permits; if a maximum is also shown, it is a hard bound |
| 3 | Trim | Set a start and an end | One output file; the source remains untouched |
| 4 | WhatsApp Status preset | One tap | Uses a 90 s maximum ([WhatsApp keeps only the first 90 s](https://faq.whatsapp.com/896930805262380), seen as a search excerpt); no output is published above the selected bound |
| 5 | Batch export | Tap Export once | All parts of one source video in one run, numbered in order |

I read "batch export" as all the parts of **one** video. This remains an open confirmation, not an implementation assumption that cannot be changed.

## Two cut modes (all features)

| | Fast (default) | Exact |
|---|---|---|
| How | Copies compatible encoded tracks into MP4 without re-encoding | Decodes and re-encodes as needed |
| Quality | Original bits, codec, frame quality and usually HDR preserved | Lossy in the video track; codec, bitrate, HDR handling and file size may change |
| Speed and resources | Quick, low battery/heat/storage cost | Slower, hotter and more storage/CPU intensive; depends on the A96's codecs |
| Where it can cut | Keyframe/sample boundaries only; a cut can move earlier or make a short tail | At the requested time as closely as the phone encoder allows (target: within 0.1 s) |
| Compatibility | Works only when the source tracks and MP4 muxer support copying; it does not repair an unsupported codec | Can handle more inputs by decoding, but still depends on a compatible device decoder, encoder and muxer |
| Automatic changes | Never silently becomes Exact or changes quality | The screen says when a full re-encode is being used and why |

If Fast cannot make a valid part within the requested maximum, the app explains the limitation and offers Exact. It does not silently move a cut forward, merge a tail, or switch modes. If Exact is unavailable, the export fails clearly rather than changing the requested result.

## Hard maximum rule

A selected maximum is a product invariant, not a suggestion:

- The planner uses half-open time ranges and never plans a boundary after `start + maximum`.
- Fast chooses a safe keyframe/sample boundary at or before the limit. If the next usable boundary would leave no valid part, Fast is unavailable for that part.
- Exact asks the decoder/encoder to end at the requested boundary and also applies the same bound to audio. An audio frame or encoder tail is not excused because WhatsApp might discard it.
- After export, a validator checks the actual video and audio track ends before anything is published to the gallery. A B-frame overrun, audio tail, timestamp problem or muxer quirk is a failed part, not a successful export.
- An over-limit temporary file is deleted and never exposed as an output. The app reports the failure and offers a retry in Exact or a different plan; it does not silently shorten, merge, or re-label the file.
- A small last part is expected when Fast backs a boundary up. The preview shows its real length before export.

This rule is deliberately stricter than relying on a container duration or on WhatsApp shortening a file. See the [engine details](ARCHITECTURE.md#cutting-and-the-hard-maximum) and the Media3 issue evidence in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md).

## Preview before export (added)

Before Export, the app lists every planned part with its real start, end and length, the selected mode, and any warning. The user can see:

- that Fast moved a boundary to a keyframe;
- that Exact will re-encode and may change quality or size;
- that a selected maximum is a hard bound; and
- which part will be shared next.

The full Android UI will be designed only after a simple **web UI preview** of this flow has been reviewed. The web preview is a local, low-cost interaction mockup; it is planned work, not built in this research phase and not a video-processing implementation.

## Also in Version 1 (added)

The five features work poorly without these:

| Addition | Answers |
|---|---|
| Pick a video with the system photo picker or file picker, with no broad media-library permission | P6 |
| Preview player; typed times, nudge buttons and keyframe jumps for trimming | P2, P9 |
| A clear Fast/Exact explanation and an explicit confirmation before a quality-changing export | P2, P4, P5 |
| Progress and Cancel; keeps running with the screen off or another app open | P7, P11 |
| Free-space check before starting | P15 |
| If a part fails, exceeds its bound, or is cancelled, keep valid finished parts, say why, and offer retry | P1 |
| Save to one gallery folder only after a complete validated write; never leave a corrupt gallery file | P8 |
| The original video is read-only and remains byte-for-byte unchanged | Privacy and safety invariant |
| Open and Share on the result screen; "Share next part" to WhatsApp or WhatsApp Business | P10 |
| Clear message for videos or device codecs the phone cannot handle | P6 |

## File names and folder

- `holiday_part01of07.mp4`: zero-padded so the parts sort correctly. Trim: `holiday_trim.mp4`. If a name exists, `_2` is added.
- Saved in `Movies/<app name>/` only after validation and completion.
- On Android 10+, MediaStore pending state hides a file until it is complete. On Android 8 and 9, a non-media temporary name is used and removed on every failure/cancel before the final `.mp4` is scanned.
- Pickers often show newest first, so part 7 can appear above part 1. "Share next part" avoids posting out of order.

## Done means (acceptance targets, not current results)

The following must be demonstrated with test videos that have a frame counter burned in and on the user's Oppo A96. Until the evidence exists, each item is **not run**, not passed:

- Duration and WhatsApp: no published part's video **or audio** track exceeds the selected maximum; an over-limit candidate is deleted before gallery publication.
- Fast: boundaries are never moved past a requested maximum; the preview matches the produced part; no unannounced re-encode occurs.
- Exact: every requested cut is within 0.1 s where the device can support it, with the actual output mode and codec reported.
- The source URI/file, size, modification time and content hash remain unchanged.
- Numbered files are complete, in order and visible in the intended gallery folder.
- A failed or cancelled export leaves no corrupt or half-written gallery item; already completed valid parts remain available.
- An export survives the screen going off and switching apps, subject to a clearly reported Android/Oppo termination.
- On the A96, each WhatsApp part posts without being shortened; the test records the installed Android and ColorOS versions.
- Everything works in airplane mode, with no watermark and no upload.
- The project and CI stay within free quotas and produce no charge.

## Not in Version 1

- Split by file size (Version 2, as you decided)
- Merging, compression, filters, text, speed changes, audio tools
- Several source videos in one run
- Receiving a video shared from another app (small; I can add it if you want)
- Accounts, cloud processing, ads, in-app purchases
