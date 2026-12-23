# Source Registry

Sources behind the other research files. Compiled 2026-12-22.

**How to read "Access":**
- **code** = source files read at the pinned commit. Nothing was built or run.
- **docs** = README or project docs only.
- **issues** = GitHub issues read through the API.
- **fetched** = page text retrieved during research.
- **excerpt** = only a search-result excerpt was seen; the page itself was not retrieved.
- **search** = a search result was read; the linked page was not treated as fully reviewed.

## Code repositories

"Reuse" says what our code may take from each one. This is a working rule, not legal advice.

| Repository | License | Pinned commit (date) | Access | Reuse |
|---|---|---|---|---|
| [pisces312/StreamClip](https://github.com/pisces312/StreamClip) | Apache-2.0 (its `gpl` build flavor is GPL) | `3564660a09cb89710b38c351836639458977d619` (2026-12-21) | code, issues | Apache parts with attribution |
| [tazztone/losslesscut-android](https://github.com/tazztone/losslesscut-android) | Apache-2.0 | `7a1f769cf20378e32991e3875047da15c96f3dfb` (2026-12-21) | code, issues | With attribution |
| [Michaeldcs/video-splitter](https://github.com/Michaeldcs/video-splitter) | **None** (all rights reserved) | `d8e36fb3b0914a3618e885ffea755c0360deed3d` (2026-12-20) | code, test report | Ideas only, no code |
| [DeveloperSarim/StatusCut](https://github.com/DeveloperSarim/StatusCut) | MIT | `b3345774c4fc989fb7824ed435fedd56c2d60582` (2026-10-05) | code | With attribution |
| [zeromaster3307/simplestCUT](https://github.com/zeromaster3307/simplestCUT) | GPL-3.0 | `eaf2f6d936f34cba5e1cb8976baf4e615f2f774c` (2026-12-19) | docs, parts of code | Ideas only (unless our app is GPL) |
| [devhyper/open-video-editor](https://github.com/devhyper/open-video-editor) | GPL-3.0 | `8433439dc2cfbb8946155c86a808a0587a6c2d6f` (2026-11-15) | code, issues | Ideas only |
| [tharunbirla/LibreCuts](https://github.com/tharunbirla/LibreCuts) | MIT (but links a GPL FFmpeg build) | `a510390371fae96f0b44b833c941213bba8f3570` (2026-09-12) | code, issues | MIT files with attribution; not its FFmpeg binary |
| [JoshAtticus/Compressor](https://github.com/JoshAtticus/Compressor) | MIT | `852146a15d81f21422c754e9c593e7460fec2f82` (2026-12-18) | screenshots, manifest, issues | With attribution |
| [caydey/ffshare](https://github.com/caydey/ffshare) | GPL-3.0 | `aca691c191010cb25f6ae8df711accc644fd7024` (2026-08-10) | issues | Ideas only |
| [mifi/lossless-cut](https://github.com/mifi/lossless-cut) (desktop) | GPL-2.0 | `89a3d70d40ef6deaae8b7e72c283917b2289374e` (2026-12-16) | docs | Ideas only |
| [androidx/media](https://github.com/androidx/media) (Media3) | Apache-2.0 | `c2ad13e8f34b72c4b4bf63bfa0af811e0f129e14` (2026-12-15) | code, release notes, issues ([#3647](https://github.com/androidx/media/issues/3647), [#3357](https://github.com/androidx/media/issues/3357)) | Library dependency |
| [linkedin/LiTr](https://github.com/linkedin/LiTr) | BSD-2-Clause | `dc141118fe24959b4bb93acd3a04f2bac1163148` (2026-12-15) | metadata | Library option |
| [deepmedia/Transcoder](https://github.com/deepmedia/Transcoder) | Apache-2.0 | `a28e1eaf575181f2911f857d978e539b41625de0` (2024-11-05) | metadata | Library option (no recent updates) |
| [arthenica/ffmpeg-kit](https://github.com/arthenica/ffmpeg-kit) | LGPL-3.0, **archived** | `97760a31349439243487a99adbcde09e9dabe458` (2026-07-02) | metadata | Not recommended |
| [iknow4x/Android-Video-Trimmer](https://github.com/iknow4x/Android-Video-Trimmer) | Apache-2.0 | `32bfa94dac8229b82e19605eb8b778016e2ce760` (2024-10-23) | dependency check | UI reference only (old FFmpeg binary wrapper) |
| [letmese/StatusSplitter](https://github.com/letmese/StatusSplitter) | MIT | `5dbf16497f3110448cc051e72af02ee612b1e38e` (2026-10-21) | excerpt of README, metadata | With attribution |
| [HarishKumarKG/video_editor_android](https://github.com/HarishKumarKG/video_editor_android) | None | `ea11ad7ad904a798bb1ab0af9ce2179553c76541` (2026-12-09) | metadata | No code |
| [vanukrishnans-source/video-cut](https://github.com/vanukrishnans-source/video-cut) | None detected | not pinned | metadata | No code |

Also consulted: [brarcher/video-transcoder](https://github.com/brarcher/video-transcoder) (GPL-3.0, issues only) and [FFmpeg's LICENSE.md](https://github.com/FFmpeg/FFmpeg/blob/master/LICENSE.md).

Seen in searches but not examined: LightCompressor (archived, Apache-2.0), ffmpeg.wasm and mediabunny (web, not Android), AbsentMotion, RooMCutNext, klipp, Embeddy, bunny-media-editor, [videomator](https://github.com/michael-dev/videomator) (AGPL-3.0).

## Platform, policy and product pages

| Page | Access | Used for |
|---|---|---|
| [Media3 Transformer guide](https://developer.android.com/media/media3/transformer) | fetched | Engine capabilities |
| [MediaMuxer reference](https://developer.android.com/reference/android/media/MediaMuxer) | fetched | B-frame support by API level |
| [Android 15 foreground service types](https://developer.android.com/about/versions/15/changes/foreground-service-types) | fetched | `mediaProcessing` time limit |
| [Photo picker](https://developer.android.com/training/data-storage/shared/photo-picker) | fetched | Picking videos without permissions |
| [Android shared media storage](https://developer.android.com/training/data-storage/shared/media) | fetched | MediaStore pending/publication and media access |
| [16 KB page sizes](https://developer.android.com/guide/practices/page-sizes) | fetched | Native library requirement |
| [Play: restricted permissions and pickers](https://support.google.com/googleplay/android-developer/answer/16935362) | fetched | `READ_MEDIA_VIDEO` rule |
| [Play: All files access](https://support.google.com/googleplay/android-developer/answer/10467955) | excerpt | `MANAGE_EXTERNAL_STORAGE` rule |
| [Play: target API level](https://developer.android.com/google/play/requirements/target-sdk) | fetched | Target API 36 |
| [WhatsApp: can't create or share status](https://faq.whatsapp.com/896930805262380) | excerpt (direct fetch returned 403) | 90-second limit, formats |
| [F-Droid weekly, 2024-01-25](https://f-droid.org/en/2024/01/25/twif.html) | excerpt | Format failures in FOSS tools |
| [Android 16 behaviour changes](https://developer.android.com/about/versions/16/behavior-changes-all) | fetched (first part) | Job quotas apply alongside foreground services |
| [Standard photo picker](https://developer.android.com/training/data-storage/shared/photo-picker/standard) | fetched | Persisting read access, fallback picker |
| [Notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission) | fetched (first two parts) | Behaviour when denied |
| [Developer verification](https://developer.android.com/developer-verification) | fetched | Sharing APKs outside Play |
| [Developer verification FAQ](https://developer.android.com/developer-verification/guides/faq) | fetched | ADB/direct-install and future verification/limited distribution details |
| [Play: registration guide](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en) | fetched/search result | US$25 one-time registration fee and account requirements |
| [Play: testing for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465) | fetched (first part) | 12 testers for 14 days |
| [Play: Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) | fetched (first part) | Form and privacy policy |
| [Play: foreground service declaration](https://support.google.com/googleplay/android-developer/answer/13392821) | fetched (first part) | Description and demo video |
| [GitHub Actions billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions) | fetched (first two parts) | Included compute/storage and metered usage |
| [GitHub: setting up budgets](https://docs.github.com/en/billing/how-tos/set-up-budgets) | fetched | Hard stop versus alert-only budget behaviour |
| [GitHub: releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) | fetched | Possible APK release asset route |

## Media3 source findings used by the revised plan

At the pinned Media3 commit, the source review found:

- `ClippingMediaPeriod.ClippingSampleStream` sends EOS when a read returns a sample at or beyond `endUs`; it does not act as a final-file duration validator.
- `SampleExporter` passes accepted buffers to `MuxerWrapper.writeSample`; the inspected `MuxerWrapper` coordinates interleaving and records the greatest presentation timestamp but has no application-level maximum-duration check.
- `AudioSampleExporter` feeds complete audio data/encoder buffers and queues encoder EOS after the audio graph ends, so a complete encoded audio frame can be a tail relative to the requested video bound.
- Media3 issue [#3647](https://github.com/androidx/media/issues/3647) reports copied H.264/B-frame samples past a clip end; issue [#3357](https://github.com/androidx/media/issues/3357) reports muxing timeouts for some VFR/screen-recording inputs.
- Trim optimisation can succeed, be abandoned or fail format/extraction checks; `ExportResult.optimizationResult` exposes the result. The plan treats it as an optimisation, never as a duration guarantee.
- A grep of the pinned build files found hardcoded `minSdk = 29` in `demos/surface/build.gradle.kts` and no hardcoded `minSdk` in the selected `transformer`, `common`, `exoplayer`, `muxer` or `inspector` library modules. M0 still verifies resolved manifests and API-26 installation.

## Store listings and community posts

| Source | Access |
|---|---|
| Play: [Video Splitter - Status Maker](https://play.google.com/store/apps/details?id=com.psma.videosplitter) | fetched |
| Play: [Video Splitter for WhatsApp](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) | fetched |
| Play: [Better Video Splitter](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | fetched |
| Play: [Video Splitter: Story Cutter](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | fetched |
| Play: [Split video status parts](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter) | fetched |
| Play: [Video Cutter & Status Splitter](https://play.google.com/store/apps/details?id=com.approids.videostatus.cutter.whatsapp) | fetched |
| AppBrain: [psma](https://www.appbrain.com/app/video-splitter/com.psma.videosplitter), [betteridea](https://www.appbrain.com/app/video-splitter-trim-videos/com.betteridea.video.split) (third party quoting Play reviews) | excerpt |
| Reddit: [androiddev](https://www.reddit.com/r/androiddev/comments/99yxsw/), [mkvtoolnix](https://www.reddit.com/r/mkvtoolnix/comments/xdmjzz/), [ffmpeg](https://www.reddit.com/r/ffmpeg/comments/1cy5yy3/), [letsplay](https://www.reddit.com/r/letsplay/comments/8xwwoz/), [Android](https://www.reddit.com/r/Android/comments/1s97dij/), [androidapps 1](https://www.reddit.com/r/androidapps/comments/1afrkrv/looking_for_a_video_splitter_for_whatsapp_states/), [androidapps 2](https://www.reddit.com/r/androidapps/comments/1mtisme/looking_for_a_lossless_video_editor_for_android/) | excerpt (Reddit returned 403 to direct fetches) |

## Device and codec data

| Source | Access | Used for |
|---|---|---|
| [OPPO A96 official specifications](https://www.oppo.com/uk/smartphones/series-a/a96/specs/) | search result | CPH2333, Snapdragon 680, memory/display/camera baseline |
| [Qualcomm Snapdragon 680 4G platform](https://www.qualcomm.com/smartphones/products/6-series/snapdragon-680-4g-mobile-platform) | search result | 1080p-class capture/playback and supported codec expectations |
| [OPPO community A96 Android 13 notice](https://community.oppo.com/thread/1211891338573250566) | search result | Region-specific ColorOS 13 rollout evidence; not a guarantee for the user's phone |
| [Don't kill my app: Oppo](https://dontkillmyapp.com/oppo) | fetched | OEM background-service risk and user-facing mitigations |
| [StatCounter: Android versions, Pakistan](https://gs.statcounter.com/android-version-market-share/all/pakistan) | fetched, with CSV | Minimum Android version (November 2026) |
| [Uptime Report: Android version share](https://theuptimereport.com/android-market-share-by-version/) (quotes Google's 2026-10-01 feed) | fetched (first part) | Worldwide version share |
| [StatCounter: phone makers, Pakistan](https://gs.statcounter.com/vendor-market-share/mobile/pakistan) | fetched | Test brands (November 2026) |

## Google Drive (Phase 0)

Searched file names and full text (video, splitter, trim, ffmpeg, Media3, transcode, keyframe and related terms) and listed the root folders. **No video-splitter research or planning was found.** The only related material is a general Android knowledge library (licenses, UI patterns, performance, storage, VLC and NewPipe guides), which was not read.

Limits: the broad `video` search was not paged past 100 results, not every folder was listed, and long documents were only partly visible.

## Phase 1 gap-closure supplement (2026-12-22)

| Source | Access / evidence status | Used for |
|---|---|---|
| [WhatsApp Help Center — How to create and share a status](https://faq.whatsapp.com/643144237275579/?cms_platform=android&locale=en_US) | Official-domain search excerpt; direct fetch returned 403 | Current general Status composer limit: videos up to 90 seconds; 3GP/MPEG-4 |
| [WhatsApp Help Center — Can't create or share status](https://faq.whatsapp.com/896930805262380) | Official-domain search excerpt; direct fetch returned 403 | Confirms 90-second maximum and first-90-seconds behavior for longer attempts |
| [WhatsApp Help Center — How to integrate status with third-party apps](https://faq.whatsapp.com/669870872481343/?cms_platform=android) | Official-domain search excerpt; direct fetch returned 403 | Separate third-party Share to Status API constraint: video up to 60 seconds |
| [EVIDENCE_07_RESEARCH_GAPS_AND_SOURCE_SCREEN_MATRIX.md](EVIDENCE_07_RESEARCH_GAPS_AND_SOURCE_SCREEN_MATRIX.md) | Local supplement; source/listing matrix | Screen-by-screen competitor/open-source comparison, unobserved behavior register and prototype decisions |

The 90-second general Status composer limit and 60-second third-party API limit are recorded as separate surfaces; custom duration remains a product requirement regardless of either limit.
