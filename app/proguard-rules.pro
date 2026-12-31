-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class xyz.physis.mobile.model.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
