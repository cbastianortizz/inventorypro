# Keep Room & Serialization classes
-keepattributes *Annotation*
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep class com.cbastianortizz.iventorybox.data.** { *; }
