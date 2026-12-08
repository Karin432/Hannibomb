# Keep JavaScript bridge methods visible to Android WebView.
-keepclassmembers class com.hannibomb.MainActivity$JsBridge { *; }
-keepclassmembers class com.hannibomb.MainActivity$GateBridge { *; }
