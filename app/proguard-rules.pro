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

# Preserve Firestore model classes mapped via DocumentSnapshot.toObject()
-keepclassmembers class com.example.firebase.** { *; }
-keep class com.example.firebase.** { *; }
-keep class com.example.data.** { *; }

# Keep Google Play Billing & AdMob classes
-keep class com.android.billingclient.** { *; }
-keep class com.google.android.gms.ads.** { *; }

# Preserve line numbers for Crashlytics / Play Console stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*
