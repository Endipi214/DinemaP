package com.example.dinemap;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withSpinnerText;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SeatSelectionTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final UiAutomation automation = instrumentation.getUiAutomation();
    private final Auditorium room = new Auditorium();
    private final boolean demo = "true".equals(InstrumentationRegistry.getArguments().getString("demo"));

    @Test
    public void projectedAisleAndSeatStaySeparateAtOverviewAndCloseRange() {
        CinemaState state = new CinemaState();
        CinemaScene scene = new CinemaScene(state);
        MapViewport viewport = new MapViewport(state.room.width, state.room.height);
        Auditorium.Seat seat = state.room.seats.get(103);
        float[] point = new float[2];
        float[] surface = new float[3];
        for (float direction : new float[]{0, 1}) {
            float x = direction == 0 ? state.room.width / 2 : seat.area.centerX();
            float y = direction == 0 ? state.room.height / 2 : seat.area.centerY();
            scene.map(direction == 0 ? 1 : 3, direction, x, y, viewport);
            float[] seatCenter = scene.chair(seat).marker;
            assertSame(seat, scene.hit(seatCenter[0], seatCenter[1]));
            scene.unprojectAnchor(seatCenter[0], seatCenter[1], surface);
            scene.project(surface[0], surface[1], surface[2], point);
            assertEquals(seatCenter[0], point[0], 0.01f);
            assertEquals(seatCenter[1], point[1], 0.01f);
            scene.project(state.room.aisleCenters[0], seat.y + 9, CinemaModels.floorHeight(seat.row), point);
            assertNull(scene.hit(point[0], point[1]));
        }
    }

    @Test
    public void seatSelectionSurvivesFilteringResetAndRotation() {
        automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            assertRoomBrand(scenario);
            scenario.onActivity(activity -> {
                View map = ((FrameLayout) activity.findViewById(R.id.map_host)).getChildAt(0);
                AccessibilityNodeInfo.CollectionInfo grid = map.getAccessibilityNodeProvider()
                        .createAccessibilityNodeInfo(View.NO_ID).getCollectionInfo();
                assertEquals(Auditorium.Type.values().length, grid.getRowCount());
                assertEquals(Auditorium.BLOCKS.length, grid.getColumnCount());
                for (Auditorium.Area area : room.areas) {
                    int id = room.seats.size() + area.index;
                    AccessibilityNodeInfo node = map.getAccessibilityNodeProvider().createAccessibilityNodeInfo(id);
                    assertEquals(area.type.label, node.getText().toString());
                    assertEquals(area.type.ordinal(), node.getCollectionItemInfo().getRowIndex());
                    assertEquals(area.index % Auditorium.BLOCKS.length, node.getCollectionItemInfo().getColumnIndex());
                }
            });
            onView(withId(R.id.mode_title)).check(matches(not(isDisplayed())));
            onView(withId(R.id.selection_summary)).check(matches(withText(R.string.selection_empty)));
            pauseForDemo("overview");
            selectMode(R.string.select_multiple);

            tap(nodeBounds(scenario, room.seats.size() + 4));
            SystemClock.sleep(900);
            onView(withId(R.id.mode_title)).check(matches(allOf(isDisplayed(), withText("VIP"))));
            assertRoomBrand(scenario);
            assertAreaCentered(scenario, room.areas.get(4));
            pauseForDemo("area");

            Rect initial = seatBounds(scenario, "G08");
            pinchOut(initial.centerX(), initial.centerY());
            Rect zoomed = seatBounds(scenario, "G08");
            assertTrue("Pinch " + initial + " → " + zoomed, zoomed.width() > initial.width() * 1.2f);
            assertRoomBrand(scenario);
            pauseForDemo("pinch");

            swipe(zoomed.centerX(), zoomed.centerY(), zoomed.centerX() - zoomed.width(), zoomed.centerY());
            Rect panned = seatBounds(scenario, "G08");
            assertTrue("Pan " + zoomed + " → " + panned, panned.centerX() < zoomed.centerX());
            tap(panned);
            tap(seatBounds(scenario, "G09"));
            assertSummary("2 ghế");
            pauseForDemo("pan_and_select");

            onView(withId(R.id.sheet_action)).perform(click());
            SystemClock.sleep(600);
            onView(withText(startsWith("G08"))).perform(click());
            SystemClock.sleep(900);
            assertTrue(seatBounds(scenario, "G08").width() > initial.width());
            pauseForDemo("locate");

            onView(withContentDescription("Xem góc nhìn G08")).perform(click());
            onView(withId(R.id.mode_title)).check(matches(allOf(isDisplayed(), withText("Góc nhìn ghế G08"))));
            assertRoomBrand(scenario);
            pauseForDemo("seat_view");
            Rect field = mapBounds(scenario);
            int[] straight = sampleView(field);
            int left = field.left + field.width() / 5;
            int right = field.right - field.width() / 5;
            swipe(right, field.centerY(), left, field.centerY());
            assertFalse(Arrays.equals(straight, sampleView(field)));
            pauseForDemo("look_right");
            swipe(left, field.centerY(), right, field.centerY());
            swipe(left, field.centerY(), right, field.centerY());
            assertFalse(Arrays.equals(straight, sampleView(field)));
            pauseForDemo("look_left");
            onView(withId(R.id.reset_button)).check(matches(withText(R.string.look_at_screen))).perform(click());
            assertArrayEquals(straight, sampleView(field));
            onView(withContentDescription(R.string.back)).perform(click());
            onView(withId(R.id.mode_title)).check(matches(withText("VIP")));
            assertSummary("2 ghế");
            pauseForDemo("return_area");

            onView(withContentDescription("Bỏ ghế G09")).perform(click());
            assertSummary("1 ghế");
            pauseForDemo("remove");

            onView(withId(R.id.filter_button)).perform(click());
            onView(withSpinnerText("Tất cả loại ghế")).perform(click());
            onData(equalTo("Ghế Đôi")).inRoot(isPlatformPopup()).perform(click());
            onView(withSpinnerText("Tất cả trạng thái")).perform(click());
            onData(equalTo("Bị khóa")).inRoot(isPlatformPopup()).perform(click());
            pauseForDemo("filter_options");
            onView(withText("Áp dụng")).perform(click());
            onView(withId(R.id.empty_filter)).check(matches(isDisplayed()));
            onView(withText(containsString("Ngoài bộ lọc"))).check(matches(isDisplayed()));
            assertSummary("1 ghế");
            pauseForDemo("filter_empty");

            onView(withId(R.id.reset_button)).perform(click());
            SystemClock.sleep(900);
            assertTrue(seatBounds(scenario, "G08").width() < panned.width());
            onView(withId(R.id.empty_filter)).check(matches(isDisplayed()));
            onView(withId(R.id.mode_title)).check(matches(withText("VIP")));
            assertSummary("1 ghế");
            pauseForDemo("reset");

            automation.setRotation(UiAutomation.ROTATION_FREEZE_90);
            SystemClock.sleep(1000);
            scenario.onActivity(activity -> assertEquals(Configuration.ORIENTATION_LANDSCAPE,
                    activity.getResources().getConfiguration().orientation));
            onView(withId(R.id.empty_filter)).check(matches(isDisplayed()));
            onView(withId(R.id.sheet_action)).check(matches(withContentDescription(R.string.collapse_selection)));
            assertSummary("1 ghế");
            pauseForDemo("rotation");

            onView(withId(R.id.clear_filter)).perform(click());
            onView(withId(R.id.sheet_action)).perform(click());
            SystemClock.sleep(600);
            onView(withId(R.id.sheet_action)).check(matches(withContentDescription(R.string.expand_selection)));
            assertSummary("1 ghế");
            pauseForDemo("clear_filter");

            tap(seatBounds(scenario, "G08"));
            onView(withId(R.id.selection_summary)).check(matches(withText(R.string.selection_empty)));
            pauseForDemo("deselect");
        } finally {
            automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        }
    }

    @Test
    public void selectionModeAndVerticalDragWorkAtCornerCoupleSeats() {
        automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            selectMode(R.string.select_single);
            tap(nodeBounds(scenario, room.seats.size() + 6));
            SystemClock.sleep(900);
            tap(seatBounds(scenario, "K01"));
            tap(seatBounds(scenario, "K02"));
            assertSummary("1 ghế");
            onView(withContentDescription("Xem góc nhìn K02")).check(matches(isDisplayed()));

            selectMode(R.string.select_multiple);
            tap(seatBounds(scenario, "K01"));
            assertSummary("2 ghế");
            selectMode(R.string.select_single);
            assertSummary("1 ghế");
            onView(withContentDescription("Xem góc nhìn K01")).check(matches(isDisplayed()));
            tap(seatBounds(scenario, "K02"));
            scenario.recreate();
            onView(withId(R.id.selection_mode_button)).check(matches(withText(R.string.select_single)));
            assertSummary("1 ghế");
            onView(withContentDescription("Xem góc nhìn K02")).perform(click());

            Rect field = mapBounds(scenario);
            int[] straight = sampleView(field);
            pauseForDemo("corner_straight");
            swipe(field.centerX(), field.bottom - field.height() / 6, field.centerX(), field.top + field.height() / 6);
            int[] lowerLimit = sampleView(field);
            assertFalse(Arrays.equals(straight, lowerLimit));
            swipe(field.centerX(), field.bottom - field.height() / 6, field.centerX(), field.top + field.height() / 6);
            assertArrayEquals(lowerLimit, sampleView(field));
            pauseForDemo("corner_limit");
            onView(withId(R.id.reset_button)).perform(click());
            assertArrayEquals(straight, sampleView(field));
        }
    }

    @Test
    public void verticalSwipesMoveTheScreenInTheFingerDirectionAtJ03() {
        automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            tap(nodeBounds(scenario, room.seats.size() + 7));
            SystemClock.sleep(900);
            tap(seatBounds(scenario, "J03"));
            onView(withContentDescription("Xem góc nhìn J03")).perform(click());
            Rect field = mapBounds(scenario);
            int startY = screenPosition(field);
            pauseForDemo("j03_level");

            int travel = field.width() / 8;
            swipe(field.centerX(), field.centerY() + travel, field.centerX(), field.centerY());
            assertTrue(screenPosition(field) < startY - 12);
            swipe(field.centerX(), field.bottom - field.height() / 6, field.centerX(), field.top + field.height() / 6);
            pauseForDemo("j03_down");

            onView(withId(R.id.reset_button)).perform(click());
            swipe(field.centerX(), field.centerY() - travel, field.centerX(), field.centerY());
            assertTrue(screenPosition(field) > startY + 12);
            swipe(field.centerX(), field.top + field.height() / 6, field.centerX(), field.bottom - field.height() / 6);
            pauseForDemo("j03_up");
        }
    }

    @Test
    public void confirmsFromOverviewAreaAndSeatViewWithoutChangingSeatStatus() {
        automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.confirm_booking)).check(matches(not(isDisplayed())));
            for (String screen : new String[]{"area", "overview", "seat view"}) {
                tap(nodeBounds(scenario, room.seats.size() + 6));
                SystemClock.sleep(900);
                tap(seatBounds(scenario, "K02"));
                assertSummary("1 ghế");
                if (screen.equals("overview")) {
                    onView(withContentDescription(R.string.back)).perform(click());
                    onView(withId(R.id.mode_title)).check(matches(not(isDisplayed())));
                } else if (screen.equals("seat view")) {
                    onView(withContentDescription("Xem góc nhìn K02")).perform(click());
                    onView(withId(R.id.mode_title)).check(matches(withText("Góc nhìn ghế K02")));
                }
                onView(withId(R.id.confirm_booking)).perform(click());
                onView(withText(R.string.booking_success)).inRoot(isDialog()).check(matches(isDisplayed()));
                if (screen.equals("seat view")) {
                    scenario.recreate();
                    onView(withText(R.string.booking_success)).inRoot(isDialog()).check(matches(isDisplayed()));
                }
                onView(withText(R.string.booking_done)).inRoot(isDialog()).perform(click());
                SystemClock.sleep(900);
                onView(withId(R.id.mode_title)).check(matches(not(isDisplayed())));
                onView(withId(R.id.confirm_booking)).check(matches(not(isDisplayed())));
                onView(withId(R.id.selection_summary)).check(matches(withText(R.string.selection_empty)));
            }
            tap(nodeBounds(scenario, room.seats.size() + 6));
            SystemClock.sleep(900);
            tap(seatBounds(scenario, "K02"));
            assertSummary("1 ghế");
        }
    }

    private int screenPosition(Rect field) {
        SystemClock.sleep(240);
        Bitmap frame = automation.takeScreenshot();
        Bitmap image = frame.copy(Bitmap.Config.ARGB_8888, false);
        int total = 0;
        int hits = 0;
        for (int y = field.top + 10; y < field.bottom - 10; y += 12) {
            for (int x = field.left + 10; x < field.right - 10; x += 12) {
                int pixel = image.getPixel(x, y);
                int red = (pixel >> 16) & 255, green = (pixel >> 8) & 255, blue = pixel & 255;
                if (blue >= 150 && blue - red > 36 && green - red > 15 && blue - green > 15) {
                    total += y;
                    hits++;
                }
            }
        }
        image.recycle();
        frame.recycle();
        assertTrue("Projected screen is visible", hits > 0);
        return total / hits;
    }

    private void selectMode(int option) {
        onView(withId(R.id.selection_mode_button)).perform(click());
        pauseForDemo("mode_options");
        onView(withText(option)).inRoot(isDialog()).perform(click());
        onView(withId(R.id.selection_mode_button)).check(matches(withText(option)));
    }

    private void assertRoomBrand(ActivityScenario<MainActivity> scenario) {
        onView(withId(R.id.room_logo)).check(matches(isDisplayed()));
        onView(withText(R.string.app_name)).check(matches(isDisplayed()));
        onView(withId(R.id.room_details)).check(matches(allOf(isDisplayed(),
                isDescendantOfA(withId(R.id.map_host)), withText(R.string.room_details))));
        scenario.onActivity(activity -> {
            View details = activity.findViewById(R.id.room_details);
            View mode = activity.findViewById(R.id.mode_title);
            assertSame(details.getParent(), mode.getParent());
            if (mode.isShown()) {
                assertEquals(details.getBottom(), mode.getTop());
                assertEquals(details.getLeft(), mode.getLeft());
            }
        });
    }

    private void assertSummary(String prefix) {
        onView(withId(R.id.selection_summary)).check(matches(withText(startsWith(prefix))));
    }

    private Rect seatBounds(ActivityScenario<MainActivity> scenario, String id) {
        int index = room.seats.stream().filter(seat -> seat.id.equals(id)).findFirst().get().index;
        return nodeBounds(scenario, index);
    }

    private Rect nodeBounds(ActivityScenario<MainActivity> scenario, int index) {
        Rect bounds = new Rect();
        scenario.onActivity(activity -> {
            FrameLayout host = activity.findViewById(R.id.map_host);
            View map = host.getChildAt(0);
            map.getAccessibilityNodeProvider().createAccessibilityNodeInfo(index).getBoundsInScreen(bounds);
        });
        return bounds;
    }

    private Rect mapBounds(ActivityScenario<MainActivity> scenario) {
        Rect bounds = new Rect();
        scenario.onActivity(activity -> {
            FrameLayout host = activity.findViewById(R.id.map_host);
            host.getChildAt(0).getGlobalVisibleRect(bounds);
        });
        return bounds;
    }

    private void assertAreaCentered(ActivityScenario<MainActivity> scenario, Auditorium.Area area) {
        Rect map = mapBounds(scenario);
        Rect group = new Rect();
        scenario.onActivity(activity -> {
            FrameLayout host = activity.findViewById(R.id.map_host);
            View view = host.getChildAt(0);
            Rect bounds = new Rect();
            for (Auditorium.Seat seat : room.seats) {
                if (seat.area == area) {
                    view.getAccessibilityNodeProvider().createAccessibilityNodeInfo(seat.index).getBoundsInScreen(bounds);
                    group.union(bounds);
                }
            }
        });
        assertEquals(map.centerX(), group.centerX(), 3);
        assertEquals(map.centerY(), group.centerY(), 3);
    }

    private int[] sampleView(Rect field) {
        SystemClock.sleep(240);
        Bitmap screen = automation.takeScreenshot();
        Bitmap pixels = screen.copy(Bitmap.Config.ARGB_8888, false);
        int[] sample = new int[42];
        for (int row = 0; row < 6; row++) {
            for (int column = 0; column < 7; column++) {
                int x = field.left + (column + 1) * field.width() / 8;
                int y = field.top + (row + 1) * field.height() / 7;
                sample[row * 7 + column] = pixels.getPixel(x, y);
            }
        }
        pixels.recycle();
        screen.recycle();
        return sample;
    }

    private void pinchOut(float x, float y) {
        float unit = instrumentation.getTargetContext().getResources().getDisplayMetrics().density;
        MotionEvent.PointerProperties[] pointers = new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] points = new MotionEvent.PointerCoords[2];
        for (int i = 0; i < 2; i++) {
            pointers[i] = new MotionEvent.PointerProperties();
            pointers[i].id = i;
            pointers[i].toolType = MotionEvent.TOOL_TYPE_FINGER;
            points[i] = new MotionEvent.PointerCoords();
            points[i].y = y;
            points[i].pressure = 1;
            points[i].size = 1;
        }
        points[0].x = x - 35 * unit;
        points[1].x = x + 35 * unit;
        long start = SystemClock.uptimeMillis();
        inject(start, MotionEvent.ACTION_DOWN, 1, pointers, points);
        inject(start, MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                2, pointers, points);
        for (int step = 1; step <= 20; step++) {
            float distance = (35 + step * 6) * unit;
            points[0].x = x - distance;
            points[1].x = x + distance;
            inject(start, MotionEvent.ACTION_MOVE, 2, pointers, points);
            SystemClock.sleep(16);
        }
        inject(start, MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                2, pointers, points);
        inject(start, MotionEvent.ACTION_UP, 1, pointers, points);
        instrumentation.waitForIdleSync();
    }

    private void inject(long start, int action, int count, MotionEvent.PointerProperties[] pointers,
                        MotionEvent.PointerCoords[] points) {
        MotionEvent event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, count,
                pointers, points, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        assertTrue(automation.injectInputEvent(event, true));
        event.recycle();
    }

    private void tap(Rect bounds) {
        shellInput("tap " + bounds.centerX() + " " + bounds.centerY());
    }

    private void swipe(int x1, int y1, int x2, int y2) {
        shellInput("swipe " + x1 + " " + y1 + " " + x2 + " " + y2 + " 360");
    }

    private void shellInput(String action) {
        try (var result = new android.os.ParcelFileDescriptor.AutoCloseInputStream(
                automation.executeShellCommand("input " + action))) {
            result.readAllBytes();
        } catch (java.io.IOException exception) {
            throw new AssertionError(exception);
        }
        instrumentation.waitForIdleSync();
    }

    private void pauseForDemo(String stage) {
        if (demo) {
            Log.i("DinemaPDemo", stage);
            SystemClock.sleep(3800);
        }
    }
}
