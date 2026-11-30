# HARIAN ProGuard rules (minify disabled by default; kept for release hardening)
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*
-keep class com.harian.app.data.local.entity.** { *; }
-keep class com.harian.app.data.local.dao.** { *; }
-dontwarn androidx.media3.**
