# Video Splitter clickable web prototype

This is an original, static design prototype for the research approval gate. It walks through:

1. Home;
2. Choose Video;
3. Split or Trim;
4. Review Parts;
5. Export; and
6. Results and Sharing.

The prototype makes the product constraints reviewable before Android implementation:

- Fast versus Exact mode with plain-language trade-offs;
- requested versus safe keyframe boundaries and a hard maximum warning;
- simulated progress, current-part status and cancellation;
- simulated partial failure with successful-part retention and retry;
- validated results, Share next, Share all and per-part sharing;
- clearly labelled simulated processing and source-safe/offline promises;
- provisional visual direction only — final brand name, palette, typography and icon system remain open.

It never reads media bytes, uploads, encodes, publishes or saves a selected file. The file input is used only to display a local filename.

Run from the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

For the failure-state path, choose **Part 2 fails validation** on Review Parts. For cancellation, choose **Cancel after part 1** and start the simulated export. The prototype is a design deliverable, not Android code and not a deployed service.
