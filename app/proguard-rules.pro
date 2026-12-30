# Keep Kotlinx Serialization models and generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.bateponto.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.bateponto.app.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.bateponto.app.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
