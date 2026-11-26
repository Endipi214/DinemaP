package com.example.dinemap;

import android.graphics.Insets;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.text.NumberFormat;
import java.util.Locale;

public final class MainActivity extends AppCompatActivity {
    private CinemaState state;
    private SeatMapView map;
    private BottomSheetBehavior<LinearLayout> sheetBehavior;
    private TextView summary;
    private LinearLayout selectionRows;
    private final NumberFormat currency = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("vi-VN"));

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
        if (savedInstanceState != null) {
            restoreSelection(savedInstanceState);
        }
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
        setupSelectionSheet(savedInstanceState);
        renderFilter();
        renderSelection();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray("selected", state.selected.stream().mapToInt(seat -> seat.index).toArray());
        outState.putInt("typeFilter", state.typeFilter == null ? -1 : state.typeFilter.ordinal());
        outState.putInt("statusFilter", state.statusFilter == null ? -1 : state.statusFilter.ordinal());
        outState.putBoolean("sheetExpanded", sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED);
    }

    private void restoreSelection(Bundle saved) {
        int[] selected = saved.getIntArray("selected");
        if (selected != null) {
            for (int index : selected) {
                if (index >= 0 && index < state.room.seats.size()) {
                    state.selected.add(state.room.seats.get(index));
                }
            }
        }
        int type = saved.getInt("typeFilter", -1);
        int status = saved.getInt("statusFilter", -1);
        state.typeFilter = type < 0 ? null : Auditorium.Type.values()[type];
        state.statusFilter = status < 0 ? null : Auditorium.Status.values()[status];
    }

    private void setupSelectionSheet(Bundle saved) {
        View region = findViewById(R.id.map_and_sheet);
        View mapHost = findViewById(R.id.map_host);
        LinearLayout sheet = findViewById(R.id.selection_sheet);
        View header = findViewById(R.id.sheet_header);
        View details = findViewById(R.id.selection_details);
        TextView action = findViewById(R.id.sheet_action);
        summary = findViewById(R.id.selection_summary);
        selectionRows = findViewById(R.id.selection_rows);
        sheetBehavior = BottomSheetBehavior.from(sheet);
        sheetBehavior.setFitToContents(true);

        OnBackPressedCallback collapseOnBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, collapseOnBack);

        Runnable refreshSheet = () -> {
            int sheetState = sheetBehavior.getState();
            boolean expanded = sheetState == BottomSheetBehavior.STATE_EXPANDED;
            action.setText(expanded ? R.string.collapse_selection : R.string.expand_selection);
            collapseOnBack.setEnabled(expanded);
            details.setImportantForAccessibility(sheetState == BottomSheetBehavior.STATE_COLLAPSED
                    ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        };
        header.setOnClickListener(view -> sheetBehavior.setState(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED));

        Runnable reserveMapSpace = () -> {
            int covered = Math.max(0, region.getHeight() - sheet.getTop());
            if (mapHost.getPaddingBottom() != covered) {
                mapHost.setPadding(0, 0, 0, covered);
            }
        };
        sheetBehavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View sheet, int newState) {
                refreshSheet.run();
                reserveMapSpace.run();
            }

            @Override
            public void onSlide(@NonNull View sheet, float slideOffset) {
                reserveMapSpace.run();
            }
        });
        region.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int height = Math.min(dp(320), (bottom - top) * 3 / 5);
            if (height > 0 && height != sheet.getLayoutParams().height) {
                sheet.getLayoutParams().height = height;
                sheet.requestLayout();
            }
            reserveMapSpace.run();
        });
        header.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                sheetBehavior.setPeekHeight(bottom - top));
        if (saved != null && saved.getBoolean("sheetExpanded")) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
        refreshSheet.run();
    }

    private void renderSelection() {
        int total = 0;
        selectionRows.removeAllViews();
        for (Auditorium.Seat seat : state.selected) {
            total += seat.type.price;
            addSelectionRow(seat);
        }
        if (state.selected.isEmpty()) {
            summary.setText(R.string.selection_empty);
            TextView empty = new TextView(this);
            empty.setText(R.string.selection_details_empty);
            empty.setTextColor(Palette.MUTED);
            empty.setPadding(dp(8), dp(12), dp(8), dp(12));
            selectionRows.addView(empty);
        } else {
            summary.setText(getString(R.string.selection_total, state.selected.size(), currency.format(total)));
        }
        map.refreshSeats();
    }

    private void addSelectionRow(Auditorium.Seat seat) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(3), 0, dp(3));
        selectionRows.addView(row);

        TextView locate = new TextView(this);
        locate.setText(seat.id + "  ·  " + seat.type.label + "  ·  " + currency.format(seat.type.price)
                + (state.matches(seat) ? "" : "\n" + getString(R.string.seat_outside_filter)));
        locate.setTextColor(Palette.TEXT);
        locate.setContentDescription(getString(R.string.locate_seat, locate.getText()));
        locate.setPadding(dp(8), dp(6), dp(4), dp(6));
        locate.setMinHeight(dp(48));
        locate.setGravity(Gravity.CENTER_VERTICAL);
        locate.setFocusable(true);
        android.util.TypedValue ripple = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        locate.setBackgroundResource(ripple.resourceId);
        locate.setOnClickListener(view -> map.focusSeat(seat));
        row.addView(locate, new LinearLayout.LayoutParams(0, -2, 1));

        MaterialButton remove = new MaterialButton(this, null,
                com.google.android.material.R.attr.borderlessButtonStyle);
        remove.setText(R.string.remove_seat_label);
        remove.setAllCaps(false);
        remove.setContentDescription(getString(R.string.remove_seat, seat.id));
        remove.setMinHeight(dp(48));
        remove.setOnClickListener(view -> {
            state.selected.remove(seat);
            renderSelection();
        });
        row.addView(remove, new LinearLayout.LayoutParams(-2, -2));
    }

    private void onSeatTap(Auditorium.Seat seat) {
        if (!state.matches(seat)) {
            return;
        }
        if (state.toggle(seat)) {
            renderSelection();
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
        renderSelection();
    }

    private void renderFilter() {
        String filter = state.filterLabel();
        int matches = state.matchCount();
        findViewById(R.id.filter_bar).setVisibility(filter.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.filter_label)).setText(filter + "  ·  " + matches + " ghế");
        findViewById(R.id.empty_filter).setVisibility(matches == 0 ? View.VISIBLE : View.GONE);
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
