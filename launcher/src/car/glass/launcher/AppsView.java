package car.glass.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.AsyncTask;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Every installed app. Loaded when opened and released when closed, so it costs nothing on the home screen. */
final class AppsView extends LinearLayout {
    interface Listener { void onApp(ComponentName app); void onHoldApp(ComponentName app, String name, boolean removable); void onClose(); }

    private static final ComponentName OLD_HOME =
            new ComponentName("com.dofun.variety", "com.dofun.overseasvariety.Launcher");

    private static final int ICON = 96;
    /** Package, clearer name, position in icons.png. */
    private static final String[][] OWN = {
            {"com.tw.radio", "Radio", "0"}, {"com.tw.music", "Music", "1"}, {"com.tw.bt", "Bluetooth", "2"},
            {"com.tw.eq", "Sound", "3"}, {"com.tw.auxin", "Aux in", "4"}, {"com.tw.twfileexplore", "Files", "5"},
            {"com.tw.video", "Video", "6"}, {"com.tw.tv", "TV", "7"}, {"com.tw.keypad", "Steering keys", "8"},
            {"com.android.settings", "Settings", "9"}};
    /** Setup and technical apps, listed only after "Show all". */
    private static final Set<String> TECHNICAL = new HashSet<>(Arrays.asList("com.tw.bootanimation", "com.tw.color",
            "com.dofun.variety", "com.termux", "com.androits.gps.test.pro", "com.android.settings.InstallActivity"));

    private static final class App {
        final String name; final Drawable icon; final ComponentName target; final boolean removable;
        App(String name, Drawable icon, ComponentName target, boolean removable) {
            this.name = name; this.icon = icon; this.target = target; this.removable = removable;
        }
    }

