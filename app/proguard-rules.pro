# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

# Optional Tink dependency referenced by nimbus-jose-jwt (XC20P).
-dontwarn com.google.crypto.tink.subtle.XChaCha20Poly1305

# JNA & UniFFI (used by access-mechanism): libjnidispatch.so and JNA reflection
# look up JNA classes/fields (e.g. Pointer.peer) and Structure/Callback subclasses by name.
-dontwarn java.awt.**
-keep class com.sun.jna.** { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keep class * extends com.sun.jna.PointerType { *; }
-keep class * implements com.sun.jna.Callback { *; }
-keep class * implements com.sun.jna.Library { *; }
-keep class * implements com.sun.jna.NativeMapped { *; }

# ML Kit / firebase-components 16.1.0 only keeps ComponentRegistrar class names without
# <init>(), so R8 full mode strips the no-arg constructors used by ComponentDiscovery.
-keepclassmembers class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}