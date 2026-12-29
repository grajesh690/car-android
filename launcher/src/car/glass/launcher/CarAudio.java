package car.glass.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import java.util.Locale;

/**
 * Talks to the stereo's own radio, Bluetooth and music apps. They ignore Android's media keys, but they accept
 * commands from a home screen and announce what is playing. Names and numbers were read from those apps (com.tw.*).
 */
final class CarAudio extends BroadcastReceiver {
    interface Listener { void onPlayingChanged(); }

    private static final String RADIO_IN = "com.txznet.launcher.radio.action.send", RADIO_OUT = "com.txznet.launcher.radio.action.recv";
    private static final String BT_IN = "com.txznet.launcher.btmusic.action.send", BT_OUT = "com.txznet.launcher.btmusic.action.recv";
    private static final String MUSIC_OUT = "com.tw.launcher.musicinfo", MUSIC_IN = "com.tw.music.action.";
    private static final int RADIO_CLOSE = 5, RADIO_REPORT = 10;
    private static final int BT_TOGGLE = 5, BT_PREVIOUS = 6, BT_NEXT = 7, BT_REPORT = 8;
    private static final long REPLY_MS = 1000, CHECK_MS = 1000;

    private final Context context;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final String[] titles = new String[3], details = new String[3];
    private final AudioManager audio;
    private final Tuner tuner = new Tuner();
    private final Runnable check = this::checkSound;
    private boolean sound;
    private final Runnable radioSilent = () -> set(HomeView.RADIO, null, null);

    CarAudio(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
        audio = context.getSystemService(AudioManager.class);
        IntentFilter filter = new IntentFilter(RADIO_OUT);
        filter.addAction(BT_OUT);
        filter.addAction(MUSIC_OUT);
        context.registerReceiver(this, filter);
    }

    void close() {
        pause();
        handler.removeCallbacks(radioSilent);
        context.unregisterReceiver(this);
    }

    /** Null when nothing is known, for example because that app isn't running. */
    String title(int source) { return titles[source]; }
    String detail(int source) { return details[source]; }

    /** Asks the apps what is playing. A radio that doesn't answer isn't running. */
    void refresh() {
        handler.removeCallbacks(radioSilent);
        handler.postDelayed(radioSilent, REPLY_MS);
        send(RADIO_IN, "com.tw.radio", RADIO_REPORT);
        send(BT_IN, "com.tw.bt", BT_REPORT);
        tuner.open();
        handler.removeCallbacks(check);
        checkSound();
    }

    /** Stops checking and listening while the home screen is hidden. */
    void pause() {
        handler.removeCallbacks(check);
        tuner.close();
    }

    /** The Bluetooth and music apps don't report playing or paused, so this looks for sound instead. */
    private void checkSound() {
        boolean now = audio.isMusicActive();
        if (now != sound) {
            sound = now;
            listener.onPlayingChanged();
        }
        handler.postDelayed(check, CHECK_MS);
    }

    /** The radio answers only while it is on. */
    boolean playing(int source) {
        if (source == HomeView.RADIO) return titles[source] != null;
        return sound && titles[HomeView.RADIO] == null && (source == HomeView.BLUETOOTH || titles[source] != null);
    }

    /** Returns false when the app has to be opened first. */
    boolean playOrStop(int source) {
        if (source == HomeView.BLUETOOTH) {
            send(BT_IN, "com.tw.bt", BT_TOGGLE);
            return true;
        }
        if (titles[source] == null) return false;
        if (source == HomeView.RADIO) send(RADIO_IN, "com.tw.radio", RADIO_CLOSE);
        else music("pp");
        return true;
    }

    /** Songs skip. The radio goes through its saved stations or, when the button is held, seeks a strong signal. */
    boolean skip(int source, boolean next, boolean held) {
        if (source == HomeView.BLUETOOTH) {
            send(BT_IN, "com.tw.bt", next ? BT_NEXT : BT_PREVIOUS);
            return true;
        }
        if (titles[source] == null) return false;
        if (source == HomeView.RADIO) return held ? tuner.seek(next) : tuner.step(next);
        music(next ? "next" : "prev");
        return true;
    }

    private void send(String action, String app, int command) {
        context.sendBroadcast(new Intent(action).setPackage(app).putExtra("action", command));
    }

    private void music(String command) {
        context.sendBroadcast(new Intent(MUSIC_IN + command).setPackage("com.tw.music"));
    }

    @Override public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (RADIO_OUT.equals(action)) {
            handler.removeCallbacks(radioSilent);
            int event = intent.getIntExtra("action", -1);
            float tuned = intent.getFloatExtra("frequency", 0);
            if (event == 3) set(HomeView.RADIO, null, null);
            else if (event == 1 && tuned > 0) showStation(tuned);
        } else if (BT_OUT.equals(action)) {
            if (intent.getIntExtra("action", -1) == 1)
                set(HomeView.BLUETOOTH, intent.getStringExtra("title"), intent.getStringExtra("artist"));
        } else if (MUSIC_OUT.equals(action)) {
            set(HomeView.MUSIC, intent.getStringExtra("msg_Song"), intent.getStringExtra("msg_Artist"));
        }
    }

    /** FM arrives in steps of 10 kHz (9830 is 98.3 MHz), AM in kHz. */
    private void showStation(float tuned) {
        if (tuned >= 5000) set(HomeView.RADIO, String.format(Locale.US, tuned % 10 == 0 ? "%.1f" : "%.2f", tuned / 100), "FM radio");
        else set(HomeView.RADIO, String.format(Locale.US, "%.0f", tuned), "AM radio");
    }

    private void set(int source, String title, String detail) {
        titles[source] = clean(title);
        details[source] = titles[source] == null ? null : clean(detail);
        listener.onPlayingChanged();
    }

    private static String clean(String text) {
        if (text == null) return null;
        text = text.replace('\n', ' ').trim();
        return text.isEmpty() ? null : text.substring(0, Math.min(text.length(), 120));
    }
}
