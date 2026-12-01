# Song & Practice Mode QA

This checklist is part of PR #74 validation. It does not authorize a production release.

## Automated regression coverage

- [x] ChordPro section markers are extracted in chart order and repeated labels are disambiguated.
- [x] Tap tempo uses the median of valid intervals and ignores long pauses.
- [x] Tap tempo accepts the supported 20–300 BPM boundary values.
- [x] Metronome tick periods are derived from BPM and reject values outside 20–300 BPM.
- [x] YouTube watch, short-link, mobile, music, embed, and Shorts URL formats are recognized.
- [x] Lookalike hosts and malformed video IDs are rejected.
- [ ] Confirm the full Android unit-test and emulator workflow passes on the latest PR head.

## Physical-device checks still required

- [ ] Practice Mode opens and closes without losing the current chart position or transpose state.
- [ ] Section chips jump to the matching chart section and stop the metronome before returning.
- [ ] Chord transpose and text-size controls update the rendered chart correctly.
- [ ] Tap tempo remains stable across uneven taps and resets after a pause.
- [ ] Metronome downbeat accent, timing, start/stop, app backgrounding, and dialog dismissal behave correctly.
- [ ] Reference audio upload enforces the 20 MB limit and handles cancellation, network loss, and upload failure.
- [ ] Audio playback, seeking, A/B loop points, looping, pause, and resource cleanup work on a physical Android device.
- [ ] YouTube embeds load with the app Referer/origin and external-open fallback works.
- [ ] PDF export opens Android PrintManager preview and prints a multi-page chart without truncation.

## Release gate

Automated tests do not replace hardware testing for audio timing, WebView playback, storage permissions, and Android printing. Keep PR #74 and stable release publication on hold until the physical-device checks and the other release gates are complete.
