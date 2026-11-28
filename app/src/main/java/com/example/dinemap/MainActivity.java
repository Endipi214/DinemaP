package com.example.dinemap;

import android.content.res.Configuration;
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
import android.widget.ImageButton;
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
    private static final String MULTIPLE_SEATS = "multipleSeats";
    private static final String BOOKING_CONFIRMED = "bookingConfirmed";
    private CinemaState state;
    private SeatMapView map;
    private BottomSheetBehavior<LinearLayout> sheetBehavior;
    private TextView summary;
    private LinearLayout selectionRows;
    private OnBackPressedCallback modeBack;
    private Runnable resizeSheet;
    private boolean bookingConfirmed;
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
        state.multipleSeats = getPreferences(MODE_PRIVATE).getBoolean(MULTIPLE_SEATS, false);
        if (savedInstanceState != null) {
            restoreSelection(savedInstanceState);
        }
        map = new SeatMapView(this, state);
        map.setOnSeatTap(this::onSeatTap);
        map.setOnAreaTap(this::chooseArea);
        ((FrameLayout) findViewById(R.id.map_host)).addView(map, 0);
        findViewById(R.id.filter_button).setOnClickListener(view -> showFilter());
        findViewById(R.id.clear_filter).setOnClickListener(view -> applyFilter(null, null));
        findViewById(R.id.reset_button).setOnClickListener(view -> map.reset());
        findViewById(R.id.mode_navigation).setOnClickListener(view -> leaveMode());
        findViewById(R.id.seat_view_button).setOnClickListener(view -> showSeatView());
        findViewById(R.id.confirm_booking).setOnClickListener(view -> showBookingSuccess());
        addLegend(R.id.legend, "●", "Còn trống", Palette.AVAILABLE);
        addLegend(R.id.legend, "✓", "Đang chọn", Palette.SELECTED);
        addLegend(R.id.legend, "–", "Đã đặt", Palette.BOOKED);
        addLegend(R.id.legend, "×", "Bị khóa", Palette.LOCKED);
        for (Auditorium.Type type : Auditorium.Type.values()) {
            addLegend(R.id.area_legend, "□", type.label, Palette.areaColor(type));
        }
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            ((LinearLayout) findViewById(R.id.legend_rows)).setOrientation(LinearLayout.HORIZONTAL);
        }
        setupSelectionSheet(savedInstanceState);
        modeBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (state.viewer == null && sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED) {
                    sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                } else {
                    leaveMode();
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, modeBack);
        renderMode();
        map.updateViewer();
        renderSelection();
        if (savedInstanceState != null && savedInstanceState.getBoolean(BOOKING_CONFIRMED)) {
            showBookingSuccess();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntArray("selected", state.selected.stream().mapToInt(seat -> seat.index).toArray());
        outState.putBoolean(MULTIPLE_SEATS, state.multipleSeats);
        outState.putInt("typeFilter", state.typeFilter == null ? -1 : state.typeFilter.ordinal());
        outState.putInt("statusFilter", state.statusFilter == null ? -1 : state.statusFilter.ordinal());
        outState.putInt("area", state.area == null ? -1 : state.area.index);
        outState.putInt("previewSeat", state.previewSeat == null ? -1 : state.previewSeat.index);
        outState.putInt("viewer", state.viewer == null ? -1 : state.viewer.index);
        outState.putFloat("lookYaw", state.lookYaw);
        outState.putFloat("lookPitch", state.lookPitch);
        outState.putBoolean("sheetExpanded", sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED);
        outState.putBoolean(BOOKING_CONFIRMED, bookingConfirmed);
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
        state.setMultipleSeats(saved.getBoolean(MULTIPLE_SEATS, state.multipleSeats || state.selected.size() > 1));
        int type = saved.getInt("typeFilter", -1);
        int status = saved.getInt("statusFilter", -1);
        state.typeFilter = type < 0 ? null : Auditorium.Type.values()[type];
        state.statusFilter = status < 0 ? null : Auditorium.Status.values()[status];
        int area = saved.getInt("area", -1);
        if (area >= 0 && area < state.room.areas.size()) {
            state.area = state.room.areas.get(area);
            state.previewSeat = restoreActiveSeat(saved.getInt("previewSeat", -1));
            state.viewer = restoreActiveSeat(saved.getInt("viewer", -1));
            state.lookYaw = saved.getFloat("lookYaw");
            state.lookPitch = saved.getFloat("lookPitch");
        }
    }

    private Auditorium.Seat restoreActiveSeat(int index) {
        if (index < 0 || index >= state.room.seats.size()) {
            return null;
        }
        Auditorium.Seat seat = state.room.seats.get(index);
        return seat.area == state.area && state.isSelected(seat) ? seat : null;
    }

    private void chooseArea(Auditorium.Area area) {
        state.area = area;
        state.previewSeat = null;
        renderMode();
        renderSelection();
        map.reset();
    }

    private void leaveMode() {
        if (state.viewer != null) {
            state.viewer = null;
            renderMode();
            map.updateViewer();
        } else {
            chooseArea(null);
        }
    }

    private void showSeatView() {
        if (state.previewSeat != null && state.isSelected(state.previewSeat)) {
            state.viewer = state.previewSeat;
            state.lookYaw = 0;
            state.lookPitch = 0;
            renderMode();
            map.updateViewer();
        }
    }

    private void showBookingSuccess() {
        if (bookingConfirmed || state.selected.isEmpty()) {
            return;
        }
        bookingConfirmed = true;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.booking_success)
                .setMessage(summary.getText())
                .setCancelable(false)
                .setPositiveButton(R.string.booking_done, (dialog, button) -> {
                    bookingConfirmed = false;
                    state.selected.clear();
                    state.typeFilter = null;
                    state.statusFilter = null;
                    state.viewer = null;
                    sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
                    map.updateViewer();
                    chooseArea(null);
                })
                .show();
    }

    private void renderMode() {
        boolean viewing = state.viewer != null;
        boolean overview = state.area == null;
        TextView modeTitle = findViewById(R.id.mode_title);
        modeTitle.setVisibility(overview ? View.GONE : View.VISIBLE);
        if (viewing) {
            modeTitle.setText(getString(R.string.seat_view_title, state.viewer.id));
        } else if (!overview) {
            modeTitle.setText(state.area.type.label);
        }
        findViewById(R.id.mode_navigation).setVisibility(overview ? View.GONE : View.VISIBLE);
        int controls = viewing ? View.GONE : View.VISIBLE;
        findViewById(R.id.filter_button).setVisibility(controls);
        ((MaterialButton) findViewById(R.id.reset_button))
                .setText(viewing ? R.string.look_at_screen : R.string.reset_view);
        findViewById(R.id.legend_container).setVisibility(controls);
        findViewById(R.id.area_legend).setVisibility(overview ? View.VISIBLE : View.GONE);
        findViewById(R.id.selection_mode_button).setVisibility(controls);
        findViewById(R.id.selection_details).setVisibility(controls);
        sheetBehavior.setDraggable(!viewing);
        resizeSheet.run();
        modeBack.setEnabled(state.area != null);
        renderFilter();
        renderSelectionControls();
    }

    private void renderSelectionControls() {
        boolean hasSelection = !state.selected.isEmpty();
        boolean expandable = hasSelection && state.viewer == null;
        View header = findViewById(R.id.sheet_header);
        header.setClickable(expandable);
        header.setFocusable(expandable);
        findViewById(R.id.sheet_action).setVisibility(expandable ? View.VISIBLE : View.GONE);
        findViewById(R.id.confirm_booking).setVisibility(hasSelection ? View.VISIBLE : View.GONE);
        View preview = findViewById(R.id.seat_view_button);
        boolean show = state.viewer == null && state.previewSeat != null && state.isSelected(state.previewSeat);
        if (show) {
            String label = getString(R.string.seat_view_action, state.previewSeat.id);
            preview.setContentDescription(label);
            preview.setTooltipText(label);
        }
        preview.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void setupSelectionSheet(Bundle saved) {
        View region = findViewById(R.id.map_and_sheet);
        View mapHost = findViewById(R.id.map_host);
        LinearLayout sheet = findViewById(R.id.selection_sheet);
        View header = findViewById(R.id.sheet_header);
        View details = findViewById(R.id.selection_details);
        ImageButton action = findViewById(R.id.sheet_action);
        summary = findViewById(R.id.selection_summary);
        selectionRows = findViewById(R.id.selection_rows);
        sheetBehavior = BottomSheetBehavior.from(sheet);
        sheetBehavior.setFitToContents(true);
        findViewById(R.id.selection_mode_button).setOnClickListener(view -> showSelectionMode());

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
            String label = getString(expanded ? R.string.collapse_selection : R.string.expand_selection);
            action.setContentDescription(label);
            action.setImageResource(expanded ? R.drawable.ic_collapse_sheet : R.drawable.ic_expand_sheet);
            collapseOnBack.setEnabled(expanded);
            details.setImportantForAccessibility(sheetState == BottomSheetBehavior.STATE_COLLAPSED
                    ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    : View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        };
        View.OnClickListener toggleSheet = view -> sheetBehavior.setState(
                sheetBehavior.getState() == BottomSheetBehavior.STATE_EXPANDED
                        ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED);
        header.setOnClickListener(toggleSheet);
        action.setOnClickListener(toggleSheet);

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
        resizeSheet = () -> {
            int headerHeight = header.getMeasuredHeight();
            int visibleHeight = headerHeight + selectionRows.getMeasuredHeight()
                    + details.getPaddingTop() + details.getPaddingBottom();
            int height = state.viewer != null ? headerHeight
                    : Math.max(headerHeight, Math.min(Math.min(dp(320), region.getHeight() * 3 / 5), visibleHeight));
            if (height > 0 && height != sheet.getLayoutParams().height) {
                sheet.getLayoutParams().height = height;
                sheet.requestLayout();
            }
        };
        region.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            resizeSheet.run();
            reserveMapSpace.run();
        });
        sheet.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                sheet.post(reserveMapSpace));
        selectionRows.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                resizeSheet.run());
        header.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            sheetBehavior.setPeekHeight(bottom - top);
            resizeSheet.run();
        });
        if (saved != null && saved.getBoolean("sheetExpanded")) {
            sheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
        }
        refreshSheet.run();
    }

    private void renderSelection() {
        MaterialButton mode = findViewById(R.id.selection_mode_button);
        int label = state.multipleSeats ? R.string.select_multiple : R.string.select_single;
        mode.setText(label);
        mode.setContentDescription(getString(R.string.current_selection_mode, getString(label)));
        int total = 0;
        selectionRows.removeAllViews();
        for (Auditorium.Seat seat : state.selected) {
            total += seat.type.price;
            addSelectionRow(seat);
        }
        if (state.selected.isEmpty()) {
            summary.setText(R.string.selection_empty);
            sheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        } else {
            summary.setText(getString(R.string.selection_total, state.selected.size(), currency.format(total)));
        }
        renderSelectionControls();
        map.refreshSeats();
    }

    private void showSelectionMode() {
        String[] labels = {getString(R.string.select_single), getString(R.string.select_multiple)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.selection_mode_title)
                .setSingleChoiceItems(labels, state.multipleSeats ? 1 : 0, (dialog, index) -> {
                    state.setMultipleSeats(index == 1);
                    getPreferences(MODE_PRIVATE).edit().putBoolean(MULTIPLE_SEATS, state.multipleSeats).apply();
                    if (!state.isSelected(state.previewSeat)) {
                        state.previewSeat = null;
                        for (Auditorium.Seat seat : state.selected) {
                            if (seat.area == state.area) {
                                state.previewSeat = seat;
                            }
                        }
                    }
                    renderSelection();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.cancel_selection_mode, null)
                .show();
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
        locate.setOnClickListener(view -> {
            state.area = seat.area;
            state.previewSeat = seat;
            renderMode();
            map.focusSeat(seat);
        });
        row.addView(locate, new LinearLayout.LayoutParams(0, -2, 1));

        MaterialButton remove = new MaterialButton(this, null,
                com.google.android.material.R.attr.borderlessButtonStyle);
        remove.setText(R.string.remove_seat_label);
        remove.setAllCaps(false);
        remove.setContentDescription(getString(R.string.remove_seat, seat.id));
        remove.setMinHeight(dp(48));
        remove.setOnClickListener(view -> {
            state.selected.remove(seat);
            if (state.previewSeat == seat) {
                state.previewSeat = null;
            }
            renderSelection();
        });
        row.addView(remove, new LinearLayout.LayoutParams(-2, -2));
    }

    private void onSeatTap(Auditorium.Seat seat) {
        if (seat.area != state.area || !state.matches(seat)) {
            return;
        }
        if (state.toggle(seat)) {
            if (state.isSelected(seat)) {
                state.previewSeat = seat;
            } else if (state.previewSeat == seat) {
                state.previewSeat = null;
            }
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
        boolean show = state.viewer == null && !filter.isEmpty();
        findViewById(R.id.filter_bar).setVisibility(show ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.filter_label)).setText(filter + "  ·  " + matches + " ghế");
        findViewById(R.id.empty_filter).setVisibility(show && matches == 0 ? View.VISIBLE : View.GONE);
    }

    private void addLegend(int legendId, String symbol, String title, int color) {
        LinearLayout legend = findViewById(legendId);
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
