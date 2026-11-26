package com.example.dinemap;

import android.graphics.Insets;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        FrameLayout root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        root.setBackgroundColor(Palette.BACKGROUND);
        CinemaState state = new CinemaState();
        SeatMapView map = new SeatMapView(this, state);
        map.setOnSeatTap(seat -> {
            if (state.toggle(seat)) {
                map.invalidate();
            } else {
                Toast.makeText(this, seat.id + " · " + seat.status.label, Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(map);
    }
}
