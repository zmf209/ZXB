package com.dsh.exam;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;

/**
 * 答题卡图片控件：
 * · 单指跟手拖动，越界时带阻尼
 * · 松手后按速度惯性滑动，再回弹到合法区域
 * · 双指缩放（以两指中心为锚点），松手自动整定
 * · 双击在「适应屏幕」与 2.5 倍之间平滑缩放
 * · 未放大时左右滑/点左右两侧翻页
 */
public class ZoomView extends ImageView {

    public interface OnSwipe {
        void onPrev();
        void onNext();
    }

    OnSwipe swipe;

    public void setOnSwipe(OnSwipe s) {
        swipe = s;
    }

    // 当前变换：缩放 s，左上角偏移 tx/ty（视图坐标系）
    float s = 1f, baseScale = 1f, tx = 0f, ty = 0f;
    float iw = 0f, ih = 0f;

    float lastX, lastY, downX, downY;
    ValueAnimator anim;
    VelocityTracker tracker;
    ScaleGestureDetector sd;
    GestureDetector gd;

    public ZoomView(Context c) {
        super(c);
        setScaleType(ScaleType.MATRIX);

        sd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                float ns = s * d.getScaleFactor();
                float min = baseScale * 0.9f, max = baseScale * 8f;
                if (ns < min) ns = min;
                if (ns > max) ns = max;
                if (s <= 0) return true;
                float k = ns / s;
                // 以两指中心为锚点缩放
                tx = d.getFocusX() - (d.getFocusX() - tx) * k;
                ty = d.getFocusY() - (d.getFocusY() - ty) * k;
                s = ns;
                apply();
                return true;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector d) {
                settle();
            }
        });

        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) { return true; }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                if (!isZoomed()) {
                    if (Math.abs(vx) < Math.abs(vy)) return false;
                    float dx = e2.getX() - e1.getX();
                    if (dx < -Ui.dp(getContext(), 56) && swipe != null) { swipe.onNext(); return true; }
                    if (dx > Ui.dp(getContext(), 56) && swipe != null) { swipe.onPrev(); return true; }
                    return false;
                }
                flingBy(vx, vy);
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                if (swipe == null || isZoomed()) return false;
                if (e.getX() > getWidth() * 0.72f) swipe.onNext();
                else if (e.getX() < getWidth() * 0.28f) swipe.onPrev();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                float target = s > baseScale * 1.4f ? baseScale : baseScale * 2.5f;
                float k = target / s;
                float ntx = e.getX() - (e.getX() - tx) * k;
                float nty = e.getY() - (e.getY() - ty) * k;
                animateTo(target, ntx, nty, 280);
                return true;
            }
        });
    }

    /** 适应控件：整图可见、居中 */
    public void fit() {
        Drawable d = getDrawable();
        if (d == null || getWidth() == 0 || getHeight() == 0) return;
        iw = d.getIntrinsicWidth();
        ih = d.getIntrinsicHeight();
        if (iw <= 0 || ih <= 0) return;
        baseScale = Math.min(getWidth() / iw, getHeight() / ih);
        s = baseScale;
        tx = (getWidth() - iw * s) / 2f;
        ty = (getHeight() - ih * s) / 2f;
        apply();
    }

    public boolean isZoomed() {
        return s > baseScale * 1.05f;
    }

    void apply() {
        Matrix m = new Matrix();
        m.setScale(s, s);
        m.postTranslate(tx, ty);
        setImageMatrix(m);
    }

    // ---------------- 边界 ----------------

    float minTx() { return Math.min(0, getWidth() - iw * s); }
    float maxTx() { return Math.max(0, (getWidth() - iw * s) / 2f); }
    float minTy() { return Math.min(0, getHeight() - ih * s); }
    float maxTy() { return Math.max(0, (getHeight() - ih * s) / 2f); }

    /** 合法位置：图比控件小时居中，大时允许在 ±(尺寸差) 内移动 */
    float clampTx(float v) {
        if (iw * s <= getWidth()) return (getWidth() - iw * s) / 2f;
        return Math.max(getWidth() - iw * s, Math.min(0, v));
    }

    float clampTy(float v) {
        if (ih * s <= getHeight()) return (getHeight() - ih * s) / 2f;
        return Math.max(getHeight() - ih * s, Math.min(0, v));
    }

    /** 松手/缩放结束：不等值就平滑整定回合法区域 */
    void settle() {
        float ctx = clampTx(tx), cty = clampTy(ty);
        float cs = Math.max(baseScale * 0.9f, Math.min(baseScale * 8f, s));
        if (Math.abs(ctx - tx) < 0.5f && Math.abs(cty - ty) < 0.5f
                && Math.abs(cs - s) < 0.001f) return;
        animateTo(cs, ctx, cty, 260);
    }

    void animateTo(final float targetS, final float targetTx, final float targetTy, int dur) {
        if (anim != null) anim.cancel();
        final float s0 = s, tx0 = tx, ty0 = ty;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(dur);
        anim.setInterpolator(new OvershootInterpolator(0.45f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float p = (Float) a.getAnimatedValue();
                s = s0 + (targetS - s0) * p;
                tx = tx0 + (targetTx - tx0) * p;
                ty = ty0 + (targetTy - ty0) * p;
                apply();
            }
        });
        anim.start();
    }

    /** 惯性滑动：按松手速度继续滑一段，再整定 */
    void flingBy(float vx, float vy) {
        final float dx = vx * 0.28f, dy = vy * 0.28f;
        if (anim != null) anim.cancel();
        final float tx0 = tx, ty0 = ty;
        final float targetTx = clampTx(tx + dx);
        final float targetTy = clampTy(ty + dy);
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(320);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float p = (Float) a.getAnimatedValue();
                tx = tx0 + (targetTx - tx0) * p;
                ty = ty0 + (targetTy - ty0) * p;
                apply();
            }
        });
        anim.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        fit();
    }

    @Override
    public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        post(new Runnable() { public void run() { fit(); } });
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        sd.onTouchEvent(e);
        gd.onTouchEvent(e);

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (anim != null) anim.cancel();
                lastX = e.getX();
                lastY = e.getY();
                downX = e.getX();
                downY = e.getY();
                if (tracker == null) tracker = VelocityTracker.obtain();
                tracker.clear();
                tracker.addMovement(e);
                break;
            case MotionEvent.ACTION_MOVE:
                if (tracker != null) tracker.addMovement(e);
                // 双指时交给缩放，单指时拖动
                if (!sd.isInProgress() && e.getPointerCount() == 1) {
                    float dx = e.getX() - lastX;
                    float dy = e.getY() - lastY;
                    lastX = e.getX();
                    lastY = e.getY();
                    // 越界阻尼：拖出边界时只跟手 40%
                    float nx = tx + dx, ny = ty + dy;
                    if (nx > clampTx(nx)) nx = tx + dx * 0.4f;
                    if (nx < clampTx(nx)) nx = tx + dx * 0.4f;
                    if (ny > clampTy(ny)) ny = ty + dy * 0.4f;
                    if (ny < clampTy(ny)) ny = ty + dy * 0.4f;
                    tx = nx;
                    ty = ny;
                    apply();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (tracker != null) tracker.addMovement(e);
                if (tracker != null) tracker.computeCurrentVelocity(1000);
                float vx = tracker == null ? 0 : tracker.getXVelocity();
                float vy = tracker == null ? 0 : tracker.getYVelocity();
                float dxTotal = e.getX() - downX;
                float dyTotal = e.getY() - downY;

                // 放大状态下：已顶到图片边界时，较大幅度继续推 → 翻页
                if (isZoomed() && Math.abs(dxTotal) > Math.abs(dyTotal)) {
                    boolean atLeft = iw * s <= getWidth() || tx >= -1f;
                    boolean atRight = iw * s <= getWidth() || tx <= getWidth() - iw * s + 1f;
                    float need = Ui.dp(getContext(), 90);
                    float fastNeed = Ui.dp(getContext(), 36);
                    if (atLeft && (dxTotal > need || (dxTotal > fastNeed && vx > 900))) {
                        if (swipe != null) swipe.onPrev();
                        if (anim != null) anim.cancel();
                        if (tracker != null) { tracker.recycle(); tracker = null; }
                        return true;
                    }
                    if (atRight && (dxTotal < -need || (dxTotal < -fastNeed && vx < -900))) {
                        if (swipe != null) swipe.onNext();
                        if (anim != null) anim.cancel();
                        if (tracker != null) { tracker.recycle(); tracker = null; }
                        return true;
                    }
                }

                if (isZoomed() && (Math.abs(vx) > 250 || Math.abs(vy) > 250)) flingBy(vx, vy);
                else settle();
                if (tracker != null) { tracker.recycle(); tracker = null; }
                break;
        }
        return true;
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        if (tracker != null) { tracker.recycle(); tracker = null; }
        super.onDetachedFromWindow();
    }
}
