-keepattributes *Annotation*, InnerClasses
-keepclassmembers class app.kainchi.** { *** Companion; }
-keepclasseswithmembers class app.kainchi.** { kotlinx.serialization.KSerializer serializer(...); }
# LiteRT looks these up by name from native code
-keep class org.tensorflow.lite.** { *; }
