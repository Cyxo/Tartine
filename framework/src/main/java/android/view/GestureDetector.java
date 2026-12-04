package android.view;

import android.content.Context;
import android.os.Handler;

/**
 * AOSP {@code android.view.GestureDetector} core touch gestures.
 *
 * <p>Ported behavior: {@code onDown} on every ACTION_DOWN, scroll callbacks
 * with the AOSP distance signs, single-tap on release inside the touch slop,
 * and a fling computed from the last motion sample's velocity. Double-tap,
 * show-press and long-press are timed gestures; the desktop Handler delivers
 * inline, so those timers are not scheduled (their listener entry points
 * still exist for linkage).
 */
public class GestureDetector {

    /** AOSP OnGestureListener. */
    public interface OnGestureListener {
        boolean onDown(MotionEvent e);

        void onShowPress(MotionEvent e);

        boolean onSingleTapUp(MotionEvent e);

        boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX,
                float distanceY);

        void onLongPress(MotionEvent e);

        boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX,
                float velocityY);
    }

    /** AOSP OnDoubleTapListener. */
    public interface OnDoubleTapListener {
        boolean onSingleTapConfirmed(MotionEvent e);

        boolean onDoubleTap(MotionEvent e);

        boolean onDoubleTapEvent(MotionEvent e);
    }

    /** AOSP OnContextClickListener. */
    public interface OnContextClickListener {
        boolean onContextClick(MotionEvent e);
    }

    /** AOSP SimpleOnGestureListener: every callback's default answer. */
    public static class SimpleOnGestureListener implements OnGestureListener,
            OnDoubleTapListener, OnContextClickListener {
        @Override
        public boolean onDown(MotionEvent e) {
            return false;
        }

        @Override
        public void onShowPress(MotionEvent e) {
        }

        @Override
        public boolean onSingleTapUp(MotionEvent e) {
            return false;
        }

        @Override
        public boolean onScroll(MotionEvent e1, MotionEvent e2,
                float distanceX, float distanceY) {
            return false;
        }

        @Override
        public void onLongPress(MotionEvent e) {
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX,
                float velocityY) {
            return false;
        }

        @Override
        public boolean onSingleTapConfirmed(MotionEvent e) {
            return false;
        }

        @Override
        public boolean onDoubleTap(MotionEvent e) {
            return false;
        }

        @Override
        public boolean onDoubleTapEvent(MotionEvent e) {
            return false;
        }

        @Override
        public boolean onContextClick(MotionEvent e) {
            return false;
        }
    }

    private static final int TOUCH_SLOP = 16;
    private static final float MIN_FLING_VELOCITY = 50f;
    private static final float MAX_FLING_VELOCITY = 8000f;

    private final OnGestureListener listener;
    private OnDoubleTapListener doubleTapListener;
    private OnContextClickListener contextClickListener;
    private boolean longpressEnabled = true;

    private MotionEvent downEvent;
    private float lastX;
    private float lastY;
    private long lastTime;
    private float velocityX;
    private float velocityY;
    private boolean moved;

    public GestureDetector(Context context, OnGestureListener listener) {
        this(context, listener, null);
    }

    public GestureDetector(Context context, OnGestureListener listener,
            Handler handler) {
        if (listener == null) {
            throw new NullPointerException("listener");
        }
        this.listener = listener;
    }

    public GestureDetector(OnGestureListener listener) {
        this(null, listener, null);
    }

    public GestureDetector(OnGestureListener listener, Handler handler) {
        this(null, listener, handler);
    }

    public void setOnDoubleTapListener(OnDoubleTapListener listener) {
        doubleTapListener = listener;
    }

    public void setOnContextClickListener(OnContextClickListener listener) {
        contextClickListener = listener;
    }

    public void setIsLongpressEnabled(boolean enabled) {
        longpressEnabled = enabled;
    }

    public boolean isLongpressEnabled() {
        return longpressEnabled;
    }

    /** AOSP onTouchEvent: feed one motion event through the gesture state. */
    public boolean onTouchEvent(MotionEvent event) {
        if (event == null) {
            return false;
        }
        int action = event.getActionMasked();
        float x = event.getX();
        float y = event.getY();
        long time = event.getEventTime();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downEvent = MotionEvent.obtain(event);
                lastX = x;
                lastY = y;
                lastTime = time;
                velocityX = 0;
                velocityY = 0;
                moved = false;
                return listener.onDown(event) | true;
            case MotionEvent.ACTION_MOVE: {
                if (downEvent == null) {
                    return false;
                }
                float dx = x - lastX;
                float dy = y - lastY;
                long dt = time - lastTime;
                if (dt > 0) {
                    velocityX = dx * 1000f / dt;
                    velocityY = dy * 1000f / dt;
                }
                lastX = x;
                lastY = y;
                lastTime = time;
                if (Math.abs(x - downEvent.getX()) > TOUCH_SLOP
                        || Math.abs(y - downEvent.getY()) > TOUCH_SLOP) {
                    moved = true;
                }
                // AOSP distances are previous-current, per pointer.
                return listener.onScroll(downEvent, event, -dx, -dy);
            }
            case MotionEvent.ACTION_UP: {
                if (downEvent == null) {
                    return false;
                }
                boolean handled;
                float speed = (float) Math.hypot(velocityX, velocityY);
                if (moved && speed >= MIN_FLING_VELOCITY) {
                    float scale = Math.min(1f, MAX_FLING_VELOCITY / speed);
                    handled = listener.onFling(downEvent, event,
                            velocityX * scale, velocityY * scale);
                } else {
                    handled = listener.onSingleTapUp(event);
                    if (doubleTapListener != null) {
                        handled |= doubleTapListener.onSingleTapConfirmed(event);
                    }
                }
                downEvent = null;
                return handled;
            }
            case MotionEvent.ACTION_CANCEL:
                downEvent = null;
                return false;
            default:
                return false;
        }
    }
}
