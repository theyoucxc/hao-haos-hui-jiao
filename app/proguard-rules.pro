# Keep Media3 session service binding
-keep class com.sleeplock.app.service.LocalPlayerService { *; }
-keep class com.sleeplock.core.media.LocalPlaybackService { *; }
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
