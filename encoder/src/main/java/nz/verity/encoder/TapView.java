package nz.verity.encoder;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;

/**
 * The tap target: shows what the phone is doing with the tag.
 * READY pulses gently (the only idle motion in the app), WORKING spins, results hold still.
 */
final class TapView extends View {

    enum State { READY, WORKING, OK, WARN, FAIL, OFF }

    private State state = State.READY;
    private long since = SystemClock.uptimeMillis();
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private final Path path = new Path();
    private final float dp;
    private final boolean motion;

    TapView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        float scale = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        motion = scale > 0f;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        fill.setStyle(Paint.Style.FILL);
        glyph.setStyle(Paint.Style.STROKE);
        glyph.setStrokeCap(Paint.Cap.ROUND);
        glyph.setStrokeJoin(Paint.Join.ROUND);
        glyph.setColor(Ui.WHITE);
        setContentDescription("Tag status");
    }

    void setState(State s) {
        state = s;
        since = SystemClock.uptimeMillis();
        invalidate();
    }

    State state() { return state; }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f * 0.62f;
        long t = SystemClock.uptimeMillis() - since;
        boolean animate = false;

        switch (state) {
            case READY: {
                // Three soft rings drifting outwards, like a field you hold the tag in.
                stroke.setStrokeWidth(2f * dp);
                for (int i = 0; i < 3; i++) {
                    float phase = motion ? ((t / 2200f) + i / 3f) % 1f : i / 3f;
                    stroke.setColor(Ui.alpha(Ui.BUSH, (int) ((1f - phase) * 110)));
                    c.drawCircle(cx, cy, r * (0.62f + 0.55f * phase), stroke);
                }
                fill.setColor(Ui.alpha(Ui.BUSH, 26));
                c.drawCircle(cx, cy, r * 0.58f, fill);
                drawNfcGlyph(c, cx, cy, r * 0.34f, Ui.BUSH);
                animate = motion;
                break;
            }
            case WORKING: {
                stroke.setStrokeWidth(6f * dp);
                stroke.setColor(Ui.LINE);
                c.drawCircle(cx, cy, r * 0.7f, stroke);
                stroke.setColor(Ui.BUSH);
                arc.set(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f);
                float start = motion ? (t * 0.36f) % 360f : -90f;
                c.drawArc(arc, start, 100f, false, stroke);
                drawNfcGlyph(c, cx, cy, r * 0.3f, Ui.BUSH);
                animate = motion;
                break;
            }
            case OK: {
                fill.setColor(Ui.BUSH);
                c.drawCircle(cx, cy, r * 0.72f, fill);
                glyph.setStrokeWidth(r * 0.12f);
                path.reset();
                path.moveTo(cx - r * 0.3f, cy + r * 0.02f);
                path.lineTo(cx - r * 0.07f, cy + r * 0.25f);
                path.lineTo(cx + r * 0.33f, cy - r * 0.2f);
                c.drawPath(path, glyph);
                break;
            }
            case WARN:
            case FAIL: {
                fill.setColor(state == State.FAIL ? Ui.SEAL : Ui.AMBER);
                c.drawCircle(cx, cy, r * 0.72f, fill);
                glyph.setStrokeWidth(r * 0.12f);
                if (state == State.FAIL) {
                    float k = r * 0.24f;
                    c.drawLine(cx - k, cy - k, cx + k, cy + k, glyph);
                    c.drawLine(cx + k, cy - k, cx - k, cy + k, glyph);
                } else {
                    c.drawLine(cx, cy - r * 0.3f, cx, cy + r * 0.07f, glyph);
                    fill.setColor(Ui.WHITE);
                    c.drawCircle(cx, cy + r * 0.27f, r * 0.07f, fill);
                }
                break;
            }
            case OFF: {
                stroke.setStrokeWidth(2f * dp);
                stroke.setColor(Ui.LINE);
                c.drawCircle(cx, cy, r * 0.72f, stroke);
                drawNfcGlyph(c, cx, cy, r * 0.34f, Ui.MUTED);
                break;
            }
        }
        if (animate) postInvalidateOnAnimation();
    }

    /** A simple contactless mark: a dot with three arcs. */
    private void drawNfcGlyph(Canvas c, float cx, float cy, float s, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.14f);
        p.setColor(color);
        float x0 = cx - s * 0.55f;
        for (int i = 1; i <= 3; i++) {
            float rr = s * 0.38f * i;
            arc.set(x0 - rr, cy - rr, x0 + rr, cy + rr);
            c.drawArc(arc, -45f, 90f, false, p);
        }
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x0, cy, s * 0.11f, p);
    }
}
