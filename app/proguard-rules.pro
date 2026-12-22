-keep class com.chaquo.python.** { *; }
-dontwarn com.chaquo.python.**

-keep class com.ayrashahid.android.data.local.** { *; }
-keep class com.ayrashahid.android.domain.model.** { *; }

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.ayrashahid.android.**$$serializer { *; }

-dontwarn okhttp3.**
-dontwarn okio.**
