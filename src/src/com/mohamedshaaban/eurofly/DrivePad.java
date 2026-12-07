package com.mohamedshaaban.eurofly;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Continuous driving pad.
 *
 * Hold a finger on it and drag: up speeds up, down slows down, right and left steer.
 * There is no start button; the aircraft follows the finger.
 *
 * With a screen reader on, the reader's own gesture to touch a control is
 * "double tap and hold, then drag", which reaches this view as normal touch events.
 * As a second route the pad answers the reader's scroll actions: swipe up speeds up,
 * swipe down slows down, and two named actions steer.
 */
public final class DrivePad extends View {

    public interface Listener {
        void onSpeedDelta(float kmh);
        void onHeadingDelta(float deg);
        void onRelease();
    }

    private static final float SPEED_PER_PX = 2.2f;
    private static final float DEG_PER_PX = 0.55f;
    private static final int ACTION_TURN_RIGHT = 1001;
    private static final int ACTION_TURN_LEFT = 1002;
    private static final float STEP_SPEED = 60f;
    private static final float STEP_DEG = 15f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Listener listener;
    private float lastX, lastY;
    private boolean active;

    public DrivePad(Context c) {
        super(c);
        setFocusable(true);
        setClickable(true);
        paint.setTextAlign(Paint.Align.CENTER);
        setBackgroundColor(0xFF0B2237);
    }

    public void setListener(Listener l) { listener = l; }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        paint.setColor(0xFFFFFFFF);
        paint.setTextSize(getHeight() * 0.13f);
        c.drawText("↑ سرعة أعلى", getWidth() / 2f, getHeight() * 0.30f, paint);
        c.drawText("↓ سرعة أقل", getWidth() / 2f, getHeight() * 0.72f, paint);
        paint.setTextSize(getHeight() * 0.10f);
        c.drawText("← يمين", getWidth() * 0.22f, getHeight() / 2f, paint);
        c.drawText("شمال →", getWidth() * 0.78f, getHeight() / 2f, paint);
        paint.setTextSize(getHeight() * 0.09f);
        c.drawText("امسك واسحب", getWidth() / 2f, getHeight() * 0.52f, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getX();
                lastY = e.getY();
                active = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (!active) return true;
                float dx = e.getX() - lastX;
                float dy = e.getY() - lastY;
                lastX = e.getX();
                lastY = e.getY();
                if (listener != null) {
                    if (Math.abs(dy) > 0.5f) listener.onSpeedDelta(-dy * SPEED_PER_PX);
                    if (Math.abs(dx) > 0.5f) listener.onHeadingDelta(dx * DEG_PER_PX);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                active = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (listener != null) listener.onRelease();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_TURN_RIGHT, "اتجاه يمين"));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_TURN_LEFT, "اتجاه شمال"));
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle args) {
        if (listener != null) {
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) {
                listener.onSpeedDelta(STEP_SPEED);
                return true;
            }
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
                listener.onSpeedDelta(-STEP_SPEED);
                return true;
            }
            if (action == ACTION_TURN_RIGHT) {
                listener.onHeadingDelta(STEP_DEG);
                return true;
            }
            if (action == ACTION_TURN_LEFT) {
                listener.onHeadingDelta(-STEP_DEG);
                return true;
            }
        }
        return super.performAccessibilityAction(action, args);
    }
}
