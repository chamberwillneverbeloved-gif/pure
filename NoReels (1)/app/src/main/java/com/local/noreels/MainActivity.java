package com.local.noreels;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import java.io.ByteArrayInputStream;

public class MainActivity extends Activity {
    private static final String HOME = "https://www.instagram.com/";
    private WebView web;
    private ValueCallback<Uri[]> picker;

    // Runs inside the page: stops in-app navigation to Reels and hides Reel posts.
    private static final String JS =
        "(function(){if(window.__nr)return;window.__nr=1;" +
        "var bad=/(\\/reels?(\\/|$))|(^\\/explore\\/?$)/;" +
        "function isBad(u){try{return bad.test(new URL(u,location.href).pathname)}catch(e){return false}}" +
        "['pushState','replaceState'].forEach(function(n){var o=history[n];" +
        "history[n]=function(s,t,u){if(u&&isBad(u)){location.replace('/');return;}return o.apply(this,arguments)}});" +
        "document.addEventListener('click',function(e){var a=e.target.closest&&e.target.closest('a[href]');" +
        "if(a&&isBad(a.href)){e.preventDefault();e.stopImmediatePropagation()}},true);" +
        "function clean(){document.querySelectorAll('a[href]').forEach(function(a){if(!isBad(a.href))return;" +
        "var music=a.href.indexOf('/reels/audio')>-1;" +
        "var box=(!music&&a.closest('article'))||a;box.style.setProperty('display','none','important')})}" +
        "new MutationObserver(clean).observe(document.documentElement,{childList:true,subtree:true});clean();})();";

    private static boolean isInstagram(Uri u) {
        String h = u.getHost();
        return "https".equals(u.getScheme()) && h != null
                && (h.equals("instagram.com") || h.endsWith(".instagram.com"));
    }

    private static boolean isReel(Uri u) {
        String p = u.getPath();
        return p != null && p.matches("(.*/reels?(/.*)?)|(/explore/?)");
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setFitsSystemWindows(true);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                return !isInstagram(u) || isReel(u);
            }
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String p = r.getUrl().getPath();
                if (p != null && p.contains("/clips/")) {
                    return new WebResourceResponse("text/plain", "utf-8",
                            new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            @Override
            public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
                if (isReel(Uri.parse(url))) v.loadUrl(HOME);
            }
            @Override
            public void onPageCommitVisible(WebView v, String url) { v.evaluateJavascript(JS, null); }
            @Override
            public void onPageFinished(WebView v, String url) { v.evaluateJavascript(JS, null); }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                try {
                    startActivityForResult(p.createIntent(), 1);
                } catch (Exception e) {
                    picker = null;
                    return false;
                }
                return true;
            }
        });
        web.loadUrl(HOME);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && picker != null) {
            picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            picker = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
