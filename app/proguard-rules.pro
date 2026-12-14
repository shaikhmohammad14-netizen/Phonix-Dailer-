# PHONIX ProGuard / R8 Rules

# Preserve Android Telecom InCallService, CallActivity, and Notification Receiver components
-keep public class com.example.telecom.PhonixInCallService { *; }
-keep public class com.example.platform.notifications.CallActionReceiver { *; }
-keep public class com.example.ui.call.CallActivity { *; }
-keep public class com.example.MainActivity { *; }

# Keep Android Telecom framework callbacks
-keepclassmembers class * extends android.telecom.InCallService {
    public *;
}
-keepclassmembers class * extends android.telecom.Call$Callback {
    public *;
}

# Preserve crash line numbers for diagnostics without exposing secrets
-keepattributes SourceFile,LineNumberTable
