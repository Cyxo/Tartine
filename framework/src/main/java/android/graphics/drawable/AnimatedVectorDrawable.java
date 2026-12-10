package android.graphics.drawable;

import android.content.res.Resources;
import android.util.AttributeSet;
import org.xmlpull.v1.XmlPullParser;

/**
 * AOSP {@code AnimatedVectorDrawable}: an animated vector drawable. The drawn
 * artwork is the {@code android:drawable} base vector; the {@code <target>}
 * animators are parsed leniently and applied instantly (no animator engine
 * yet), so the icon renders its static vector instead of failing inflation.
 */
public class AnimatedVectorDrawable extends DrawableWrapper
        implements Animatable {

    private static final int ATTR_DRAWABLE = 0x01010199;

    public AnimatedVectorDrawable() {
        super(null);
    }

    @Override
    public void inflate(Resources resources, XmlPullParser parser,
            AttributeSet attrs, Resources.Theme theme) {
        super.inflate(resources, parser, attrs, theme);
        android.content.res.TypedArray a = resources.obtainAttributes(attrs,
                new int[] {ATTR_DRAWABLE});
        try {
            int drawableId = a.getResourceId(0, 0);
            if (drawableId != 0) {
                setDrawable(resources.getDrawable(drawableId, theme));
            }
        } finally {
            a.recycle();
        }
    }

    @Override
    public void start() {
        // The base vector is drawn statically; animator targets are not driven.
    }

    @Override
    public void stop() {
    }

    @Override
    public boolean isRunning() {
        return false;
    }
}