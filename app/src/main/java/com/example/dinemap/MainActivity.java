package com.example.dinemap;

import android.graphics.Insets;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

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
        findViewById(R.id.filter_button).setOnClickListener(view -> showFilter());
        findViewById(R.id.clear_filter).setOnClickListener(view -> applyFilter(null, null));
        findViewById(R.id.reset_button).setOnClickListener(view -> map.reset());
        addLegend("●", "Còn trống", Palette.AVAILABLE);
        addLegend("✓", "Đang chọn", Palette.SELECTED);
        addLegend("–", "Đã đặt", Palette.BOOKED);
        addLegend("×", "Bị khóa", Palette.LOCKED);
    }

    private void onSeatTap(Auditorium.Seat seat) {
        if (!state.matches(seat)) {
            return;
        }
        if (state.toggle(seat)) {
            map.invalidate();
        } else {
            Toast.makeText(this, seat.id + " · " + seat.status.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showFilter() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(12), dp(24), dp(8));
        Auditorium.Type[] types = Auditorium.Type.values();
        Auditorium.Status[] statuses = Auditorium.Status.values();
        String[] typeLabels = new String[types.length + 1];
        String[] statusLabels = new String[statuses.length + 1];
        typeLabels[0] = "Tất cả loại ghế";
        statusLabels[0] = "Tất cả trạng thái";
        for (Auditorium.Type type : types) {
            typeLabels[type.ordinal() + 1] = "Ghế " + type.label;
        }
        for (Auditorium.Status status : statuses) {
            statusLabels[status.ordinal() + 1] = status.label;
        }
        Spinner typePicker = addFilterPicker(content, "Loại ghế", typeLabels,
                state.typeFilter == null ? 0 : state.typeFilter.ordinal() + 1);
        Spinner statusPicker = addFilterPicker(content, "Tình trạng đặt", statusLabels,
                state.statusFilter == null ? 0 : state.statusFilter.ordinal() + 1);
        new MaterialAlertDialogBuilder(this)
                .setTitle("Lọc ghế")
                .setView(content)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Áp dụng", (dialog, button) -> {
                    int type = typePicker.getSelectedItemPosition();
                    int status = statusPicker.getSelectedItemPosition();
                    applyFilter(type <= 0 ? null : types[type - 1],
                            status <= 0 ? null : statuses[status - 1]);
                }).show();
    }

    private Spinner addFilterPicker(LinearLayout container, String label, String[] choices, int index) {
        TextView heading = new TextView(this);
        Spinner spinner = new Spinner(this, Spinner.MODE_DROPDOWN);
        spinner.setId(View.generateViewId());
        heading.setText(label);
        heading.setLabelFor(spinner.getId());
        heading.setTextColor(Palette.MUTED);
        container.addView(heading);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setMinimumHeight(dp(48));
        spinner.setSelection(index);
        container.addView(spinner, new LinearLayout.LayoutParams(-1, dp(52)));
        return spinner;
    }

    private void applyFilter(Auditorium.Type type, Auditorium.Status status) {
        state.typeFilter = type;
        state.statusFilter = status;
        renderFilter();
    }

    private void renderFilter() {
        String filter = state.filterLabel();
        int matches = state.matchCount();
        findViewById(R.id.filter_bar).setVisibility(filter.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.filter_label)).setText(filter + "  ·  " + matches + " ghế");
        findViewById(R.id.empty_filter).setVisibility(matches == 0 ? View.VISIBLE : View.GONE);
        map.invalidate();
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
