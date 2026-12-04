# Keep all Kotlinx Serialization models & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.md16.politics.model.**$$serializer { *; }
-keepclassmembers class com.md16.politics.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.md16.politics.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.md16.politics.model.** { *; }
