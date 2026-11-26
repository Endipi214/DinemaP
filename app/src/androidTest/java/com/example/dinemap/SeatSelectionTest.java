package com.example.dinemap;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withSpinnerText;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SeatSelectionTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final UiAutomation automation = instrumentation.getUiAutomation();
    private final Auditorium room = new Auditorium();
    private final boolean demo = "true".equals(InstrumentationRegistry.getArguments().getString("demo"));

    @Test
    public void seatSelectionSurvivesFilteringResetAndRotation() {
        automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.selection_summary)).check(matches(withText(R.string.selection_empty)));
            pauseForDemo("overview");

            Rect initial = seatBounds(scenario, "G08");
            pinchOut(initial.centerX(), initial.centerY());
            Rect zoomed = seatBounds(scenario, "G08");
            assertTrue("Pinch " + initial + " → " + zoomed, zoomed.width() > initial.width() * 1.2f);
            pauseForDemo("pinch");

            swipe(zoomed.centerX(), zoomed.centerY(), zoomed.centerX() - zoomed.width() * 2, zoomed.centerY());
            Rect panned = seatBounds(scenario, "G08");
            assertTrue("Pan " + zoomed + " → " + panned, panned.centerX() < zoomed.centerX());
            tap(panned);
            tap(seatBounds(scenario, "G09"));
            assertSummary("2 ghế");
            pauseForDemo("pan_and_select");

            onView(withId(R.id.sheet_header)).perform(click());
            SystemClock.sleep(600);
            onView(withText(startsWith("G08"))).perform(click());
            SystemClock.sleep(400);
            assertTrue(seatBounds(scenario, "G08").width() > initial.width() * 2);
            pauseForDemo("locate");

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
            SystemClock.sleep(400);
            assertTrue(seatBounds(scenario, "G08").width() < panned.width());
            onView(withId(R.id.empty_filter)).check(matches(isDisplayed()));
            assertSummary("1 ghế");
            pauseForDemo("reset");

            automation.setRotation(UiAutomation.ROTATION_FREEZE_90);
            SystemClock.sleep(1000);
            scenario.onActivity(activity -> assertEquals(Configuration.ORIENTATION_LANDSCAPE,
                    activity.getResources().getConfiguration().orientation));
            onView(withId(R.id.empty_filter)).check(matches(isDisplayed()));
            onView(withId(R.id.sheet_action)).check(matches(withText(R.string.collapse_selection)));
            assertSummary("1 ghế");
            pauseForDemo("rotation");

            onView(withId(R.id.clear_filter)).perform(click());
            onView(withId(R.id.sheet_header)).perform(click());
            SystemClock.sleep(600);
            assertSummary("1 ghế");
            pauseForDemo("clear_filter");

            tap(seatBounds(scenario, "G08"));
            onView(withId(R.id.selection_summary)).check(matches(withText(R.string.selection_empty)));
            pauseForDemo("deselect");
        } finally {
            automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
        }
    }

    private void assertSummary(String prefix) {
        onView(withId(R.id.selection_summary)).check(matches(withText(startsWith(prefix))));
    }

    private Rect seatBounds(ActivityScenario<MainActivity> scenario, String id) {
        int index = room.seats.stream().filter(seat -> seat.id.equals(id)).findFirst().get().index;
        Rect bounds = new Rect();
        scenario.onActivity(activity -> {
            FrameLayout host = activity.findViewById(R.id.map_host);
            View map = host.getChildAt(0);
            map.getAccessibilityNodeProvider().createAccessibilityNodeInfo(index).getBoundsInScreen(bounds);
        });
        return bounds;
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
            SystemClock.sleep(6400);
        }
    }
}
