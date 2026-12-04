package com.onepiece.gear5wallpaper;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.graphics.Canvas;

public class Gear5WallpaperService extends WallpaperService {
    private static final long FRAME_DELAY_MS = 33L; // Stable 30 FPS target.

    @Override
    public Engine onCreateEngine() {
        return new Gear5Engine();
    }

    private final class Gear5Engine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private WebView webView;
        private boolean pageReady;
        private boolean visible;
        private boolean destroyed;
        private int surfaceWidth;
        private int surfaceHeight;

        private final Runnable render = new Runnable() {
            @Override public void run() {
                if (!visible || destroyed) return;
                drawFrame();
                handler.postDelayed(this, FRAME_DELAY_MS);
            }
        };

        Gear5Engine() {
            setTouchEventsEnabled(true);
            webView = new WebView(Gear5WallpaperService.this);
            webView.setBackgroundColor(0xFF04060C);
            // Wallpaper surfaces support hardware canvases on Android 8+.
            webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            webView.setVerticalScrollBarEnabled(false);
            webView.setHorizontalScrollBarEnabled(false);

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(false);
            settings.setAllowFileAccess(true);
            settings.setLoadsImagesAutomatically(true);
            settings.setBlockNetworkLoads(true); // The artwork is embedded; remote fonts are optional.
            settings.setSupportZoom(false);
            settings.setBuiltInZoomControls(false);
            settings.setDisplayZoomControls(false);
            settings.setOffscreenPreRaster(false);

            webView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) {
                    if (destroyed) return;
                    // Keep the animation ticking even when WebView is not attached to a window.
                    view.evaluateJavascript(
                        "window.requestAnimationFrame=function(cb){return setTimeout(function(){cb(performance.now())},33)};" +
                        "window.cancelAnimationFrame=function(id){clearTimeout(id)};", null);
                    pageReady = true;
                    view.invalidate();
                }
            });
            webView.loadUrl("file:///android_asset/index.html");
        }

        private void layoutWebView(int width, int height) {
            if (webView == null || width <= 0 || height <= 0) return;
            if (surfaceWidth == width && surfaceHeight == height) return;
            surfaceWidth = width;
            surfaceHeight = height;
            webView.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            webView.layout(0, 0, width, height);
        }

        private void drawFrame() {
            if (!pageReady || webView == null || destroyed) return;

            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    try {
                        canvas = holder.lockHardwareCanvas();
                    } catch (RuntimeException hardwareCanvasUnavailable) {
                        canvas = holder.lockCanvas();
                    }
                } else {
                    canvas = holder.lockCanvas();
                }

                if (canvas != null) {
                    layoutWebView(canvas.getWidth(), canvas.getHeight());
                    canvas.drawColor(0xFF04060C);
                    webView.draw(canvas);
                }
            } catch (RuntimeException ignored) {
                // The surface can be recreated while Android is changing wallpapers.
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (RuntimeException ignored) { }
                }
            }
        }

        @Override public void onVisibilityChanged(boolean isVisible) {
            visible = isVisible;
            handler.removeCallbacks(render);
            if (visible && !destroyed) handler.post(render);
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            layoutWebView(width, height);
            if (visible) {
                handler.removeCallbacks(render);
                handler.post(render);
            }
        }

        @Override public void onTouchEvent(MotionEvent event) {
            if (webView != null && pageReady && !destroyed) {
                // Do not queue a second redraw for every finger event; the frame loop handles it.
                MotionEvent copy = MotionEvent.obtainNoHistory(event);
                try {
                    webView.dispatchTouchEvent(copy);
                } finally {
                    copy.recycle();
                }
            }
            super.onTouchEvent(event);
        }

        @Override public void onDestroy() {
            destroyed = true;
            visible = false;
            pageReady = false;
            handler.removeCallbacksAndMessages(null);
            if (webView != null) {
                webView.stopLoading();
                webView.setWebViewClient(null);
                webView.destroy();
                webView = null;
            }
            super.onDestroy();
        }
    }
}
