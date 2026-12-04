package com.onepiece.gear5wallpaper;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.Gravity;
import android.graphics.Color;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
        info.setText("Set Luffy's Gear 5 animation as your live wallpaper. Touch the screen while previewing to awaken the glowing reveal.");
        info.setTextColor(Color.WHITE);
        info.setTextSize(16);
        info.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.setMargins(0, 24, 0, 32);
        layout.addView(info, ip);

        Button button = new Button(this);
        button.setText("PREVIEW & SET WALLPAPER");
        button.setOnClickListener(v -> {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this, Gear5WallpaperService.class));
            startActivity(intent);
        });
        layout.addView(button, new LinearLayout.LayoutParams(-1, -2));
        setContentView(layout);
    }
}
