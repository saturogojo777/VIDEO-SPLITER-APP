# Video Splitter web flow preview

This is the approved M0.5 design checkpoint. It is a static, local interaction mockup of:

1. choosing one placeholder video;
2. comparing Fast and Exact modes;
3. previewing real planned part boundaries and the selected maximum;
4. seeing an export/progress state; and
5. seeing validated results or an explicit failure message.

It **does not** read, upload, encode or save video files. A selected local file is used only for its displayed name. The preview must be reviewed before the full Android Compose interface is implemented.

Run from the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```
