# CERO v1.0 Anti-Crack & Aggressive Obfuscation Rules
-repackageclasses 'c'
-allowaccessmodification
-optimizationpasses 5
-overloadaggressively
-useuniqueclassmembernames

# Strip all Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
}

# Keep Retrofit & Gson models
-keep class id.dilzx.cero.data.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep BlurView & Socket.IO
-keep class eightbitlab.com.blurview.** { *; }
-keep class io.socket.** { *; }
