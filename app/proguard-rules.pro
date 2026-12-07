# ---- Release hardening (R8 full mode is the AGP 8 default) ----
-repackageclasses 'x'
-allowaccessmodification
-overloadaggressively
-optimizationpasses 5

# Strip line numbers / source names from stack traces (harder to read decompiled code).
# Keep the mapping.txt from every release build to de-obfuscate your own crash reports.
-renamesourcefileattribute ''

# Remove verbose logging from release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Enums are persisted by name() string, which R8 never rewrites, but keep the
# synthesized helpers intact for safety.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Reserved JNI boundary. Keep native method names stable once the chiaki-ng adapter is added.
-keepclasseswithmembers,includedescriptorclasses class com.jsoft.controllerbridge.transport.nativebridge.** {
    native <methods>;
}

# Chiaki JNI resolves Kotlin fields and methods by their exact JVM names.
-keep class com.metallic.chiaki.lib.** { *; }
