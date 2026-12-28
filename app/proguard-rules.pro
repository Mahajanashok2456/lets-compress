-keepattributes *Annotation*
-keep class com.formready.kb.model.** { *; }

# Strip verbose/debug/info logs from release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
