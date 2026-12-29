package car.glass.launcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity implements HomeView.Listener, AppsView.Listener, CarAudio.Listener, LocationListener {
    private static final String SOURCE = "source", ASKED = "asked_location", CARPLAY = "carplay_app";
    private static final String[] CARPLAY_APPS = {"com.carlink.app", "com.zjinnova.zlink", "com.shihab.diplay"};
    private static final long FIX_TIMEOUT_MS = 5000;
    private static final ComponentName[] SOURCES = {
            new ComponentName("com.tw.radio", "com.tw.radio.RadioActivity"),
            new ComponentName("com.tw.bt", "com.tw.bt.ATBluetoothActivity"),
            new ComponentName("com.tw.music", "com.tw.music.MusicActivity")};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable lostFix = () -> this.home.setMotion(-1, -1);
    private HomeView home;
    private AppsView apps;
    private CarAudio audio;
    private SharedPreferences prefs;
    private LocationManager location;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getPreferences(MODE_PRIVATE);
        location = getSystemService(LocationManager.class);
        home = new HomeView(this, this);
        home.setSource(prefs.getInt(SOURCE, HomeView.BLUETOOTH));
        apps = new AppsView(this, this);
        audio = new CarAudio(this, this);
        FrameLayout root = new FrameLayout(this);
        root.addView(home);
        root.addView(apps);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        setContentView(root);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        apps.close();
    }

    @Override protected void onResume() {
        super.onResume();
        apps.refresh();
        audio.refresh();
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startSpeed();
        } else if (!prefs.getBoolean(ASKED, false)) {
            prefs.edit().putBoolean(ASKED, true).apply();
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }
    }

    @Override protected void onPause() {
        audio.pause();
        location.removeUpdates(this);
        handler.removeCallbacks(lostFix);
        home.setMotion(-1, -1);
        super.onPause();
    }

    @Override protected void onDestroy() {
        audio.close();
        super.onDestroy();
    }

    @Override public void onPlayingChanged() {
        home.setPlaying(audio.title(home.source()), audio.detail(home.source()), audio.playing(home.source()));
    }

    private void startSpeed() {
        try {
            if (location.getAllProviders().contains(LocationManager.GPS_PROVIDER)) {
                location.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
            }
        } catch (SecurityException denied) {
            home.setMotion(-1, -1);
        }
    }

    @Override public void onLocationChanged(Location fix) {
        handler.removeCallbacks(lostFix);
        handler.postDelayed(lostFix, FIX_TIMEOUT_MS);
        int kmh = fix.hasSpeed() ? Math.round(fix.getSpeed() * 3.6f) : 0;
        if (kmh < 3) kmh = 0; // GPS drifts slightly while parked.
        home.setMotion(kmh, kmh > 0 && fix.hasBearing() ? fix.getBearing() : -1);
    }

    @Override public void onProviderDisabled(String provider) { home.setMotion(-1, -1); }
    @Override public void onProviderEnabled(String provider) { }
    @Override public void onStatusChanged(String provider, int status, Bundle extras) { }

    @Override public void onZone(int zone) {
        switch (zone) {
            case HomeView.RADIO:
            case HomeView.BLUETOOTH:
            case HomeView.MUSIC:
                select(zone);
                open(SOURCES[zone]);
                break;
            case HomeView.OPEN_SOURCE: open(SOURCES[home.source()]); break;
            case HomeView.PREVIOUS: if (!audio.skip(home.source(), false, false)) open(SOURCES[home.source()]); break;
            case HomeView.PLAY: if (!audio.playOrStop(home.source())) open(SOURCES[home.source()]); break;
            case HomeView.NEXT: if (!audio.skip(home.source(), true, false)) open(SOURCES[home.source()]); break;
            case HomeView.CARPLAY: carPlay(false); break;
            case HomeView.APPS: apps.open(); break;
            case HomeView.YOUTUBE: openPackage("com.google.android.youtube"); break;
            case HomeView.SOUND: open(new ComponentName("com.tw.eq", "com.tw.eq.EQActivity")); break;
            case HomeView.SETTINGS: start(new Intent(Settings.ACTION_SETTINGS)); break;
            default: break;
        }
    }

    @Override public void onHold(int zone) {
        if (zone == HomeView.CARPLAY) carPlay(true);
        else audio.skip(home.source(), zone == HomeView.NEXT, true);
    }

    /** Opens CarLink, the CarPlay app that works on this stereo. Press and hold to pick another, if one is installed. */
    private void carPlay(boolean choose) {
        PackageManager pm = getPackageManager();
        List<String> found = new ArrayList<>();
        List<CharSequence> names = new ArrayList<>();
        for (String name : CARPLAY_APPS) {
            try {
                names.add(pm.getApplicationLabel(pm.getApplicationInfo(name, 0)));
                found.add(name);
            } catch (PackageManager.NameNotFoundException missing) {
                // Not installed, so it isn't offered.
            }
        }
        String saved = prefs.getString(CARPLAY, null);
        if (found.size() < 2 || !choose) {
            openPackage(found.contains(saved) ? saved : found.isEmpty() ? CARPLAY_APPS[0] : found.get(0));
        } else {
            new AlertDialog.Builder(this).setTitle("Open CarPlay with")
                    .setItems(names.toArray(new CharSequence[0]), (dialog, i) -> {
                        prefs.edit().putString(CARPLAY, found.get(i)).apply();
                        openPackage(found.get(i));
                    }).show();
        }
    }

    private void select(int source) {
        home.setSource(source);
        prefs.edit().putInt(SOURCE, source).apply();
        onPlayingChanged();
    }

    private void open(ComponentName app) {
        start(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app));
    }

    private void openPackage(String name) { start(getPackageManager().getLaunchIntentForPackage(name)); }

    private void start(Intent intent) {
        try {
            if (intent == null) throw new android.content.ActivityNotFoundException();
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(this, "That app isn't available", Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onApp(ComponentName app) {
        for (int i = 0; i < SOURCES.length; i++) if (SOURCES[i].equals(app)) select(i);
        open(app);
        apps.close();
    }
    /** Apps that came with the stereo can't be uninstalled, so they only offer App info. */
    @Override public void onHoldApp(ComponentName app, String name, boolean removable) {
        Uri uri = Uri.fromParts("package", app.getPackageName(), null);
        String[] items = removable ? new String[]{"Open", "App info", "Uninstall"} : new String[]{"Open", "App info"};
        new AlertDialog.Builder(this).setTitle(removable ? name : name + " (built in)")
                .setItems(items, (dialog, i) -> {
                    if (i == 0) onApp(app);
                    else if (i == 1) start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri));
                    else start(new Intent(Intent.ACTION_DELETE, uri)); // Android asks for confirmation.
                }).show();
    }

    @Override public void onClose() { apps.close(); }
    @Override public void onBackPressed() { if (apps.getVisibility() == View.VISIBLE) apps.close(); }
}
