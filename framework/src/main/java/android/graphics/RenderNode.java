package android.graphics;

import tartine.gfx.GfxPicture;

    public class RenderNode {

    // Pivot state ported from aosp-mirror/platform_frameworks_base
    // graphics/java/android/graphics/RenderNode.java: on device these live
    // on the native side (nSetPivotX/nGetPivotX...); until a draw pipeline
    // exists the Java surface substitutes plain host fields with matching
    // semantics (setPivotX/setPivotY mark the pivot explicit and return
    // whether the value changed).

    protected float mPivotX;

    protected float mPivotY;

    protected boolean mPivotExplicitlySet;

    // Position state ported from the same file: on device the position
    // lives native-side (nGetLeft.../nSetLeftTopRightBottom); until a draw
    // pipeline exists these ints substitute for it. RenderingPosition
    // setters mark nothing (no invalidation machinery yet) and return
    // changed, matching the native boolean contracts.

    protected int mLeft;

    protected int mTop;

    protected int mRight;

    protected int mBottom;

    /** Substitutes nSetClipRect state (no read-back API used yet). */
    protected Rect mClipRectState;

    /**
     * Transform state ported from the same file: native-backed on device
     * (nSetElevation.../nGetRotationX...). Defaults match the identity
     * transform the native node starts with (scales 1.0, the rest 0);
     * mCameraDistance carries the View-documented 326.4 default instead of
     * the native -326.4 (we store positive pixels at native scale; the
     * sign flip lives in the getters/setters like the AOSP Java class).
     */

    protected float mElevation;

    protected float mTranslationX;

    protected float mTranslationY;

    protected float mTranslationZ;

    protected float mRotationX;

    protected float mRotationY;

    protected float mRotationZ;

    protected float mScaleX = 1.0f;

    protected float mScaleY = 1.0f;

    protected float mCameraDistance = -326.4f;

    /**
     * Alpha state ported from AOSP {@code RenderNode#getAlpha/setAlpha}
     * (native-backed there); 1.0 is the identity default. The software draw
     * path consumes this as a compositing-layer alpha.
     */
    protected float mAlpha = 1.0f;

    /**
     * Shadow colors and render effect ported from AOSP RenderProperties
     * (native-backed on device): both shadow colors default to opaque black,
     * the render effect to null. The raster path draws no shadows/effects
     * yet; the state round-trips.
     */
    protected int mAmbientShadowColor = 0xFF000000;

    protected int mSpotShadowColor = 0xFF000000;

    protected RenderEffect mRenderEffect;

    /*
     * Recording state (AOSP RenderNode.java:485-526): the RecordingCanvas in
     * progress plus the finished recorded picture that drawRenderNode
     * replays.
     */
    RecordingCanvas mCurrentRecordingCanvas;
    GfxPicture tartinePicture;

    /** The sealed recorded picture, replayed by Canvas#drawRenderNode. */
    GfxPicture tartinePicture() {
        return tartinePicture;
    }

    void tartineSetPicture(GfxPicture picture) {
        this.tartinePicture = picture;
    }

    /** AOSP ctor keeps the name on the native side only; body is empty. */
    public RenderNode(String arg0) {
    }

    public RecordingCanvas beginRecording() {
        // AOSP RenderNode.java:505-507: records at the node's own size.
        return beginRecording(getWidth(), getHeight());
    }

    public RecordingCanvas beginRecording(int arg0, int arg1) {
        // AOSP RenderNode.java:485-492: one recording at a time.
        if (mCurrentRecordingCanvas != null) {
            throw new IllegalStateException(
                    "Recording currently in progress - missing #endRecording() call?");
        }
        mCurrentRecordingCanvas = new RecordingCanvas(arg0, arg1);
        return mCurrentRecordingCanvas;
    }

    /** AOSP memory estimate: one ARGB bitmap's worth for the node bounds. */
    public long computeApproximateMemoryUsage() {
        return 4L * getWidth() * getHeight();
    }

    /** Ported from AOSP {@code RenderNode#discardDisplayList}: drop the picture. */
    public void discardDisplayList() {
        tartinePicture = null;
    }

    public void endRecording() {
        // AOSP RenderNode.java:517-526: seal and recycle; null state after.
        if (mCurrentRecordingCanvas == null) {
            throw new IllegalStateException(
                    "No recording in progress, forgot to call #beginRecording()?");
        }
        Canvas canvas = mCurrentRecordingCanvas;
        mCurrentRecordingCanvas = null;
        if (canvas instanceof RecordingCanvas) {
            ((RecordingCanvas) canvas).finishRecording(this);
        }
    }

    public float getAlpha() {
        return mAlpha;
    }

    public int getAmbientShadowColor() {
        return mAmbientShadowColor;
    }

    /** Ported from AOSP {@code RenderNode#getBottom} (native-backed there). */
    public int getBottom() {
        return mBottom;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java (getCameraDistance):
     * finite-positive guard lives on the setter; the stored value keeps the
     * native sign (getters negate). Default flips the View-documented
     * 326.4f so the pair round-trips the AOSP Java contract.
     */
    public float getCameraDistance() {
        return -mCameraDistance;
    }

    /** Ported from AOSP {@code RenderNode#getClipToBounds} (native there). */
    public boolean getClipToBounds() {
        return mClipToBounds;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java
     * (getClipToOutline/setClipToOutline): native-backed there; plain host
     * field substitutes until a draw pipeline exists (set returns whether
     * the value changed, per nSetClipToOutline).
     */
    protected boolean mClipToOutline;

    /** AOSP RenderProperties clip-to-bounds flag; defaults to true. */
    protected boolean mClipToBounds = true;

    /** AOSP outline for shadows/outline clipping; null means no outline. */
    protected Outline mOutline;

    /** AOSP RenderProperties behavior flags. */
    protected boolean mHasOverlappingRendering = true;
    protected boolean mForceDarkAllowed = true;
    protected boolean mUseCompositingLayer;
    protected boolean mProjectBackwards;
    protected boolean mProjectionReceiver;

    private static final java.util.concurrent.atomic.AtomicLong NEXT_UNIQUE_ID =
            new java.util.concurrent.atomic.AtomicLong(1);

    /** AOSP RenderNode unique id, assigned at construction. */
    private final long mUniqueId = NEXT_UNIQUE_ID.getAndIncrement();

    public boolean getClipToOutline() {
        return mClipToOutline;
    }

    /** Ported from AOSP {@code RenderNode#getElevation} (native there). */
    public float getElevation() {
        return mElevation;
    }

    public int getHeight() {
        // AOSP RenderNode.java:1477-1483: height is bottom - top.
        return mBottom - mTop;
    }

    /**
     * Ported from AOSP frameworks-base graphics/java/android/graphics/
     * RenderNode.java + RenderProperties::updateMatrix: the 2D leg composes
     * {@code T(translation) * T(pivot) * R(rotationZ) * S(scale) *
     * T(-pivot)} (Skia pre-concat order). The 3D rotationX/rotationY leg is
     * not modelled by the shell's 3x3 Matrix, so those components are
     * ignored (identity-axis), which matches a view with no 3D rotation.
     */
    public void getMatrix(Matrix arg0) {
        float pivotX = getPivotX();
        float pivotY = getPivotY();
        arg0.reset();
        arg0.setTranslate(mTranslationX, mTranslationY);
        arg0.preTranslate(pivotX, pivotY);
        arg0.preRotate(mRotationZ);
        arg0.preScale(mScaleX, mScaleY);
        arg0.preTranslate(-pivotX, -pivotY);
    }

    /**
     * Ported from AOSP {@code RenderNode#hasIdentityMatrix}: the transform is
     * the identity when nothing but the default scale (1) is set.
     */
    public boolean hasIdentityMatrix() {
        return mTranslationX == 0f && mTranslationY == 0f
                && mRotationX == 0f && mRotationY == 0f && mRotationZ == 0f
                && mScaleX == 1f && mScaleY == 1f;
    }

    /**
     * Ported from AOSP {@code RenderNode#getInverseMatrix}: the inverse of
     * {@link #getMatrix}. The shell writes the identity when the matrix is
     * singular (AOSP leaves the argument untouched only for a degenerate
     * transform, which the shell never builds).
     */
    public void getInverseMatrix(Matrix arg0) {
        Matrix forward = new Matrix();
        getMatrix(forward);
        forward.invert(arg0);
    }

    /** Ported from AOSP {@code RenderNode#getLeft} (native-backed there). */
    public int getLeft() {
        return mLeft;
    }

    /** AOSP pivot: an unset pivot follows the node's center on size changes. */
    public float getPivotX() {
        return mPivotExplicitlySet ? mPivotX : getWidth() / 2.0f;
    }

    public float getPivotY() {
        return mPivotExplicitlySet ? mPivotY : getHeight() / 2.0f;
    }

    /** Ported from AOSP {@code RenderNode#getRight} (native-backed there). */
    public int getRight() {
        return mRight;
    }

    /** Ported from AOSP {@code RenderNode#getRotationX} (native there). */
    public float getRotationX() {
        return mRotationX;
    }

    public float getRotationY() {
        return mRotationY;
    }

    public float getRotationZ() {
        return mRotationZ;
    }

    /** Ported from AOSP {@code RenderNode#getScaleX} (identity 1 default). */
    public float getScaleX() {
        return mScaleX;
    }

    public float getScaleY() {
        return mScaleY;
    }

    public int getSpotShadowColor() {
        return mSpotShadowColor;
    }

    /** Ported from AOSP {@code RenderNode#getTop} (native-backed there). */
    public int getTop() {
        return mTop;
    }

    public float getTranslationX() {
        // AOSP RenderNode.java:1131 (nGetTranslationX native there; plain
        // field substitute here, see fields note).
        return mTranslationX;
    }

    public float getTranslationY() {
        // AOSP RenderNode.java:1152 (nGetTranslationY; plain field).
        return mTranslationY;
    }

    public float getTranslationZ() {
        // AOSP RenderNode.java translated-Z leg (nGetTranslationZ native
        // there; plain field substitute).
        return mTranslationZ;
    }

    /** Ported from AOSP {@code RenderNode#getUniqueId} (native there). */
    public long getUniqueId() {
        return mUniqueId;
    }

    /** Ported from AOSP {@code RenderNode#getUseCompositingLayer} (native there). */
    public boolean getUseCompositingLayer() {
        return mUseCompositingLayer;
    }

    public int getWidth() {
        // AOSP RenderNode.java:1468-1475: width is right - left.
        return mRight - mLeft;
    }

    public boolean hasDisplayList() {
        // AOSP RenderNode.java:573-575 (nIsValid): a valid picture marks the
        // display list.
        return tartinePicture != null;
    }

    /** Ported from AOSP {@code RenderNode#hasOverlappingRendering} (native there). */
    public boolean hasOverlappingRendering() {
        return mHasOverlappingRendering;
    }

    /**
     * Ported from AOSP RenderProperties::hasShadow: an elevation or a
     * non-black ambient/spot shadow color means the node paints a shadow.
     */
    public boolean hasShadow() {
        return mElevation > 0
                || mAmbientShadowColor != 0xFF000000
                || mSpotShadowColor != 0xFF000000;
    }

    /** Ported from AOSP {@code RenderNode#isForceDarkAllowed} (native there). */
    public boolean isForceDarkAllowed() {
        return mForceDarkAllowed;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java (isPivotExplicitlySet):
     * false until a setPivotX/setPivotY runs; resetPivot pending.
     */
    public boolean isPivotExplicitlySet() {
        return mPivotExplicitlySet;
    }

    /**
     * Ported from AOSP {@code RenderNode#offsetLeftAndRight} /
     * {@code #offsetTopAndBottom}: native-backed there (nOffset...), a plain
     * shift of the stored bounds here; the boolean reports whether the
     * position moved.
     */
    public boolean offsetLeftAndRight(int arg0) {
        boolean changed = arg0 != 0;
        mLeft += arg0;
        mRight += arg0;
        return changed;
    }

    public boolean offsetTopAndBottom(int arg0) {
        boolean changed = arg0 != 0;
        mTop += arg0;
        mBottom += arg0;
        return changed;
    }

    /**
     * Ported from AOSP {@code RenderNode#resetPivot}: the native call returns
     * whether an explicit pivot was set before the reset.
     */
    public boolean resetPivot() {
        boolean changed = mPivotExplicitlySet;
        mPivotExplicitlySet = false;
        mPivotX = 0.0f;
        mPivotY = 0.0f;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setAmbientShadowColor} semantics. */
    public boolean setAmbientShadowColor(int arg0) {
        boolean changed = arg0 != mAmbientShadowColor;
        mAmbientShadowColor = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setCameraDistance} semantics. */
    public boolean setCameraDistance(float arg0) {
        if (!Float.isFinite(arg0) || arg0 < 0.0f) {
            throw new IllegalArgumentException("distance must be finite & positive, given="
                    + arg0);
        }
        boolean changed = arg0 != -mCameraDistance;
        mCameraDistance = -arg0;
        return changed;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java (setClipRect):
     * native-backed there (nSetClipRect); substitutes a stored Rect and
     * returns whether the bounds changed.
     */
    public boolean setClipRect(Rect arg0) {
        boolean changed;
        if (mClipRectState == null ? arg0 != null
                : !mClipRectState.equals(arg0)) {
            changed = true;
        } else {
            changed = false;
        }
        if (arg0 != null) {
            if (mClipRectState == null) {
                mClipRectState = new Rect(arg0);
            } else {
                mClipRectState.set(arg0);
            }
        } else {
            mClipRectState = null;
        }
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setAlpha} semantics. */
    public boolean setAlpha(float arg0) {
        boolean changed = arg0 != mAlpha;
        mAlpha = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setClipToBounds} semantics. */
    public boolean setClipToBounds(boolean arg0) {
        boolean changed = mClipToBounds != arg0;
        mClipToBounds = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setClipToOutline} semantics. */
    public boolean setClipToOutline(boolean arg0) {
        boolean changed = mClipToOutline != arg0;
        mClipToOutline = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setElevation} semantics. */
    public boolean setElevation(float arg0) {
        boolean changed = arg0 != mElevation;
        mElevation = arg0;
        return changed;
    }

    /** AOSP force-dark flag; the raster path does not force-darken yet. */
    public boolean setForceDarkAllowed(boolean arg0) {
        boolean changed = mForceDarkAllowed != arg0;
        mForceDarkAllowed = arg0;
        return changed;
    }

    /** AOSP overlapping-rendering flag, returned by hasOverlappingRendering. */
    public boolean setHasOverlappingRendering(boolean arg0) {
        boolean changed = mHasOverlappingRendering != arg0;
        mHasOverlappingRendering = arg0;
        return changed;
    }

    /** AOSP setOutline: stores the outline used for shadow/clip state. */
    public boolean setOutline(Outline arg0) {
        mOutline = arg0;
        return true;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java (setPivotX): marks the
     * pivot explicit and returns whether the value changed (native
     * nSetPivotX semantics).
     */
    public boolean setPivotX(float arg0) {
        boolean changed = !mPivotExplicitlySet || arg0 != mPivotX;
        mPivotX = arg0;
        mPivotExplicitlySet = true;
        return changed;
    }

    public boolean setPivotY(float arg0) {
        boolean changed = !mPivotExplicitlySet || arg0 != mPivotY;
        mPivotY = arg0;
        mPivotExplicitlySet = true;
        return changed;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * graphics/java/android/graphics/RenderNode.java (setPosition(Rect) /
     * setPosition(IIII) / setLeftTopRightBottom): all three delegate to the
     * native setLeftTopRightBottom on device; here one plain-core setter
     * backs them and returns whether the bounds changed.
     */
    public boolean setPosition(Rect arg0) {
        return setLeftTopRightBottomCore(arg0.left, arg0.top, arg0.right, arg0.bottom);
    }

    public boolean setPosition(int arg0, int arg1, int arg2, int arg3) {
        return setLeftTopRightBottomCore(arg0, arg1, arg2, arg3);
    }

    public boolean setLeftTopRightBottom(int arg0, int arg1, int arg2, int arg3) {
        return setLeftTopRightBottomCore(arg0, arg1, arg2, arg3);
    }

    private boolean setLeftTopRightBottomCore(int left, int top, int right, int bottom) {
        boolean changed = mLeft != left || mTop != top
                || mRight != right || mBottom != bottom;
        mLeft = left;
        mTop = top;
        mRight = right;
        mBottom = bottom;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setProjectBackwards} (native there). */
    public boolean setProjectBackwards(boolean arg0) {
        boolean changed = mProjectBackwards != arg0;
        mProjectBackwards = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setProjectionReceiver} (native there). */
    public boolean setProjectionReceiver(boolean arg0) {
        boolean changed = mProjectionReceiver != arg0;
        mProjectionReceiver = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#getRenderEffect}. */
    public RenderEffect getRenderEffect() {
        return mRenderEffect;
    }

    /** Ported from AOSP {@code RenderNode#setRenderEffect} semantics. */
    public boolean setRenderEffect(RenderEffect arg0) {
        boolean changed = arg0 != mRenderEffect;
        mRenderEffect = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setRotationX} semantics. */
    public boolean setRotationX(float arg0) {
        boolean changed = arg0 != mRotationX;
        mRotationX = arg0;
        return changed;
    }

    public boolean setRotationY(float arg0) {
        boolean changed = arg0 != mRotationY;
        mRotationY = arg0;
        return changed;
    }

    public boolean setRotationZ(float arg0) {
        boolean changed = arg0 != mRotationZ;
        mRotationZ = arg0;
        return changed;
    }

    public boolean setScaleX(float arg0) {
        boolean changed = arg0 != mScaleX;
        mScaleX = arg0;
        return changed;
    }

    public boolean setScaleY(float arg0) {
        boolean changed = arg0 != mScaleY;
        mScaleY = arg0;
        return changed;
    }

    /** Ported from AOSP {@code RenderNode#setSpotShadowColor} semantics. */
    public boolean setSpotShadowColor(int arg0) {
        boolean changed = arg0 != mSpotShadowColor;
        mSpotShadowColor = arg0;
        return changed;
    }

    public boolean setTranslationX(float arg0) {
        boolean changed = arg0 != mTranslationX;
        mTranslationX = arg0;
        return changed;
    }

    public boolean setTranslationY(float arg0) {
        boolean changed = arg0 != mTranslationY;
        mTranslationY = arg0;
        return changed;
    }

    public boolean setTranslationZ(float arg0) {
        boolean changed = arg0 != mTranslationZ;
        mTranslationZ = arg0;
        return changed;
    }

    /**
     * Ported from AOSP {@code RenderNode#setUseCompositingLayer}: the paint
     * filters the layer on device; the raster path only tracks the flag.
     */
    public boolean setUseCompositingLayer(boolean arg0, Paint arg1) {
        boolean changed = mUseCompositingLayer != arg0;
        mUseCompositingLayer = arg0;
        return changed;
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public RenderNode() {
        }
    }
