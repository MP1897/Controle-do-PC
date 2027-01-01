package br.marciel.pccontrole;
import android.content.Context;
import android.graphics.*;
import android.view.*;

public class Selector extends View {
    public interface Listener { void choose(String cmd); }
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Listener l; private final String left, right, cmdL, cmdR; private final int colorL, colorR;
    private float pos = .5f; // 0 = esquerda, 1 = direita, 0.5 = desconhecido
    private float saved, down; private boolean drag;
    public Selector(Context c, String left, String right, String cmdL, String cmdR, int colorL, int colorR, Listener l) {
        super(c); this.left = left; this.right = right; this.cmdL = cmdL; this.cmdR = cmdR;
        this.colorL = colorL; this.colorR = colorR; this.l = l; setContentDescription(left + " ou " + right);
    }
    public boolean child; // preso ao modo gaming: desenha contorno verde e cadeado
    protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }
    public void set(int state) { // -1 = desconhecido
        if (drag) return;
        pos = state < 0 ? .5f : state;
        invalidate();
    }
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2, k = w / 2;
        p.setColor(0xFF1E232B); c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
        float x = pos * (w - k);
        boolean on = isEnabled();
        if (child) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setColor(on ? 0xFF30A46C : 0xFF3A414C);
            c.drawRoundRect(new RectF(2, 2, w - 2, h - 2), r, r, p); p.setStyle(Paint.Style.FILL);
        }
        p.setColor(!on || pos == .5f ? 0xFF3A414C : pos < .5f ? colorL : colorR);
        c.drawRoundRect(new RectF(x + 6, 6, x + k - 6, h - 6), r, r, p);
        p.setColor(on ? Color.WHITE : 0xFF6B7280); p.setTextSize(h * .3f); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(left, w * .25f, h * .61f, p);
        c.drawText(right, w * .75f, h * .61f, p);
        if (!on) { // cadeado
            float cx = w / 2, cy = h / 2, u = h * .12f;
            p.setColor(0xFF9CA3AF); c.drawRoundRect(new RectF(cx - u * 1.3f, cy - u * .2f, cx + u * 1.3f, cy + u * 1.7f), 4, 4, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(u * .4f);
            c.drawArc(new RectF(cx - u * .8f, cy - u * 1.5f, cx + u * .8f, cy + u * .5f), 180, 180, false, p);
            p.setStyle(Paint.Style.FILL);
        }
    }
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                drag = true; saved = pos; down = e.getX();
                getParent().requestDisallowInterceptTouchEvent(true); break;
            case MotionEvent.ACTION_MOVE:
                pos = Math.max(0, Math.min(1, saved + (e.getX() - down) / (getWidth() / 2f))); break;
            case MotionEvent.ACTION_UP:
                drag = false;
                float t = pos > .85f ? 1 : pos < .15f ? 0 : saved;
                pos = t;
                if (t != saved) { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); l.choose(t == 1 ? cmdR : cmdL); }
                break;
            case MotionEvent.ACTION_CANCEL:
                drag = false; pos = saved; break;
        }
        invalidate(); return true;
    }
}
