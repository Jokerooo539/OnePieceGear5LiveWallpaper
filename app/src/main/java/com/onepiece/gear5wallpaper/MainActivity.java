package com.onepiece.gear5wallpaper;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int PICK_WALLPAPER = 41;
    private static final String PREFS = "wallpaper_settings";
    private static final String WALLPAPERS = "custom_wallpapers";
    private static final String SELECTED = "selected_wallpaper";
    private SharedPreferences prefs;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 32, 28, 32);
        layout.setBackgroundColor(Color.rgb(7, 9, 20));

        TextView title = new TextView(this);
        title.setText("ONE PIECE  •  GEAR 5");
        title.setTextColor(Color.rgb(247, 212, 70));
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("Add your own pictures from your phone and switch between saved wallpapers. You can always return to the animated Gear 5 wallpaper.");
        info.setTextColor(Color.WHITE);
        info.setTextSize(16);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.setMargins(0, 24, 0, 24);
        layout.addView(info, ip);

        status = new TextView(this);
        status.setTextColor(Color.rgb(190, 205, 225));
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 0, 0, 20);
        layout.addView(status, sp);
        refreshStatus();

        Button add = new Button(this);
        add.setText("＋ ADD WALLPAPER FROM GALLERY");
        add.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.setType("image/*");
            pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(pick, PICK_WALLPAPER);
        });
        layout.addView(add, match());

        Button choose = new Button(this);
        choose.setText("CHOOSE SAVED WALLPAPER");
        choose.setOnClickListener(v -> showSavedWallpapers());
        layout.addView(choose, match());

        Button animated = new Button(this);
        animated.setText("USE ANIMATED GEAR 5");
        animated.setOnClickListener(v -> {
            prefs.edit().remove(SELECTED).apply();
            refreshStatus();
            openWallpaperPreview();
        });
        layout.addView(animated, match());

        Button preview = new Button(this);
        preview.setText("PREVIEW & SET WALLPAPER");
        preview.setOnClickListener(v -> openWallpaperPreview());
        LinearLayout.LayoutParams bp = match();
        bp.topMargin = 16;
        layout.addView(preview, bp);
        setContentView(layout);
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void refreshStatus() {
        String selected = prefs.getString(SELECTED, null);
        Set<String> saved = prefs.getStringSet(WALLPAPERS, new HashSet<>());
        status.setText("Saved wallpapers: " + saved.size() + (selected == null ? "\nActive: Animated Gear 5" : "\nActive: Your selected photo"));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) { }
            Set<String> saved = new HashSet<>(prefs.getStringSet(WALLPAPERS, new HashSet<>()));
            saved.add(uri.toString());
            prefs.edit().putStringSet(WALLPAPERS, saved).putString(SELECTED, uri.toString()).apply();
            refreshStatus();
            openWallpaperPreview();
        }
    }

    private void showSavedWallpapers() {
        Set<String> savedSet = prefs.getStringSet(WALLPAPERS, new HashSet<>());
        ArrayList<String> saved = new ArrayList<>(savedSet);
        if (saved.isEmpty()) {
            new AlertDialog.Builder(this).setMessage("No saved wallpapers yet. Tap Add Wallpaper From Gallery first.")
                .setPositiveButton("OK", null).show();
            return;
        }
        String[] labels = new String[saved.size()];
        for (int i = 0; i < saved.size(); i++) labels[i] = "Wallpaper " + (i + 1);
        new AlertDialog.Builder(this).setTitle("Choose a wallpaper").setItems(labels, (dialog, which) -> {
            prefs.edit().putString(SELECTED, saved.get(which)).apply();
            refreshStatus();
            openWallpaperPreview();
        }).setNegativeButton("Cancel", null).show();
    }

    private void openWallpaperPreview() {
        Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
        intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            new ComponentName(this, Gear5WallpaperService.class));
        startActivity(intent);
    }
}
