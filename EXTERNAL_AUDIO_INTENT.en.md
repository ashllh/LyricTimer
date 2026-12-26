# LyricTimer external audio Intent interface

LyricTimer can receive a single audio file from another Android app, switch to its main screen and open the file through the normal Import Audio path so the user can time its lyrics.

This is a standard Android implicit Intent interface: **no LyricTimer SDK, AIDL, account or network request is required**.

> This is a user-initiated entry point. LyricTimer does not read another music app's playback state, listen to MediaSession/notifications, or automatically detect whether another app has lyrics.

## Target app

- Package name: `com.lyrictimer.app`
- Receiving activity: `com.lyrictimer.app.MainActivity` (exported)
- The current public APK includes this interface; download the “latest APK” from the repository README and install it over older builds.

## Open-source implementation

The receiver-side implementation, Manifest snippet and caller example are available under **Apache-2.0**: [external-audio-interface/](external-audio-interface/README.md). It includes the actual `MainActivity.kt` receiver used by LyricTimer; the rest of the LyricTimer application source remains closed.

## Supported actions

### 1. `ACTION_VIEW` (recommended for a “Time with LyricTimer” button in the calling app)

```kotlin
private const val LYRICTIMER_PACKAGE = "com.lyrictimer.app"

private fun openInLyricTimer(context: Context, audioUri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setPackage(LYRICTIMER_PACKAGE)
        setDataAndType(audioUri, "audio/*")
        clipData = ClipData.newRawUri("audio", audioUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        // Allow LyricTimer to modify embedded lyrics in the source audio:
        // addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

        // Keep access across process restarts only if the provider supports it:
        // addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // LyricTimer is not installed or is too old; ask the user to install/update it.
    }
}
```

`audioUri` should come from `FileProvider.getUriForFile(...)`, MediaStore or SAF, normally a `content://` URI. Do not use `file://` URIs: exposing paths directly triggers `FileUriExposedException` on Android 7.0+.

If the caller wants to check availability with `PackageManager.resolveActivity` first, Android 11+ requires a package-visibility declaration in the caller's Manifest:

```xml
<queries>
    <package android:name="com.lyrictimer.app" />
</queries>
```

Direct `startActivity` with an `ActivityNotFoundException` catch needs no additional permission.

### 2. `ACTION_SEND` (as a system share target)

```kotlin
val intent = Intent(Intent.ACTION_SEND).apply {
    setPackage(LYRICTIMER_PACKAGE)
    type = "audio/*"
    putExtra(Intent.EXTRA_STREAM, audioUri)
    clipData = ClipData.newRawUri("audio", audioUri)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
context.startActivity(intent)
```

LyricTimer is registered for `audio/*` share targets; a system share sheet can also let the user choose LyricTimer manually.

## What happens after receipt

- If LyricTimer is already running, the same entry receives the request and switches to the **main screen**.
- The audio is opened through the normal import flow:
  - an existing saved project for the same audio URI is restored when available;
  - otherwise it goes through the normal new-audio import flow and detects **embedded lyrics** automatically; whether existing workspace lyrics are kept follows LyricTimer's ordinary import rules, and the user can also import lyrics manually.
- The user then uses the normal playback, tap, undo, export and save features.
- Rotating the screen does not import the audio again; sharing the same URI again does trigger a new import.

## Permissions and lifecycle

- The caller must grant `FLAG_GRANT_READ_URI_PERMISSION`, otherwise LyricTimer cannot read the audio.
- This allows LyricTimer to open and play the audio in the current session without the caller exposing a file path.
- With only a temporary read grant, the current session works, but the grant may expire after the app process is killed or restarted; the user may need to select/share the audio again.
- Writing lyrics directly back to the source audio requires a write grant plus a provider that supports persistable permission; otherwise the user can still export lyrics or use Save as.
- Only a **single audio URI** is supported. Plain-text shares, web links and `ACTION_SEND_MULTIPLE` are not imported.

## Boundaries

- It does not read another music app's playback position or lyric state.
- Streaming URLs are not supported; the audio file URI must be readable (and seekable) by LyricTimer.
- This is currently a **one-way entry**: there is no ActivityResult callback saying when the user saved. The caller can refresh its song information when the user returns to the caller app; for a saved result, the user can export LRC and re-import it in the caller app.
- Start this Intent only after an explicit user action (button, Open with or Share); do not poll or pop it up automatically.

## Quick checklist

1. Use a readable single-audio `content://` URI.
2. Set the MIME type to `audio/*` (or the actual audio MIME) and put the URI in `data` or `EXTRA_STREAM`.
3. Add `FLAG_GRANT_READ_URI_PERMISSION` and set `ClipData`; add write permission when embedding lyrics into the source is wanted.
4. For a direct launch, set `setPackage("com.lyrictimer.app")` and catch `ActivityNotFoundException`.
5. Confirm the audio has opened in LyricTimer; timing can start immediately.
