# LyricTimer 外部音频 Intent 接口

LyricTimer 支持从其他 Android App 接收单个音频文件，自动切回主界面并像“导入音频”一样打开它，方便用户接着打歌词时间轴。

接口是标准的 Android 隐式 Intent：**不需要 LyricTimer SDK、AIDL、账号或网络请求**。

> 这是用户主动发起的入口。LyricTimer 不读取其他音乐 App 的当前播放状态，不监听 MediaSession/通知，也不会自动检测其他 App 的歌词是否缺失。

## 目标应用

- 应用包名：`com.lyrictimer.app`
- 接收 Activity：`com.lyrictimer.app.MainActivity`（已导出）
- 当前公开 APK 已包含此接口；请从仓库 README 的“最新版 APK”下载并覆盖安装旧版。

## 开源实现

接收端实现、Manifest 片段和调用方示例以 **Apache-2.0** 开放：[external-audio-interface/](external-audio-interface/README.md)。其中包含 LyricTimer 实际使用的 `MainActivity.kt` 接收代码；LyricTimer 其余应用源码仍为闭源。

## 支持的动作

### 1. `ACTION_VIEW`（在调用方 App 内放一个“用 LyricTimer 打轴”按钮，推荐）

```kotlin
private const val LYRICTIMER_PACKAGE = "com.lyrictimer.app"

private fun openInLyricTimer(context: Context, audioUri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setPackage(LYRICTIMER_PACKAGE)
        setDataAndType(audioUri, "audio/*")
        clipData = ClipData.newRawUri("audio", audioUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        // 如需让 LyricTimer 修改当前音频的内嵌歌词，来源还要授予写权限：
        // addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)

        // 如需进程重启后仍保留访问权限，来源 Provider 必须支持持久化授权：
        // addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // LyricTimer 未安装或版本过旧；提示用户安装/更新。
    }
}
```

`audioUri` 应来自 `FileProvider.getUriForFile(...)`、MediaStore 或 SAF，通常是 `content://` URI。不要使用 `file://` URI；Android 7.0 以上直接暴露本地路径会触发 `FileUriExposedException`。

如果调用方要先用 `PackageManager.resolveActivity` 判断是否安装 LyricTimer，Android 11+ 需要在调用方 Manifest 里声明包可见性：

```xml
<queries>
    <package android:name="com.lyrictimer.app" />
</queries>
```

直接 `startActivity` 并捕获 `ActivityNotFoundException` 时不需要额外权限。

### 2. `ACTION_SEND`（作为系统分享目标）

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

LyricTimer 注册了 `audio/*` 的分享目标；也可以使用系统分享面板让用户手动选择 LyricTimer。

## 收到音频后的行为

- 如果应用已经打开，保留同一个入口并自动切回**主界面**；不会创建聊天/播放器式的额外页面。
- 按 LyricTimer 正常导入流程打开音频：
  - 同一音频已有保存过的工程时优先恢复该工程；
  - 否则按正常新音频导入流程处理，自动识别**内嵌歌词**；当前工作区是否保留已有歌词沿用 LyricTimer 的普通导入规则，用户也可继续手动导入歌词。
- 接收成功后，用户正常使用播放、打点、撤销、导出歌词、保存工程等既有功能。
- 旋转屏幕不会重复导入；同一 URI 再次分享会再次触发。

## 权限和生命周期

- 调用方必须授予 `FLAG_GRANT_READ_URI_PERMISSION`；否则 LyricTimer 无法读取。
- 允许 LyricTimer 在当前会话中打开、播放和使用该音频，不要求对方提供文件路径。
- 仅授予临时读取权限时，当前会话可用；应用进程被系统杀死或重启后，URI 权限可能失效，需要用户重新选择/分享该音频。
- 想让 LyricTimer 直接把歌词写回源音频，需要来源同时授予写权限并支持持久化授权；否则用户仍可使用“导出歌词”或“另存”。
- 只支持**单个音频 URI**。文本分享、音频网页链接、`ACTION_SEND_MULTIPLE` 多文件分享不会导入。

## 已知边界

- 不读取其他音乐 App 的播放位置或歌词状态。
- 不支持流媒体 URL；音频文件 URI 必须可由 LyricTimer 打开（需要可 seek 的读取能力）。
- 目前是**单向入口**：LyricTimer 不会通过 ActivityResult 返回“何时保存完成”的结果。调用方只需在用户返回自己 App 时刷新歌曲信息/歌词；如需保存带回，可让用户导出 LRC 后在调用方 App 内导入。
- 请只在明确的用户操作（按钮、打开方式、分享）后启动此 Intent；不要轮询或自动弹出。

## 快速检查清单

1. URI 必须是可读的单个音频 `content://` URI。
2. 设置 MIME 为 `audio/*`（或实际音频 MIME），并写入 `data` 或 `EXTRA_STREAM`。
3. 添加 `FLAG_GRANT_READ_URI_PERMISSION`，设置 `ClipData`；需要修改内嵌歌词时再加写权限。
4. 直接启动时设置 `setPackage("com.lyrictimer.app")` 并捕获 `ActivityNotFoundException`。
5. 在 LyricTimer 中确认音频已打开，随后即可正常打轴。
