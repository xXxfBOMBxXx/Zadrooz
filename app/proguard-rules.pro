# Project-specific ProGuard / R8 rules for Zadrooz

# Keep app calendar & data models for reflection/serialization safety
-keep class ir.zadrooz.app.calendar.** { *; }
-keep class ir.zadrooz.app.data.** { *; }

# Keep BroadcastReceivers declared in AndroidManifest
-keep class ir.zadrooz.app.notifications.BirthdayReminderReceiver { *; }
-keep class ir.zadrooz.app.notifications.BootReceiver { *; }

# AndroidX Credential Manager & Google ID
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Preserve line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
