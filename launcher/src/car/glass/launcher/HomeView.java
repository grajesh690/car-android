package car.glass.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

/** Draws the home screen on a 1024 x 600 grid. Everything static is baked into one image. */
final class HomeView extends View {
    interface Listener { void onZone(int zone); void onHold(int zone); }

    static final int RADIO = 0, BLUETOOTH = 1, MUSIC = 2, OPEN_SOURCE = 3, PREVIOUS = 4, PLAY = 5, NEXT = 6,
            CARPLAY = 7, APPS = 8, YOUTUBE = 9, SOUND = 10, SETTINGS = 11;

    private static final float MAX_SPEED = 180f, CX = 182, CY = 229, RADIUS = 128;
    private static final String[] NAMES = {"Radio", "Bluetooth", "Music"};
    private static final String[] DETAILS = {"FM radio", "Phone audio", "USB and saved songs"};
    private static final String[] HEADINGS = {"North", "North-east", "East", "South-east", "South", "South-west", "West", "North-west"};
    /** left, top, right, bottom, corner radius; indexed by the constants above. */
    private static final float[][] ZONES = {
            {383, 219, 582, 271, 15}, {582, 219, 782, 271, 15}, {782, 219, 981, 271, 15},
            {368, 76, 744, 206, 24}, {748, 102, 824, 182, 24}, {828, 102, 904, 182, 24}, {908, 102, 984, 182, 24},
            {360, 308, 1004, 476, 30},
            {24, 492, 264, 584, 26}, {268, 492, 510, 584, 26}, {514, 492, 756, 584, 26}, {760, 492, 1000, 584, 26}};

    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bold = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint semi = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF(CX - RADIUS, CY - RADIUS, CX + RADIUS, CY + RADIUS);
    private final RectF box = new RectF();
    private final Path arrow = new Path();
    private final Path play = new Path();
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap background;
    private final Bitmap[] art = new Bitmap[3];
    private final Listener listener;

    private int source = BLUETOOTH;
    private String title, detail;
    private boolean playing;
    private int speed = -1;
    private int heading = -1;
    private int pressed = -1;
    private final Runnable hold = this::held;

