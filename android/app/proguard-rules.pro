# NEXUS Launcher v1.0 release R8 / ProGuard rules
# Targeted keeps only — avoids over-broad rules that defeat shrinking.

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Manifest-declared entry points
-keep public class com.nexus.launcher.NexusApplication
-keep public class com.nexus.launcher.MainActivity
-keep public class com.nexus.launcher.core.data.NexusMediaListenerService

# Dynamically registered BroadcastReceiver
-keep class com.nexus.launcher.core.data.PackageChangeReceiver { *; }

# Keep enum values() / valueOf() for persisted preference & backup JSON decoding
-keepclassmembers enum com.nexus.launcher.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# AndroidX DataStore / Preferences & Protobuf lite safety
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Suppress harmless optional annotations warnings from coroutines / Compose
-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.coroutines.debug.**
