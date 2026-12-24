package com.sleeplock.core.media

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * 媒体平台注册表：深链启动优先，包名缺失或未安装时回退网页。
 * 注：Android 11+ 包可见性由 app 模块 manifest 的 <queries> 声明。
 */
data class PlatformLink(
    val id: String,
    val name: String,
    val packageName: String?,
    val webUrl: String,
) {
    fun buildIntent(context: Context): Intent {
        val pkg = packageName
        if (pkg != null && isInstalled(context, pkg)) {
            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                return it.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            }
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean =
        try {
            context.packageManager.getPackageInfo(pkg, 0) != null
        } catch (e: Exception) {
            false
        }

    companion object {
        val PLATFORMS: List<PlatformLink> = listOf(
            PlatformLink("bilibili", "哔哩哔哩", "tv.danmaku.bili", "https://www.bilibili.com"),
            PlatformLink("neteasemusic", "网易云音乐", "com.netease.cloudmusic", "https://music.163.com"),
            PlatformLink("qqmusic", "QQ音乐", "com.tencent.qqmusic", "https://y.qq.com"),
            PlatformLink("ximalaya", "喜马拉雅", "com.ximalaya.ting.android", "https://www.ximalaya.com"),
            PlatformLink("xiaoyuzhou", "小宇宙", "cn.xiaoyuzhou.app", "https://www.xiaoyuzhoufm.com"),
            PlatformLink("youtube", "YouTube", "com.google.android.youtube", "https://www.youtube.com"),
            PlatformLink("spotify", "Spotify", "com.spotify.music", "https://open.spotify.com"),
        )
    }
}