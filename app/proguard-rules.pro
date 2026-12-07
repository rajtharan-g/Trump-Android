# Add project specific ProGuard rules here.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all domain models and kotlinx.serialization generated serializers
-keepclassmembers class com.r2vstudios.trump.domain.model.** { *; }
-keepclassmembers class com.r2vstudios.trump.data.local.AppPreferences { *; }
-keepclassmembers class com.r2vstudios.trump.notifications.AppNotification { *; }
-keepclassmembers class com.r2vstudios.trump.notifications.NotificationCategory { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.domain.model.**$$serializer { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.data.local.AppPreferences$$serializer { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.notifications.AppNotification$$serializer { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.notifications.NotificationCategory$$serializer { *; }
-keepclassmembers class com.r2vstudios.trump.domain.model.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class com.r2vstudios.trump.data.local.AppPreferences$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class com.r2vstudios.trump.notifications.AppNotification$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class com.r2vstudios.trump.notifications.NotificationCategory$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepattributes SourceFile,LineNumberTable
