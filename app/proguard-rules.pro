# Release R8 / ProGuard rules for Rock Player
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve manifest-referenced application components and widgets
-keep public class com.example.RockPlayerApplication
-keep public class com.example.MainActivity
-keep public class com.example.ui.lockscreen.LockScreenPlayerActivity
-keep public class com.example.data.service.RockPlaybackService
-keep public class com.example.ui.widget.RockPlayerWidgetProvider
-keep public class com.example.ui.widget.RockPlayerWidget4x2Provider

# Strip verbose/debug logs in release builds while preserving warnings and errors
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
