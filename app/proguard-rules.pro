# PHONIX ProGuard / R8 Rules (Milestone 12 Public Release)

# Preserve Android application, Telecom InCallService, CallActivity, and Notification Receiver components
-keep public class com.example.PhonixApplication { *; }
-keep public class com.example.telecom.PhonixInCallService { *; }
-keep public class com.example.platform.notifications.CallActionReceiver { *; }
-keep public class com.example.ui.call.CallActivity { *; }
-keep public class com.example.MainActivity { *; }

# Keep Android Telecom framework callbacks & Audio/CallEndpoint interfaces
-keepclassmembers class * extends android.telecom.InCallService {
    public *;
}
-keepclassmembers class * extends android.telecom.Call$Callback {
    public *;
}

# Preserve enums used in Preferences DataStore and Navigation state
-keepclassmembers enum com.example.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve crash line numbers for Google Play Console deobfuscation without exposing secrets
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
