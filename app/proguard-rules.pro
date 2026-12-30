# Keep Kotlinx Serialization models and generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class io.github.henriquebrisola.bateponto.domain.model.**$$serializer { *; }
-keepclassmembers class io.github.henriquebrisola.bateponto.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.henriquebrisola.bateponto.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
