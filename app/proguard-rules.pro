# Keep WebView JS bridge methods intact
-keepclassmembers class com.bilispeed.app.web.BiliWebBridge {
    @android.webkit.JavascriptInterface <methods>;
}
