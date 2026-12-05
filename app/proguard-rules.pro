-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room & BroadcastReceiver & WorkManager & Biometric classes
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep class com.example.sms.receiver.** { *; }
-keep class com.example.sms.service.** { *; }
-keep class com.example.worker.** { *; }
