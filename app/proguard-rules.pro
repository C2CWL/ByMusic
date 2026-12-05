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
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Keep readable stacks in diagnostic logs for this investigation branch.
-keepattributes SourceFile,LineNumberTable
-keep class com.sosauce.chocola.** { *; }
-keep class c2cw.bymusic.** { *; }

# JNI names for the opt-in enhanced audio build.
-keep class com.sosauce.chocola.core.data.audio.OboeBridge { native <methods>; }
# Media3 discovers this optional renderer by name. These rules match nothing in the base APK.
-keep class androidx.media3.decoder.ffmpeg.** { *; }
