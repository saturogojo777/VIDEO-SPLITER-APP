# Evidence 01 — Competitor research

Compiled 2026-12-22 (UTC). This is a research record for the Video Splitter project, not a claim that any competitor was installed, benchmarked or usability-tested.

## Method and confidence

- Google Play pages were fetched in English on 2026-12-22. The install, review and update values below are the values rendered in those pages at that time; they are not a permanent market-size dataset.
- The review evidence is the small set of reviews and developer replies visible on each fetched page. It is self-selected and cannot be used as a prevalence estimate.
- Product descriptions are developer claims unless explicitly labelled as a user report or source-code observation.
- The comparison covers specialist splitters, trimmers and status tools plus three large general editors. No application was installed or run.

## Market map

| Product | Store snapshot | Positioning and useful flow | Evidence-backed strengths | Observed risk or gap |
|---|---|---|---|---|
| [Video Splitter for WhatsApp](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) | 1M+ downloads, 12.7K reviews, updated 2026-12-05 | WhatsApp/Story splitter with 15/30/60/90-second presets, custom length, trim, save and ordered multi-share | Narrow task framing; offline/no-watermark claims; results management and a reminder to finish posting | Ads and in-app purchases; some extras require an ad or Pro; “no quality loss” is a claim to verify, not a measured result |
| [Video Splitter — Status Maker](https://play.google.com/store/apps/details?id=com.psma.videosplitter) | 5M+ downloads, 87.6K reviews, updated 2026-12-16 | Two-tap status/story splitter with 30-second and 15-second presets and custom mode | Very clear narrow-purpose promise; high visible adoption; numbered gallery-ready parts | A visible review reports slower processing and lower quality after version 5.1; another reports a watermark after an update, while the developer says an ad can remove it. This contradicts the listing’s “never” watermark promise |
| [Video Splitter & Trim Videos](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | 1M+ downloads, 15.6K reviews, updated 2026-12-14 | Split by duration, quantity, file size or manual points; trim/cut; compression | Broadest specialist control set; sequence numbers and quality choices are useful patterns | A review says a requested 10-second split produced clips displayed as 11 seconds; another reports unsupported formats; ads/IAP create trust friction |
| [Video Splitter: Story Cutter](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | 100K+ downloads, 11.5K reviews, updated 2026-11-16 | Choose split duration or a single trim range, preview, save and share one or several parts | Simple split-versus-trim mental model; per-part preview/share | A visible review reports 90-second parts running 1–2 seconds long and says exact typed seconds are difficult; this is direct evidence of boundary and input pain |
| [Video Splitter for Long Status](https://play.google.com/store/apps/details?id=com.videosplitter.pro) | 100K+ downloads, 9.88K reviews, updated 2024-07-24 | Social-platform shortcuts, custom duration slider, offline processing, preview and gallery save | Platform shortcuts reduce setup; the listing explicitly promises no watermark and no quality loss | A review reports a relevant folder appearing empty and a refund problem; a later note says blank folders were fixed. Picker reliability is therefore a visible failure mode |
| [Video Cutter for Long Story](https://play.google.com/store/apps/details?id=com.tushar.storysplitter) | 100K+ downloads, 9.75K reviews, updated 2026-10-07 | Custom-duration splitter with preview, per-part sharing and trim | A positive review specifically praises organized sharing and a smooth workflow | A visible review reports 6:55/6:57 results for a 6:56 request, a start that skipped about 10 seconds and parts ending about 2 seconds early |
| [CapCut](https://play.google.com/store/apps/details?id=com.lemon.lvoverseas) | 1B+ downloads, 13.3M reviews, updated 2026-12-21 | Full editor: multi-track timeline, split/merge, captions, effects, templates and export controls | Sets the expectation for rich preview, timeline manipulation and export choices | It is much broader than the requested job; visible reviews include lost-source/project friction, while the product includes a large feature and commercial surface area |
| [InShot](https://play.google.com/store/apps/details?id=com.camerasideas.instashot) | 500M+ downloads, 24.9M reviews, updated 2026-12-04 | Friendly trim/merge editor with social ratios, music, effects and export | Approachable basic editing and direct social sharing | Ads and IAP; its full-editor scope creates complexity that a focused splitter should avoid |
| [VN](https://play.google.com/store/apps/details?id=com.frontrow.vlog) | 100M+ downloads, 5.63M reviews, updated 2026-12-09 | Multi-track editor with precise trimming, drafts, undo/redo and custom export | Strong timeline and project model; no-watermark positioning | Visible reviews report crashes/freezes, lost work and membership/ads problems; it is overbuilt for a split-only first release |
| [VidTrim](https://play.google.com/store/apps/details?id=com.goseet.VidTrim) | 10M+ downloads, 247K reviews, updated 2026-12-18 | Quick trim/copy tools plus a wider editor; frame stepping and fast-save positioning | Makes the distinction between fast no-reencode operations and re-encoding visible; original-preserving workflow | Free tier has ads and a conditional watermark for some re-encoded edits; visible page presents a complex scope and paid upgrade path |

Store values can change by country, account, page cache and date. The table is a dated snapshot, not a ranking.

## Repeated product patterns

1. **The dominant path is short:** choose a video → choose a social preset or custom duration → split → preview/save/share.
2. **Preset lengths are table stakes:** 15, 30, 60 and sometimes 90 seconds recur across specialist products.
3. **Custom duration and trim are adjacent jobs:** users often need either a batch split or one selected highlight, so a dedicated app should keep both without becoming a general editor.
4. **Results are part of the product:** numbered filenames, ordered parts, per-part preview/share, a share-all action and a recent-output area reduce the work after export.
5. **Quality language is prominent:** “no watermark”, “no quality loss”, “fast” and “offline” are common promises. They are differentiators only if the app explains when a mode cannot preserve them.
6. **Commercial friction is common:** ads, watch-an-ad unlocks, subscriptions and watermark changes appear in the specialist set. A no-ad/no-watermark product can make trust a primary benefit.

## Opportunity for Video Splitter

The opportunity is not another general editor. It is a visibly trustworthy utility that makes the boundary and the export state understandable:

- show requested duration, predicted part count and the actual planned start/end for every part before work begins;
- distinguish **Fast** (copy/remux where safe; keyframe/codec limits) from **Exact** (decode/re-encode; slower and potentially different quality/size);
- never promise a hard duration merely because a clip-end parameter was supplied; validate the closed output before publishing it;
- retain completed parts if a later part fails, with a retry action for the failed part;
- show total and current-part progress, elapsed time, cancel and cleanup status;
- number outputs deterministically and make “Share next” / “Share all” obvious;
- keep source media untouched and keep processing offline, without ads, uploads or watermark overlays.

## Scope implication

For a first release, copy the **job structure**, not the competitors’ visual identity or broad feature lists. Recommended first-release jobs are duration split, equal parts, trim, a WhatsApp Status preset, numbered batch export and results/share. File-size splitting, effects, music, templates and multi-track editing should remain later decisions.

## Source list

- [Video Splitter for WhatsApp](https://play.google.com/store/apps/details?id=com.technicles.videosplitter)
- [Video Splitter — Status Maker](https://play.google.com/store/apps/details?id=com.psma.videosplitter)
- [Video Splitter & Trim Videos](https://play.google.com/store/apps/details?id=com.betteridea.video.split)
- [Video Splitter: Story Cutter](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter)
- [Video Splitter for Long Status](https://play.google.com/store/apps/details?id=com.videosplitter.pro)
- [Video Cutter for Long Story](https://play.google.com/store/apps/details?id=com.tushar.storysplitter)
- [CapCut](https://play.google.com/store/apps/details?id=com.lemon.lvoverseas)
- [InShot](https://play.google.com/store/apps/details?id=com.camerasideas.instashot)
- [VN](https://play.google.com/store/apps/details?id=com.frontrow.vlog)
- [VidTrim](https://play.google.com/store/apps/details?id=com.goseet.VidTrim)

Related user-review and issue evidence is consolidated in [EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md](EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md).