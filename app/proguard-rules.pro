# Keep JNI entrypoints
-keep class com.bukas.app.core.BukasNativeBridge { *; }

# Keep manifest-registered BroadcastReceivers
-keep public class com.bukas.app.reminder.BootReceiver
-keep public class com.bukas.app.reminder.ReminderReceiver

# Preserve useful stack trace line numbers without keeping unused code
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