    private final List<App> apps = new ArrayList<>();
    private final GridView grid;
    private final float px;
    private final Typeface font;
    private final TextView more;
    private boolean showAll;
    private AsyncTask<Void, Void, List<App>> loader;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return apps.size(); }
        @Override public Object getItem(int i) { return apps.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View old, ViewGroup parent) {
            TextView v = (TextView) old;
            if (v == null) {
                v = label(21);
                v.setGravity(Gravity.CENTER);
                v.setSingleLine(true);
                v.setEllipsize(TextUtils.TruncateAt.END);
                v.setCompoundDrawablePadding(size(9));
                v.setPadding(size(8), size(14), size(8), size(12));
                v.setBackground(panel(0x24FFFFFF, 24));
            }
            App app = apps.get(i);
            app.icon.setBounds(0, 0, size(70), size(70));
            v.setText(app.name);
            v.setCompoundDrawables(null, app.icon, null, null);
            return v;
        }
    };

    AppsView(Context context, Listener listener) {
        super(context);
        px = context.getResources().getDisplayMetrics().widthPixels / 1024f;
        font = context.getResources().getFont(R.font.inter_600);
        setOrientation(VERTICAL);
        setPadding(size(20), size(66), size(20), 0);
        setClickable(true);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView home = label(24);
        home.setText("Home");
        home.setGravity(Gravity.CENTER);
        home.setBackground(panel(0x33FFFFFF, 20));
        home.setOnClickListener(v -> listener.onClose());
        header.addView(home, new LayoutParams(size(150), size(64)));
        TextView title = label(30);
        title.setText("Apps");
        title.setPadding(size(22), 0, 0, 0);
        header.addView(title, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        more = label(22);
        more.setGravity(Gravity.CENTER);
        more.setBackground(panel(0x24FFFFFF, 20));
        more.setOnClickListener(v -> { showAll = !showAll; load(); });
        header.addView(more, new LayoutParams(size(170), size(64)));
        addView(header);

        grid = new GridView(context);
        grid.setNumColumns(6);
        grid.setHorizontalSpacing(size(12));
        grid.setVerticalSpacing(size(12));
        grid.setPadding(0, size(14), 0, size(16));
        grid.setClipToPadding(false);
        grid.setSelector(android.R.color.transparent);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, i, id) -> listener.onApp(apps.get(i).target));
        grid.setOnItemLongClickListener((p, v, i, id) -> {
            App app = apps.get(i);
            listener.onHoldApp(app.target, app.name, app.removable);
            return true;
        });
        addView(grid, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        setVisibility(GONE);
    }

    private int size(float v) { return Math.round(v * px); }

    private TextView label(float textSize) {
        TextView v = new TextView(getContext());
        v.setTypeface(font);
        v.setTextColor(0xFFFFFFFF);
        v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, textSize * px);
        return v;
    }

    private Drawable panel(int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius * px);
        return new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), shape, null);
    }

    void open() {
        showAll = false;
        setBackground(getContext().getDrawable(R.drawable.apps_bg));
        setVisibility(VISIBLE);
        grid.setSelection(0);
        load();
    }

    /** Reloads the list in place, for example after an app was uninstalled. */
    void refresh() { if (getVisibility() == VISIBLE) load(); }

    private void load() {
        more.setText(showAll ? "Show less" : "Show all");
        if (loader != null) loader.cancel(true);
        final PackageManager pm = getContext().getPackageManager();
        final String self = getContext().getPackageName();
        loader = new Loader(this, pm, self, showAll);
        loader.execute();
    }

    void close() {
        if (loader != null) loader.cancel(true);
        loader = null;
        setVisibility(GONE);
        setBackground(null);
        apps.clear();
        adapter.notifyDataSetChanged();
    }

    private void show(List<App> found) {
        apps.clear();
        apps.addAll(found);
        adapter.notifyDataSetChanged();
    }

    private static final class Loader extends AsyncTask<Void, Void, List<App>> {
        private final AppsView view; private final PackageManager pm; private final String self;
        private final boolean all;
        Loader(AppsView view, PackageManager pm, String self, boolean all) { this.view = view; this.pm = pm; this.self = self; this.all = all; }

        @Override protected List<App> doInBackground(Void... none) {
            List<App> found = new ArrayList<>();
            Bitmap sheet = BitmapFactory.decodeResource(view.getResources(), R.drawable.icons);
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                if (isCancelled()) return found;
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(self)) continue;
                boolean technical = TECHNICAL.contains(pkg) || TECHNICAL.contains(r.activityInfo.name);
                if (technical && !all) continue;
                String[] own = technical ? null : own(pkg);
                Bitmap icon = own == null ? rounded(r.loadIcon(pm))
                        : Bitmap.createBitmap(sheet, Integer.parseInt(own[2]) * ICON, 0, ICON, ICON);
                found.add(new App(own == null ? r.loadLabel(pm).toString() : own[1],
                        new BitmapDrawable(view.getResources(), icon), new ComponentName(pkg, r.activityInfo.name),
                        (r.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0));
            }
            found.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
            if (all) try {
                pm.getActivityInfo(OLD_HOME, 0);
                found.add(new App("Old home", new BitmapDrawable(view.getResources(), rounded(pm.getApplicationIcon(OLD_HOME.getPackageName()))), OLD_HOME, false));
            } catch (PackageManager.NameNotFoundException gone) {
                // The old home screen is disabled or removed, so there is nothing to list.
            }
            return found;
        }

        private static String[] own(String pkg) {
            for (String[] entry : OWN) if (entry[0].equals(pkg)) return entry;
            return null;
        }

        /** Draws layered icons as the same rounded square; older single-image icons keep their own shape. */
        private static Bitmap rounded(Drawable icon) {
            Bitmap out = Bitmap.createBitmap(ICON, ICON, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(out);
            if (icon instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable layers = (AdaptiveIconDrawable) icon;
                Path shape = new Path();
                shape.addRoundRect(0, 0, ICON, ICON, 24, 24, Path.Direction.CW);
                c.clipPath(shape);
                int bleed = ICON / 4;
                for (Drawable layer : new Drawable[]{layers.getBackground(), layers.getForeground()}) {
                    if (layer == null) continue;
                    layer.setBounds(-bleed, -bleed, ICON + bleed, ICON + bleed);
                    layer.draw(c);
                }
            } else {
                icon.setBounds(0, 0, ICON, ICON);
                icon.draw(c);
            }
            return out;
        }

        @Override protected void onPostExecute(List<App> found) { view.show(found); }
    }
}
