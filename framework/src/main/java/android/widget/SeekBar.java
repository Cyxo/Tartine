package android.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

/**
 * Tartine: draggable progress bar, mirroring AOSP
 * {@code android.widget.SeekBar}. The horizontal position maps linearly onto
 * the bar's min/max range; tracking callbacks bracket the drag.
 */
public class SeekBar extends ProgressBar {

    public interface OnSeekBarChangeListener {
        void onProgressChanged(SeekBar seekBar, int progress,
                boolean fromUser);

        void onStartTrackingTouch(SeekBar seekBar);

        void onStopTrackingTouch(SeekBar seekBar);
    }

    private OnSeekBarChangeListener mOnSeekBarChangeListener;
    private boolean mTracking;

    public SeekBar(Context context) {
        this(context, null);
    }

    public SeekBar(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SeekBar(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public SeekBar(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        setClickable(true);
    }

    public void setOnSeekBarChangeListener(
            OnSeekBarChangeListener listener) {
        mOnSeekBarChangeListener = listener;
    }

    public void setThumb(android.graphics.drawable.Drawable thumb) {
    }

    public void setThumbOffset(int thumbOffset) {
    }

    public void setKeyProgressIncrement(int increment) {
    }

    public void setProgress(int progress, boolean animate) {
        super.setProgress(progress, animate);
        if (mOnSeekBarChangeListener != null) {
            mOnSeekBarChangeListener.onProgressChanged(this, getProgress(),
                    false);
        }
    }

    public void setProgress(int progress) {
        setProgress(progress, false);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mTracking = true;
                updateFromTouch(event.getX());
                if (mOnSeekBarChangeListener != null) {
                    mOnSeekBarChangeListener.onStartTrackingTouch(this);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (mTracking) {
                    updateFromTouch(event.getX());
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (mTracking) {
                    mTracking = false;
                    if (mOnSeekBarChangeListener != null) {
                        mOnSeekBarChangeListener.onStopTrackingTouch(this);
                    }
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    private void updateFromTouch(float x) {
        int width = Math.max(1, getWidth() - getPaddingLeft()
                - getPaddingRight());
        float fraction = Math.max(0.0f, Math.min(1.0f,
                (x - getPaddingLeft()) / width));
        int progress = getMin() + Math.round(fraction
                * (getMax() - getMin()));
        if (progress != getProgress()) {
            super.setProgress(progress);
            if (mOnSeekBarChangeListener != null) {
                mOnSeekBarChangeListener.onProgressChanged(this, getProgress(),
                        true);
            }
        }
    }
}
