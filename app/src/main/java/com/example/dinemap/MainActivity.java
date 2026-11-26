package com.example.dinemap;

import android.graphics.Insets;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public final class MainActivity extends AppCompatActivity {
    private CinemaState state;
    private SeatMapView map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.root);
        root.setBackgroundColor(Palette.BACKGROUND);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets safe = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return WindowInsets.CONSUMED;
        });

        state = new CinemaState();
        map = new SeatMapView(this, state);
        map.setOnSeatTap(this::onSeatTap);
        ((FrameLayout) findViewById(R.id.map_host)).addView(map, 0);
        addLegend("●", "Còn trống", Palette.AVAILABLE);
        addLegend("✓", "Đang chọn", Palette.SELECTED);
        addLegend("–", "Đã đặt", Palette.BOOKED);
        addLegend("×", "Bị khóa", Palette.LOCKED);
    }

    private void onSeatTap(Auditorium.Seat seat) {
        if (state.toggle(seat)) {
            map.invalidate();
        } else {
            Toast.makeText(this, seat.id + " · " + seat.status.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void addLegend(String symbol, String title, int color) {
        LinearLayout legend = findViewById(R.id.legend);
        TextView label = new TextView(this);
        SpannableString text = new SpannableString(symbol + "  " + title);
        text.setSpan(new ForegroundColorSpan(color), 0, symbol.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        label.setText(text);
        label.setContentDescription(title);
        label.setTextSize(12);
        label.setTextColor(Palette.MUTED);
        label.setGravity(android.view.Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMarginStart(dp(7));
        params.setMarginEnd(dp(7));
        legend.addView(label, params);
    }

    private int dp(float units) {
        return Math.round(units * getResources().getDisplayMetrics().density);
    }
}
