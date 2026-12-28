# LyricTimer

LyricTimer is an offline Android tool for timing lyrics. Import an audio file and its lyrics, tap along with the music in line or word mode, then export LRC/ELRC or write the lyrics directly into the audio file.

No ads, no account, no network connection.

[中文](README.md)

## Recent updates

- Version **26.5**: transitions between More and Projects, Timeline check, Key mapping and Media library now use directional slide animations as well; versionCode is 14.
- Fixed leaving Projects management via the top-bar/system back going to the main screen; it now returns to More. Tapping Open on a project still enters the main screen.
- Applying edited lyrics now preserves the current focus instead of resetting to the first unit; returning to the audio list preserves its scroll position, search-field state and search text.
- Updated light/dark palette: light background #F3F3F3, primary text/icons #1E1715, gray text #8C8C8C, solid frames #F9F9F9; dark background #000000, primary text/icons #EBEEF1, gray text #A9ACB0, solid frames #181818.
- Added **More → Tap history → Tap offset**: a millisecond offset for future tap-written timestamps (positive delays, negative advances, clamped at 0). It affects taps only; changing the setting does not modify existing timestamps.
- Edit lyrics, global offset, tap offset, sort and other dialogs now match the More page style: 18dp rounded opaque solid cards with SaltUI Button actions like the More option chips, without glass effects.
- Aligned every option label on the More page: SettingRow left padding is now 16dp, matching the Appearance/Lyrics labels and ItemSwitchers, fixing the 4dp right shift from Tap history downward.
- Fixed the top-right three-button geometry: the Mode/Save/More shared frame has 11dp outer insets on both sides and equal 22dp gaps between the three icons; full-row workspace focus/playback highlights now use 6dp margins on both screen sides.
- High-bitrate/high-sample-rate audio now uses a larger PCM AudioTrack buffer (1s target, 0.5s minimum, 1.5s maximum) to reduce decoder-supply stutter and apparent playback-speed drift; speed and float-output behavior are unchanged.
- Position polling changed from 33ms to 1ms (nominal 1000Hz). This only affects position sampling for progress, lyric highlight and tap projection; it does not change audio playback speed, and the UI still renders per display frame (exact 1000Hz is not guaranteed due to Android scheduling).
- Fixed the remaining one-beat tap-projection lag by disabling Media3 1.11's default dynamic scheduling (which only refreshes `currentPosition` about every 200ms), restoring ~10ms position updates so 1ms polling and projection use fresh anchors.
- Added **More → Tap history → First-unit offset**: an extra millisecond offset applied only when tapping the first word/unit of a line, stacked with Tap offset. It applies to every line in Line mode and only the first word/unit in Word mode, and never modifies existing timestamps.
- The receiver-side implementation and caller example for the external audio interface are now open source under **Apache-2.0**: [external-audio-interface/](external-audio-interface/README.md).
- New: other apps can hand a single audio file to LyricTimer via Open with / Share; it returns to the main screen and imports the audio. For developers, see the [external audio Intent interface](EXTERNAL_AUDIO_INTENT.en.md).
- While dragging the progress bar, the pending seek time appears above the current progress text in a material-framed, rimmed tooltip with tabular digits, left-aligned with that text.
- Tapping is disabled while paused, stopped or ended; seeks from the progress bar and the 3-second rewind no longer briefly pause playback.
- Tapping a position in the lyrics editor no longer jumps the text back to the top; importing lyrics or detecting embedded/sidecar lyrics silently succeeds and only reports exceptions.
- More, Projects, Timeline check, Key mapping and Media library now share the audio list's edge-to-edge bounds and material-framed top-bar buttons; page switches do not flash and returning from a subpage keeps the More scroll position.
- The three bottom control rows were lifted by 20dp; the six top file-action buttons have tighter gaps and their shared frame aligns left/right with the bottom frames.

## Download and install