    HomeView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        background = load(R.drawable.home_bg);
        art[RADIO] = load(R.drawable.src_radio);
        art[BLUETOOTH] = load(R.drawable.src_bluetooth);
        art[MUSIC] = load(R.drawable.src_music);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(22);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setShader(new LinearGradient(57, 334, 307, 144, new int[]{0xFF2FD6E6, 0xFF4AA3FF, 0xFFFF8A5C},
                new float[]{0, .6f, 1}, Shader.TileMode.CLAMP));
        bold.setTypeface(context.getResources().getFont(R.font.inter_700));
        semi.setTypeface(context.getResources().getFont(R.font.inter_600));
        arrow.moveTo(0, -13);
        arrow.lineTo(10, 11);
        arrow.lineTo(0, 6);
        arrow.lineTo(-10, 11);
        arrow.close();
        play.moveTo(853, 122);
        play.lineTo(886, 142);
        play.lineTo(853, 162);
        play.close();
        icon.setColor(0xFFFFFFFF);
        icon.setStyle(Paint.Style.FILL_AND_STROKE);
        icon.setStrokeWidth(6);
        icon.setStrokeJoin(Paint.Join.ROUND);
        setFocusable(true);
        setContentDescription("Home screen");
    }

    private Bitmap load(int id) {
        return BitmapFactory.decodeResource(getResources(), id);
    }

    int source() { return source; }

    void setSource(int value) {
        if (value < RADIO || value > MUSIC || value == source) return;
        source = value;
        invalidate();
    }

    /** What is playing, or null to show the source's name. */
    void setPlaying(String newTitle, String newDetail, boolean nowPlaying) {
        if (playing == nowPlaying && TextUtils.equals(title, newTitle) && TextUtils.equals(detail, newDetail)) return;
        title = newTitle;
        detail = newDetail;
        playing = nowPlaying;
        invalidate();
    }

    /** Speed in km/h, or -1 when there is no GPS fix. Heading in degrees, or -1 when unknown. */
    void setMotion(int newSpeed, float degrees) {
        int newHeading = degrees < 0 ? -1 : Math.round(degrees / 45f) % 8;
        if (newSpeed == speed && newHeading == heading) return;
        speed = newSpeed;
        heading = newHeading;
        float s = getWidth() / 1024f;
        invalidate((int) (20 * s), (int) (66 * s), (int) (345 * s), (int) (477 * s));
    }

    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth() / 1024f, getHeight() / 600f);
        c.drawBitmap(background, 0, 0, image);
        drawSpeed(c);
        drawSource(c);
        if (pressed >= 0 && pressed != source) {
            float[] z = ZONES[pressed];
            fill.setColor(0x33FFFFFF);
            box.set(z[0], z[1], z[2], z[3]);
            c.drawRoundRect(box, z[4], z[4], fill);
        }
    }

    private void drawSpeed(Canvas c) {
        if (speed > 0) c.drawArc(ring, 135, 270 * Math.min(1f, speed / MAX_SPEED), false, arc);
        bold.setColor(0xFFFFFFFF);
        bold.setTextAlign(Paint.Align.CENTER);
        bold.setLetterSpacing(-.045f);
        bold.setTextSize(speed > 99 ? 88 : 104);
        c.drawText(speed < 0 ? "--" : Integer.toString(speed), CX, speed > 99 ? 248 : 254, bold);
        semi.setTextAlign(Paint.Align.LEFT);
        semi.setColor(0xFFFFFFFF);
        semi.setTextSize(24);
        fill.setColor(0x29FFFFFF);
        c.drawCircle(70, 428, 26, fill);
        fill.setColor(heading < 0 ? 0x80FFFFFF : 0xFFFFFFFF);
        c.save();
        c.translate(70, 428);
        c.rotate(Math.max(0, heading) * 45);
        c.drawPath(arrow, fill);
        c.restore();
        c.drawText(speed < 0 ? "Finding GPS" : heading < 0 ? "Stopped" : HEADINGS[heading], 110, 437, semi);
    }

    private void drawSource(Canvas c) {
        c.drawBitmap(art[source], 380, 86, image);
        drawPlayButton(c);
        bold.setTextAlign(Paint.Align.LEFT);
        bold.setLetterSpacing(-.028f);
        bold.setTextSize(36);
        c.drawText(fit(title == null ? NAMES[source] : title, bold), 512, 136, bold);
        semi.setColor(0xFFD3DBE6);
        semi.setTextSize(22);
        c.drawText(fit(title == null ? DETAILS[source] : detail == null ? NAMES[source] : detail, semi), 512, 167, semi);
        semi.setTextAlign(Paint.Align.CENTER);
        semi.setTextSize(23);
        for (int i = RADIO; i <= MUSIC; i++) {
            float[] z = ZONES[i];
            if (i == source) {
                fill.setColor(0xFFFFFFFF);
                box.set(z[0], z[1], z[2], z[3]);
                c.drawRoundRect(box, z[4], z[4], fill);
            }
            semi.setColor(i == source ? 0xFF0B1220 : 0xFFFFFFFF);
            c.drawText(NAMES[i], (z[0] + z[2]) / 2, 253, semi);
        }
    }

    /** Play when stopped; while playing, stop for the radio (it can't pause) and pause for songs. */
    private void drawPlayButton(Canvas c) {
        if (!playing) {
            c.drawPath(play, icon);
        } else if (source == RADIO) {
            c.drawRect(852, 126, 884, 158, icon);
        } else {
            c.drawRect(852, 123, 860, 161, icon);
            c.drawRect(876, 123, 884, 161, icon);
        }
    }

    /** Shortens long names so they stop before the previous button. */
    private static String fit(String text, TextPaint paint) {
        return TextUtils.ellipsize(text, paint, 236, TextUtils.TruncateAt.END).toString();
    }

    private int zoneAt(MotionEvent e) {
        float x = e.getX() * 1024f / getWidth(), y = e.getY() * 600f / getHeight();
        for (int i = 0; i < ZONES.length; i++) {
            float[] z = ZONES[i];
            if (x >= z[0] && x < z[2] && y >= z[1] - 4 && y < z[3] + 4) return i;
        }
        return -1;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                setPressedZone(zoneAt(e));
                return true;
            case MotionEvent.ACTION_MOVE:
                if (pressed >= 0 && zoneAt(e) != pressed) setPressedZone(-1);
                return true;
            case MotionEvent.ACTION_UP:
                int zone = pressed;
                setPressedZone(-1);
                if (zone >= 0) {
                    performClick();
                    listener.onZone(zone);
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                setPressedZone(-1);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override public boolean performClick() { return super.performClick(); }

    private void held() {
        int zone = pressed;
        setPressedZone(-1);
        if (zone >= 0) listener.onHold(zone);
    }

    private void setPressedZone(int zone) {
        if (zone == pressed) return;
        pressed = zone;
        removeCallbacks(hold);
        if (zone == CARPLAY || zone == PREVIOUS || zone == NEXT) postDelayed(hold, 700);
        invalidate();
    }
}
