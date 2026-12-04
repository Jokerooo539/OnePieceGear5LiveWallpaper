package com.onepiece.gear5wallpaper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;

public class Gear5WallpaperService extends WallpaperService {
    private static final long FRAME_DELAY_MS = 33L;
    private static final String PREFS = "wallpaper_settings";
    private static final String SELECTED = "selected_wallpaper";

    @Override public Engine onCreateEngine() { return new Gear5Engine(); }

    private final class Gear5Engine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private WebView webView;
        private Bitmap customBitmap;
        private String loadedUri;
        private boolean pageReady, visible, destroyed;
        private int surfaceWidth, surfaceHeight;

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
            webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            webView.setVerticalScrollBarEnabled(false);
            webView.setHorizontalScrollBarEnabled(false);
            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(false);
            settings.setAllowFileAccess(true);
            settings.setLoadsImagesAutomatically(true);
            settings.setBlockNetworkLoads(true);
            settings.setSupportZoom(false);
            settings.setBuiltInZoomControls(false);
            settings.setDisplayZoomControls(false);
            webView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView view, String url) {
                    if (destroyed) return;
                    pageReady = true;
                    view.invalidate();
                }
            });
            webView.loadUrl("file:///android_asset/index.html");
        }

        private String selectedUri() {
            return getSharedPreferences(PREFS, MODE_PRIVATE).getString(SELECTED, null);
        }

        private void loadCustomImage(String uri) {
            if (uri == null || uri.equals(loadedUri)) return;
            if (customBitmap != null) customBitmap.recycle();
            customBitmap = null;
            loadedUri = uri;
            try (InputStream in = getContentResolver().openInputStream(Uri.parse(uri))) {
                if (in != null) customBitmap = BitmapFactory.decodeStream(in);
            } catch (Exception ignored) { }
        }

        private void layoutWebView(int width, int height) {
            if (webView == null || width <= 0 || height <= 0) return;
            if (surfaceWidth == width && surfaceHeight == height) return;
            surfaceWidth = width;
            surfaceHeight = height;
            webView.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            webView.layout(0, 0, width, height);
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas == null) return;
                String uri = selectedUri();
                if (uri != null) {
                    loadCustomImage(uri);
                    canvas.drawColor(0xFF000000);
                    if (customBitmap != null) {
                        int cw = canvas.getWidth(), ch = canvas.getHeight();
                        float scale = Math.max((float) cw / customBitmap.getWidth(), (float) ch / customBitmap.getHeight());
                        int dw = Math.round(customBitmap.getWidth() * scale);
                        int dh = Math.round(customBitmap.getHeight() * scale);
                        int left = (cw - dw) / 2, top = (ch - dh) / 2;
                        canvas.drawBitmap(customBitmap, null, new Rect(left, top, left + dw, top + dh), null);
                    }
                } else if (pageReady && webView != null && !destroyed) {
                    layoutWebView(canvas.getWidth(), canvas.getHeight());
                    canvas.drawColor(0xFF04060C);
                    webView.draw(canvas);
                } else {
                    canvas.drawColor(0xFF04060C);
                }
            } catch (RuntimeException ignored) {
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas); } catch (RuntimeException ignored) { }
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
            if (visible) { handler.removeCallbacks(render); handler.post(render); }
        }

        @Override public void onTouchEvent(MotionEvent event) {
            if (selectedUri() == null && webView != null && pageReady && !destroyed) {
                MotionEvent copy = MotionEvent.obtainNoHistory(event);
                try { webView.dispatchTouchEvent(copy); } finally { copy.recycle(); }
            }
            super.onTouchEvent(event);
        }

        @Override public void onDestroy() {
            destroyed = true;
            visible = false;
            pageReady = false;
            handler.removeCallbacksAndMessages(null);
            if (customBitmap != null) { customBitmap.recycle(); customBitmap = null; }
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
