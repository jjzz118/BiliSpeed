# Keep annotations required by Android WebView JS bridge
-keepattributes *Annotation*

# Keep WebView JS bridge class and @JavascriptInterface methods intact under R8
-keep class com.bilispeed.app.web.BiliWebBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
