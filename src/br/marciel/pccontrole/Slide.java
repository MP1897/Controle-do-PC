package br.marciel.pccontrole;
import android.content.Context;
import android.graphics.*;
import android.view.*;

public class Slide extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String label; private final int color; private final Runnable action;
    private float x, grab; private boolean drag;
    public Slide(Context c, String label, int color, Runnable action) {
        super(c); this.label = label; this.color = color; this.action = action;
        setContentDescription(label);
        setOnClickListener(null);
    }
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2;
        p.setColor(0xFF1E232B); c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
        p.setColor(color); p.setAlpha(80); c.drawRoundRect(new RectF(0, 0, x + h, h), r, r, p);
        p.setColor(Color.WHITE); p.setTextSize(h * .27f); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(label, w / 2 + r / 2, h / 2 + h * .1f, p);
        p.setColor(color); c.drawCircle(x + r, r, r * .82f, p);
        p.setColor(Color.WHITE); p.setTextSize(h * .45f); c.drawText("\u00BB", x + r, h * .64f, p);
    }
    public boolean onTouchEvent(MotionEvent e) {
        float max = getWidth() - getHeight();
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (e.getX() > getHeight() * 1.3f) return false;
                drag = true; grab = e.getX();
                getParent().requestDisallowInterceptTouchEvent(true); break;
            case MotionEvent.ACTION_MOVE:
                if (drag) x = Math.max(0, Math.min(max, e.getX() - grab)); break;
            case MotionEvent.ACTION_UP:
                if (drag && x > max * .9f) { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); action.run(); }
            case MotionEvent.ACTION_CANCEL:
                drag = false; x = 0; break;
        }
        invalidate(); return true;
    }
}
