package car.glass.launcher;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;

/**
 * The radio tuner's saved stations, through the maker's TWUtil class, as the stereo's own radio app uses it.
 * Messages (read from com.tw.radio): 1025 carries the state (arg1 1 = band, 2 = frequency, 4 = saved station number);
 * 1026 carries one saved station (arg1 low byte = number, arg2 = frequency). Writing 1026 (number, band) selects one.
 */
final class Tuner {
    private static final int STATE = 1025, SAVED = 1026, REPORT = 255, SEEK = 1, UP = 0, DOWN = 1;
    private static final String NAME = "GlassHome";

    private final int[] saved = new int[64];
    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override public void handleMessage(Message m) { receive(m); }
    };
    private Object util;
    private int band, frequency, number = -1;

    /** Listens while the home screen is showing and asks for the current list. */
    void open() {
        if (util != null) return;
        try {
            Class<?> type = Class.forName("android.tw.john.TWUtil");
            Object opened = type.getConstructor(int.class).newInstance(1);
            if ((Integer) type.getMethod("open", short[].class).invoke(opened, (Object) new short[]{STATE, SAVED}) != 0) return;
            util = opened;
            type.getMethod("start").invoke(util);
            type.getMethod("addHandler", String.class, Handler.class).invoke(util, NAME, handler);
            type.getMethod("write", int.class, int.class).invoke(util, STATE, REPORT);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            Log.w(NAME, "Tuner unavailable", unavailable);
        }
    }

    void close() {
        if (util == null) return;
        Object closing = util;
        util = null;
        handler.removeCallbacksAndMessages(null);
        try {
            closing.getClass().getMethod("removeHandler", String.class).invoke(closing, NAME);
            closing.getClass().getMethod("stop").invoke(closing);
            closing.getClass().getMethod("close").invoke(closing);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failed) {
            Log.w(NAME, "Tuner didn't close", failed);
        }
    }

    private void receive(Message m) {
        if (m.what == SAVED) {
            int slot = m.arg1 & 0xFF;
            if (slot < saved.length) saved[slot] = m.arg2;
        } else if (m.what == STATE) {
            if (m.arg1 == 1 && m.arg2 != band) {
                band = m.arg2;
                number = -1;
            } else if (m.arg1 == 2) {
                frequency = m.arg2;
            } else if (m.arg1 == 4) {
                number = m.arg2;
            }
        }
    }

    /** Goes to the next or previous saved station, wrapping around. Seeks if nothing is saved. */
    boolean step(boolean next) {
        int target = neighbour(next);
        if (target < 0) return seek(next);
        if (!write(SAVED, target, band)) return false;
        number = target; // So quick presses keep moving without waiting for the tuner.
        frequency = saved[target];
        return true;
    }

    boolean seek(boolean up) { return write(STATE, SEEK, up ? UP : DOWN); }

    private int neighbour(boolean next) {
        int at = number >= 0 && number < saved.length && saved[number] == frequency ? number : -1;
        for (int i = 0; at < 0 && i < saved.length; i++) if (saved[i] != 0 && saved[i] == frequency) at = i;
        if (at >= 0) {
            for (int i = 1; i <= saved.length; i++) {
                int slot = Math.floorMod(at + (next ? i : -i), saved.length);
                if (saved[slot] != 0) return slot;
            }
        }
        // Between saved stations: take the nearest one in that direction, or start again from the other end.
        int best = -1, end = -1;
        for (int i = 0; i < saved.length; i++) {
            if (saved[i] == 0) continue;
            if (end < 0 || (next ? saved[i] < saved[end] : saved[i] > saved[end])) end = i;
            if (next ? saved[i] <= frequency : saved[i] >= frequency) continue;
            if (best < 0 || (next ? saved[i] < saved[best] : saved[i] > saved[best])) best = i;
        }
        return best >= 0 ? best : end;
    }

    private boolean write(int what, int first, int second) {
        if (util == null) return false;
        try {
            util.getClass().getMethod("write", int.class, int.class, int.class).invoke(util, what, first, second);
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failed) {
            Log.w(NAME, "Tuner command failed", failed);
            return false;
        }
    }
}
