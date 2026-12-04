package com.onepiece.gear5wallpaper;

import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebViewClient;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;

public class Gear5WallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine() { return new Gear5Engine(); }

    private class Gear5Engine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private WebView webView;
        private boolean pageReady = false;
        private boolean visible = false;
        private final Runnable render = new Runnable() {
            @Override public void run() {
                if (!visible) return;
                drawFrame();
                handler.postDelayed(this, 33);
            }
        };

        Gear5Engine() {
            setTouchEventsEnabled(true);
            webView = new WebView(Gear5WallpaperService.this);
            webView.setBackgroundColor(0xFF04060C);
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(false);
            settings.setAllowFileAccess(true);
            settings.setLoadsImagesAutomatically(true);
            settings.setOffscreenPreRaster(true);
            webView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) {
                    pageReady = true;
                    // requestAnimationFrame is commonly paused for off-screen WebViews.
                    // Use a timed frame loop so the canvas animation continues as wallpaper.
                    view.evaluateJavascript(
                        "window.requestAnimationFrame=function(cb){return setTimeout(function(){cb(performance.now())},33)};" +
                        "window.cancelAnimationFrame=function(id){clearTimeout(id)};", null);
                    view.invalidate();
                }
            });
            webView.loadUrl("file:///android_asset/index.html");
        }

        private void drawFrame() {
            if (!pageReady || webView == null) return;
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    int w = canvas.getWidth(), h = canvas.getHeight();
                    if (webView.getWidth() != w || webView.getHeight() != h) {
                        webView.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                        webView.layout(0, 0, w, h);
                    }
                    webView.invalidate();
                    webView.draw(canvas);
                }
            } catch (Throwable ignored) {
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }

        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            handler.removeCallbacks(render);
            if (visible) handler.post(render);
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            if (webView != null) {
                webView.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
                webView.layout(0, 0, width, height);
            }
            if (visible) { handler.removeCallbacks(render); handler.post(render); }
        }

        @Override public void onTouchEvent(MotionEvent event) {
            if (webView != null && pageReady) {
                MotionEvent copy = MotionEvent.obtain(event);
                webView.dispatchTouchEvent(copy);
                copy.recycle();
                webView.invalidate();
            }
            super.onTouchEvent(event);
        }

        @Override public void onDestroy() {
            visible = false;
            handler.removeCallbacks(render);
            if (webView != null) {
                webView.stopLoading();
                webView.destroy();
                webView = null;
            }
            super.onDestroy();
        }
    }
}
