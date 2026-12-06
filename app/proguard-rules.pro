# Add project specific ProGuard rules here.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all domain models and kotlinx.serialization generated serializers
-keepclassmembers class com.r2vstudios.trump.domain.model.** { *; }
-keepclassmembers class com.r2vstudios.trump.data.local.AppPreferences { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.domain.model.**$$serializer { *; }
-keep,includedescriptorclasses class com.r2vstudios.trump.data.local.AppPreferences$$serializer { *; }
-keepclassmembers class com.r2vstudios.trump.domain.model.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class com.r2vstudios.trump.data.local.AppPreferences$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepattributes SourceFile,LineNumberTable
