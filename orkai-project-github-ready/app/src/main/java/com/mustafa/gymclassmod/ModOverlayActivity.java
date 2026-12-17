package com.mustafa.gymclassmod;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.widget.FrameLayout;

public class ModOverlayActivity extends Activity {

    private WebView webView;
    private boolean menuOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Transparent fullscreen overlay
        getWindow().setFlags(
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        );

        webView = new WebView(this);
        FrameLayout layout = new FrameLayout(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        );
        layout.addView(webView, lp);
        setContentView(layout);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setDefaultTextEncodingName("utf-8");

        webView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        webView.loadUrl("file:///android_asset/modMenu.html");
    }

    /**
     * Y button on left controller triggers the mod menu.
     * KEYCODE_BUTTON_Y = 345 in Android gamepad mapping.
     */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_Y) {
            toggleMenu();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU) {
            toggleMenu();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void toggleMenu() {
        menuOpen = !menuOpen;
        webView.evaluateJavascript(
            "document.getElementById('modMenu').classList.toggle('open', " + menuOpen + ");",
            null
        );
    }
}