- Go to [Releases](https://github.com/ashllh/LyricTimer/releases) to downlaod and install the latest APK.
- Requires Android 7.0 or newer.
- Current version: **26.5**.
- If the launcher icon does not update after installing over an older version, uninstall it and install again.

## Developer integration: time lyrics with LyricTimer

Other Android apps can hand a **single audio file** to LyricTimer with a standard Intent: LyricTimer switches to its main screen and opens that audio, with no SDK or extra dependency. The user triggers it explicitly with a “Time with LyricTimer” button or the system Open with / Share sheet; LyricTimer does not automatically detect another player's lyrics or playback state.

- Package: `com.lyrictimer.app`
- Supported: `ACTION_VIEW` (audio `content://` URI) and `ACTION_SEND` (`audio/*`, single file)
- Full contract, permission requirements and Kotlin examples: [EXTERNAL_AUDIO_INTENT.en.md](EXTERNAL_AUDIO_INTENT.en.md)
- Receiver source and caller example (Apache-2.0): [external-audio-interface/](external-audio-interface/README.md)

## Quick start

1. Open the app and tap the music icon at the top left to open the **audio list**, or tap “导入音频” (Import audio) to choose an audio file.
2. Tap “导入歌词” (Import lyrics) to import LRC, ELRC, TTML or plain text, or tap “编辑歌词” (Edit lyrics) to paste lyrics directly. Embedded lyrics in many audio files are detected automatically.
3. Switch between **Line** and **Word** mode with the button in the top center.
4. Play the music and tap the arrow button at the bottom to set a time. Keyboard/pedal shortcuts can be configured in **More → Playback → Key mapping**.
5. Use Undo/Redo whenever needed. Tap the save icon at the top right to save the project; a highlighted save icon means there are unsaved changes.
6. Tap “导出歌词” (Export lyrics) to export the result, or “嵌入歌词” (Embed lyrics) to write it into the audio file.

## Line and word modes

Lyrics with word-level timestamps (including embedded lyrics or a same-name lyric file) switch to word mode automatically. If the current lyrics already contain word timestamps, switching to line mode shows a warning first and only proceeds after confirmation.

### Line mode

Each line has one start time. Tap the arrow once to record the current line's start at the playback position and advance to the next line. To change a line, select it first and then time it again.

### Word mode

Every character or word has its own time. A normal unit records its start time with a tap and advances to the next unit. For the last unit of a line, press and release to record both its start and end time.

Untimed units show `--:--.---`; after timing they show `mm:ss.xxx`. In word mode, a `﹤` hint appears after the last unit of each workspace line to mark the end of that line. It is only a UI hint and is never written into the lyrics or exported file.

Word-level export looks like:

```text
[00:01.000]你[00:01.200]好[00:01.600]
```

### Lines with the same timestamp

Lines whose first unit has the same start time belong to the same group, whether or not they are adjacent:

- Only the first line in the group is shown; the other lines are hidden.
- In line mode, timing updates every line in the group together.
- In word mode, only the **first unit** of the first line is synchronised with the other lines; other units are unchanged.
- To show all hidden lines, open **More → Lyrics** and enable “显示相同时间轴行” (Show same-timestamp lines).

## Fine-tuning, offset and playback

- Swipe left or right on a lyric line or unit to fine-tune it: every accumulated 24dp adjusts it by 10ms, and one swipe counts as one undoable step.
- The **整体偏移** (Global offset) button in the upper file-action bar can shift all times earlier or later, for example `100` or `-50` milliseconds. Quick values `-100`, `-10`, `+10`, `+100` are also available.
- The `− / +` buttons in the time bar change playback speed by 0.1× per tap, from 0.5× to 1.5×.
- Tap or drag the progress bar at the bottom to seek.
- The bottom controls also provide Undo, Redo, seek back 3 seconds, Tap and Play/Pause.

## Importing, exporting and embedding lyrics

### Import

- Supported: LRC, ELRC (both `<mm:ss.xxx>` and `[mm:ss.xxx]` word-level forms), TTML and plain text.
- Existing timestamps are recognised as line-level or word-level lyrics. Plain text imports without timestamps and needs to be timed manually.
- Import can automatically remove lines that contain only timestamps or are blank. This is enabled by default; disable it in **More → Lyrics → 导入时清除无歌词行** (Remove untimed/empty lines on import).

### Export

- Tap “导出歌词” (Export lyrics) to export `.lrc` (line mode) or `.elrc` (word mode).
- Word-level exports wrap both line and word timestamps in square brackets.

### Embedding lyrics: “Modify” and “Save as”

Open **More → Lyrics → 嵌入歌词方式** (Embedding method):

- **Modify** (default): writes the lyrics back into the current audio file.
  - Supports MP3, FLAC, WAV and M4A/M4B. Write permission is required for the file and its folder.
  - Folders added by older app versions with read-only access must be added or authorised again in **More → Audio folders**.
- **Save as**: saves a new audio file with lyrics at a chosen location; the original audio is unchanged.
- Back up important files before using Modify. Ogg, Opus and some other formats can read existing embedded lyrics but cannot be written back; playback still works.

## Audio list

- Tap the music icon at the top left to open the audio list; add music folders that you have authorised the app to access.
- LyricTimer does not scan the whole phone; it only reads folders you add and authorise.
- The top-right buttons provide Search, Sort, Rescan and Folder management. Search matches title, artist and album case-insensitively; tap Search again to close the search box.
- Sort by title, artist, album, duration, modified time or added time; your selected sort is remembered.
- In **More → Audio folders**, hide or remove music folders. Songs in hidden folders no longer appear in the audio list.
- Reopening a song that was saved before restores its last saved project and timeline; embedded lyrics or a same-name lyric file may also be detected automatically.

## More settings

- **Audio folders**: manage music folders.
- **Appearance**: light/dark mode (Follow system / Light / Dark) and material style (Solid / Standard Glass / Blurry).
- **Lyrics**: embedding method, show same-timestamp lines, remove untimed/empty lines on import.
- **Tap history**: choose seek behaviour after Undo/Redo.
- **Playback**: key mapping.
- **Timeline** and **Projects**: related actions.

## Troubleshooting

**Does it save automatically?**

No. A project is created or updated only when you tap the save icon in the home top bar. Switching tracks, creating a project, leaving the page or closing the app does not save automatically. If the save icon is highlighted, remember to save first.

**Some repeated lines are missing after opening lyrics.**

They may be lines with the same timestamp that were collapsed automatically. Open **More → Lyrics** and enable “显示相同时间轴行” to show them all.

**Some lines disappeared after import.**

Check **More → Lyrics → 导入时清除无歌词行**. Turn it off and import again to keep lines with only timestamps or blank lines.

**“Modify” says there is no write permission.**

Make sure the audio is MP3, FLAC, WAV or M4A/M4B and that read/write access is allowed when selecting the file. Alternatively use **Save as**. Folders opened from the audio list that only have read access must be added again.

**No glass effect after switching material?**

Open **More → Appearance → Material style** and choose **Solid**, **Standard Glass** or **Blurry**. Material affects button frames, the time row, progress bar and dialogs; the page background remains a solid colour. The actual glass appearance also depends on the Android version and graphics capabilities.

## Privacy and permissions

- Fully offline: no ads, account or analytics, and no network permission is requested.
- Only audio/lyric files chosen in the system file picker and music folders you explicitly authorise are accessed.
- The whole phone is not scanned and the system-wide music library is not queried.
- Modifying or saving lyrics only touches the file you selected.

## Known limitations

- Lyrics can be written to MP3, FLAC, WAV and M4A/M4B. Ogg/Opus and some other formats can read embedded lyrics but cannot be written back. A few players may not recognise WAV `id3 ` lyric chunks or M4A `©lyr` items, but LyricTimer can read them back.
- Modify does not make an automatic backup; back up important files yourself first.
- Projects do not autosave. Tap the home save button before switching audio, creating a project or closing the app.
- In word mode the last unit's end time requires press-and-hold then release, which can be less convenient with one hand.
- File picker, floating window and audio decoder behaviour can vary between phone manufacturers.


## Acknowledgements

LyricTimer uses the following open-source projects. Thanks to their authors and contributors:

- [SaltUI](https://github.com/Moriafly/SaltUI) — UI components and theme foundation (Apache-2.0)
- [Haze](https://github.com/chrisbanes/haze) — blurred glass and material background effects (Apache-2.0)
- [Jetpack Compose / AndroidX](https://developer.android.com/jetpack/androidx) — UI, lifecycle and Android foundation components (Apache-2.0)
- [AndroidX Media3 / ExoPlayer](https://github.com/androidx/media) — audio playback and pitch-preserving speed changes, including Sonic (Apache-2.0)
- [mp3agic](https://github.com/mpatric/mp3agic) — MP3 ID3v2 tag and embedded-lyrics reading/writing (MIT)
- [Kotlin](https://github.com/JetBrains/kotlin), [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) and [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) — language, coroutines and serialization (Apache-2.0)
- [AndroidX DocumentFile](https://developer.android.com/jetpack/androidx/releases/documentfile) — SAF folder traversal (Apache-2.0)
- [Lyrico](https://github.com/Replica0110/Lyrico) — design reference for lyrics document/format handling, the SAF media-library authorization flow and the external edit Intent entry point (Apache-2.0)
- [JUnit 4](https://github.com/junit-team/junit4) — unit tests only (EPL-1.0)

Full third-party licenses and notices: [NOTICE](NOTICE).
