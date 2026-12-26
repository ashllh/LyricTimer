# LyricTimer external audio Intent — reference implementation

This directory publishes the **LyricTimer-side receiver implementation** for the external audio Intent integration, together with a minimal caller example. It is licensed separately under **Apache License 2.0** (see [LICENSE](LICENSE)). The rest of LyricTimer — its UI, timing engine, playback code and APK — remains proprietary; see the repository root [LICENSE](../LICENSE).

接口契约、权限说明和完整的 Kotlin 调用示例见：

- [中文接口说明](../EXTERNAL_AUDIO_INTENT.md)
- [English interface contract](../EXTERNAL_AUDIO_INTENT.en.md)

## Files

- [AndroidManifest.snippet.xml](AndroidManifest.snippet.xml) — receiver intent filters (`ACTION_VIEW` / `ACTION_SEND`) and `singleTop` launch mode.
- [MainActivity.kt](MainActivity.kt) — the receiver entry actually used by LyricTimer. It imports the app's internal `MainViewModel` / `LyricTimerApp`; it is published as implementation reference, not as a standalone library.
- [CallerExample.kt](CallerExample.kt) — minimal sender-side example for another Android app.

## Receiver flow

1. Another app sends a single audio URI through `ACTION_VIEW` (`setDataAndType`) or `ACTION_SEND` (`EXTRA_STREAM`).
2. `MainActivity.handleIncomingIntent()` extracts the URI (with `clipData` fallback), increments a request id and stores it in Compose state. This also works through `onNewIntent()` while LyricTimer is already running.
3. The request is saved/restored in `onSaveInstanceState` so rotation does not import twice. A consumed request clears the URI/id.
4. `LyricTimerApp` observes the request with `LaunchedEffect(externalAudioRequestId, externalAudioUri)`, switches to the main screen, calls `controller.pickAudio(uri)` and clears the one-shot request:

```kotlin
LaunchedEffect(externalAudioRequestId, externalAudioUri) {
    val uri = externalAudioUri ?: return@LaunchedEffect
    screenName = AppScreen.MAIN.name
    controller.pickAudio(uri)
    onExternalAudioConsumed()
}
```

5. `pickAudio(uri)` reuses LyricTimer's normal audio import path, including saved-project restoration and embedded-lyrics detection.

The receiver does **not** read another player's playback state, listen to MediaSession or notifications, or automatically detect missing lyrics. The request is triggered only by an explicit user action in the calling app. Only one audio URI is supported; links/text and `ACTION_SEND_MULTIPLE` are not handled.

## 中文简述

本目录开源的是**外部音频 Intent 接口在 LyricTimer 接收端的实现**及调用示例，使用 Apache-2.0；LyricTimer 其余源码仍闭源。

主要流程：`ACTION_VIEW` / `ACTION_SEND` 传入单个 `audio/*` URI → `MainActivity` 提取并保存一次性请求 → 根界面 `LaunchedEffect` 切回主界面并调用 `pickAudio(uri)` → 复用普通导入、工程恢复和内嵌歌词识别逻辑。旋转屏幕不会重复导入；不读取其他播放器的状态，也不自动检测歌词。
