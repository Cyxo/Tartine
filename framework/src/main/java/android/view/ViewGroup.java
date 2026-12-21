package android.view;

import android.animation.LayoutTransition;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.Region;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.Animation;
import android.view.animation.LayoutAnimationController;
import android.view.animation.Transformation;
import android.view.autofill.AutofillId;
import android.view.translation.TranslationCapability;
import android.view.translation.ViewTranslationRequest;
import android.window.OnBackInvokedDispatcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

    public class ViewGroup extends View implements ViewManager, ViewParent {

    protected static final int CLIP_TO_PADDING_MASK = 34;
    public static final int FOCUS_AFTER_DESCENDANTS = 262144;
    public static final int FOCUS_BEFORE_DESCENDANTS = 131072;
    public static final int FOCUS_BLOCK_DESCENDANTS = 393216;
    public static final int LAYOUT_MODE_CLIP_BOUNDS = 0;
    public static final int LAYOUT_MODE_OPTICAL_BOUNDS = 1;
    public static final int PERSISTENT_ALL_CACHES = 3;
    public static final int PERSISTENT_ANIMATION_CACHE = 1;
    public static final int PERSISTENT_NO_CACHE = 0;
    public static final int PERSISTENT_SCROLLING_CACHE = 2;

    /** AOSP ViewGroup(Context) (line 702-704): chains this(context, null). */
    public ViewGroup(Context arg0) {
        this(arg0, null);
    }

    /** AOSP ViewGroup(Context, AttributeSet) (line 706-708): chains
     * this(context, attrs, 0); the shell keeps the chain (the
     * attribute-flavored members flatten onto the View seed). */
    public ViewGroup(Context arg0, AttributeSet arg1) {
        this(arg0, arg1, 0);
    }

    /** AOSP ViewGroup(Context, AttributeSet, int defStyleAttr) (lines
     * 710-712): chains this(..., defStyleAttr, 0). */
    public ViewGroup(Context arg0, AttributeSet arg1, int arg2) {
        this(arg0, arg1, arg2, 0);
    }

    /**
     * AOSP ViewGroup(Context, AttributeSet, int, int) (lines 714-718):
     * super-chains then runs initViewGroup()/initFromAttributes(). The
     * shell carries the super seed plus the staged flag seeds
     * (initViewGroup); initFromAttributes defers with the XML-attr
     * machinery.
     */
    public ViewGroup(Context arg0, AttributeSet arg1, int arg2,
            int arg3) {
        super(arg0, arg1, arg2, arg3);
        initViewGroup();
    }

    /**
     * AOSP ViewGroup.initViewGroup (lines 721-739): the device seeds
     * WILL_NOT_DRAW, the clip/animation flag family, descendant
     * focusability and the mChildren array; the shell seeds the staged
     * flag bits only (see the mGroupFlags staging note — draw-chain
     * readers), while the children live in the mChildren list defaulting
     * empty.
     */
    private void initViewGroup() {
        mGroupFlags |= FLAG_CLIP_CHILDREN;
        mGroupFlags |= FLAG_CLIP_TO_PADDING;
    }

    public void addChildrenForAccessibility(ArrayList<View> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->addChildrenForAccessibility(Ljava/util/ArrayList;)V");
    }

    public void addExtraDataToAccessibilityNodeInfo(AccessibilityNodeInfo arg0, String arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->addExtraDataToAccessibilityNodeInfo(Landroid/view/accessibility/AccessibilityNodeInfo;Ljava/lang/String;Landroid/os/Bundle;)V");
    }

    public void addFocusables(ArrayList<View> arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->addFocusables(Ljava/util/ArrayList;II)V");
    }

    public void addKeyboardNavigationClusters(Collection<View> arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->addKeyboardNavigationClusters(Ljava/util/Collection;I)V");
    }

    /** AOSP addStatesFromChildren: FLAG_ADD_STATES_FROM_CHILDREN. */
    public boolean addStatesFromChildren() {
        return mAddStatesFromChildren;
    }

    public void addTouchables(ArrayList<View> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->addTouchables(Ljava/util/ArrayList;)V");
    }

    // Ported from aosp-mirror/platform_frameworks_base core/java/android/view/ViewGroup.java:
    // every overload funnels through the virtual addView(View, int,
    // LayoutParams), so a subclass override (Material's TextInputLayout
    // reparents an EditText into its box) sees inflater and app adds alike.
    // addView null-checks are IllegalArgumentException and live in the
    // addView overloads (addViewInLayout itself performs none; a null child
    // would trip NPEs deeper in attachViewToParent on device).
    public void addView(View arg0) {
        addView(arg0, -1);
    }

    public void addView(View arg0, int arg1) {
        if (arg0 == null) {
            throw new IllegalArgumentException("Cannot add a null child view to a ViewGroup");
        }
        ViewGroup.LayoutParams params = arg0.getLayoutParams();
        if (params == null) {
            params = generateDefaultLayoutParams();
            if (params == null) {
                throw new IllegalArgumentException(
                        "generateDefaultLayoutParams() cannot return null");
            }
        }
        addView(arg0, arg1, params);
    }

    public void addView(View arg0, ViewGroup.LayoutParams arg1) {
        addView(arg0, -1, arg1);
    }

    public void addView(View arg0, int arg1, ViewGroup.LayoutParams arg2) {
        if (arg0 == null) {
            throw new IllegalArgumentException("Cannot add a null child view to a ViewGroup");
        }
        addViewInLayout(arg0, arg1, arg2, false);
    }

    public void addView(View arg0, int arg1, int arg2) {
        ViewGroup.LayoutParams params = generateDefaultLayoutParams();
        if (params == null) {
            throw new IllegalArgumentException(
                    "generateDefaultLayoutParams() cannot return null");
        }
        params.width = arg1;
        params.height = arg2;
        addView(arg0, -1, params);
    }

    /**
     * Child registry for the ported child-management surface. Named to
     * match the model key the interpreter syncs ({@code
     * ViewGroup;.mChildren}); the interpreter unbridges entries back to
     * their model objects after every mirror call, so old model-state
     * readers (window attach, attach propagation) keep working. Not
     * final: the interpreter swaps in the synced list object per call,
     * and between syncs the contents are a mirror/model mix.
     */
    private List<View> mChildren =
            new ArrayList<View>();

    /** AOSP ViewGroup.mFocused: the direct child owning the focused branch. */
    private View mFocused;

    private OnHierarchyChangeListener mOnHierarchyChangeListener;

    /** AOSP FLAG_ADD_STATES_FROM_CHILDREN, as a plain boolean. */
    private boolean mAddStatesFromChildren;

    /** AOSP FLAG_CHILDREN_DRAWING_ORDER_ENABLED, as a plain boolean. */
    private boolean mChildrenDrawingOrderEnabled;

    /**
     * AOSP FLAG_NOTIFY_CHILDREN_ON_DRAWABLE_STATE_CHANGE (0x10000), staged
     * as a plain boolean: mGroupFlags keeps only the two draw bits and is
     * lazily seeded, so a new bit there would defeat that seeding.
     */
    private boolean mNotifyChildrenOnDrawableStateChange;

    /** AOSP FOCUS_*_DESCENDANTS bits, staged as a plain field. */
    private int mDescendantFocusability = FOCUS_BEFORE_DESCENDANTS;

    /** AOSP ViewGroup.mNestedScrollAxes: axes accepted from a nested child. */
    private int mNestedScrollAxes;
    private int mInsetsAnimationDispatchMode =
            WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE;

    /**
     * Attach child during an inflight layout pass. Composition attaches the
     * content root here; the params walk through the child's own
     * setLayoutParams (identity preserved), index -1 appends, and the
     * matched View entry keeps reference identity across mirror bridging.
     */
    protected boolean addViewInLayout(View arg0, int arg1,
            ViewGroup.LayoutParams arg2) {
        return addViewInLayout(arg0, arg1, arg2, false);
    }

    protected boolean addViewInLayout(View arg0, int arg1,
            ViewGroup.LayoutParams arg2, boolean arg3) {
        List<View> children = mChildren;
        // Ported from AOSP ViewGroup#addView-to-addViewInLayout flow: null
        // params falls back to generateDefaultLayoutParams() (the base
        // returns a WRAP_CONTENT pair, never null), and params of another
        // family are converted through generateLayoutParams (AOSP
        // addViewInner's checkLayoutParams gate), so a FrameLayout never
        // measures a bare ViewGroup.LayoutParams.
        ViewGroup.LayoutParams params = arg2 == null
                ? generateDefaultLayoutParams() : arg2;
        if (!checkLayoutParams(params)) {
            params = generateLayoutParams(params);
        }
        arg0.setLayoutParams(params);
        arg0.mParent = this;
        if (mAttached != 0) {
            arg0.mAttached = 1;
        }
        if (arg1 >= 0 && arg1 < children.size()) {
            children.add(arg1, arg0);
        } else {
            children.add(arg0);
        }
        // AOSP ViewGroup.java:5343-5345 (addViewInner): a child that
        // duplicates its parent's state makes the group push state changes
        // down to it.
        if (arg0.isDuplicateParentStateEnabled()) {
            mNotifyChildrenOnDrawableStateChange = true;
        }
        if (mAttachInfo != null) {
            arg0.dispatchAttachedToWindow(mAttachInfo,
                    mAttachInfo.mWindowVisibility);
        }
        if (arg0.hasFocus()) {
            requestChildFocus(arg0, arg0.findFocus());
        }
        notifyViewAdded(arg0);
        // AOSP ViewGroup.addViewInner: a new child always schedules a
        // traversal unless the caller is already inside a layout pass.
        if (!arg3) {
            requestLayout();
        }
        return true;
    }

    private void notifyViewAdded(View child) {
        onViewAdded(child);
        if (mOnHierarchyChangeListener != null) {
            mOnHierarchyChangeListener.onChildViewAdded(this, child);
        }
    }

    private void notifyViewRemoved(View child) {
        onViewRemoved(child);
        if (mOnHierarchyChangeListener != null) {
            mOnHierarchyChangeListener.onChildViewRemoved(this, child);
        }
    }

    /**
     * AOSP ViewGroup.findViewTraversal: a depth-first walk over every child,
     * including GONE subtrees, answering the first view whose id matches (the
     * container itself first, then each child subtree).
     */
    @Override
    @SuppressWarnings("unchecked")
    protected <T extends View> T findViewTraversal(int arg0) {
        if (getId() == arg0) {
            return (T) this;
        }
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            final View child = children.get(i);
            if (child.getId() == arg0) {
                return (T) child;
            }
            if (child instanceof ViewGroup) {
                T found = ((ViewGroup) child).findViewTraversal(arg0);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected <T extends View> T findViewWithTagTraversal(Object arg0) {
        if (arg0.equals(getTag())) {
            return (T) this;
        }
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            View child = children.get(i);
            if (child == null) {
                continue;
            }
            if (arg0.equals(child.getTag())) {
                return (T) child;
            }
            T found = child.findViewWithTagTraversal(arg0);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Override
    void dispatchAttachedToWindow(View.AttachInfo info, int visibility) {
        super.dispatchAttachedToWindow(info, visibility);
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            children.get(i).dispatchAttachedToWindow(info, visibility);
        }
    }

    @Override
    void dispatchDetachedFromWindow() {
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            children.get(i).dispatchDetachedFromWindow();
        }
        super.dispatchDetachedFromWindow();
    }

    /**
     * Base addView family: same attach semantics as the inflight variant,
     * params null means the (null) base default, index -1 appends. The
     * (View, int) / (View, int, ...) index overloads route here on device;
     * their port stays UOE until a probe wall needs them.
     */

    protected void attachLayoutAnimationParameters(View arg0, ViewGroup.LayoutParams arg1, int arg2, int arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->attachLayoutAnimationParameters(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;II)V");
    }

    /**
     * AOSP ViewGroup.attachViewToParent: put back a previously detached child
     * without the addView bookkeeping. AOSP also clears PFLAG_FORCE_LAYOUT
     * because the LayoutManager measures and lays the child out explicitly;
     * the shell simply re-measures on the next pass instead, which yields the
     * same frame.
     */
    protected void attachViewToParent(View child, int index,
            ViewGroup.LayoutParams params) {
        child.setLayoutParams(params);
        List<View> children = mChildren;
        if (index < 0 || index >= children.size()) {
            children.add(child);
        } else {
            children.add(index, child);
        }
        child.mParent = this;
        if (mAttached != 0) {
            child.mAttached = 1;
        }
        if (mAttachInfo != null) {
            child.dispatchAttachedToWindow(mAttachInfo,
                    mAttachInfo.mWindowVisibility);
        }
        if (child.hasFocus()) {
            requestChildFocus(child, child.findFocus());
        }
    }

    public void bringChildToFront(View arg0) {
        // AOSP ViewGroup.bringChildToFront: re-append the child after a
        // remove, refresh parenthood and order, then relayout/redraw.
        final int index = indexOfChild(arg0);
        if (index >= 0) {
            final List<View> children = mChildren;
            children.remove(index);
            children.add(arg0);
            arg0.mParent = this;
            requestLayout();
            invalidate();
        }
    }

    protected boolean canAnimate() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->canAnimate()Z");
    }

    protected boolean checkLayoutParams(ViewGroup.LayoutParams arg0) {
        // Base ViewGroup validation: params exist and belong to this family
        // (each container refines shape checks; bare containers accept any).
        return arg0 != null;
    }

    public void childDrawableStateChanged(View arg0) {
        refreshDrawableState();
    }

    /**
     * AOSP ViewGroup.childHasTransientStateChanged: track the transient child
     * count and propagate only the aggregate transitions upwards.
     */
    @Override
    public void childHasTransientStateChanged(View child,
            boolean childHasTransientState) {
        boolean oldHasTransientState = hasTransientState();
        if (childHasTransientState) {
            mChildTransientStateCount++;
        } else {
            mChildTransientStateCount--;
        }
        boolean newHasTransientState = hasTransientState();
        if (newHasTransientState != oldHasTransientState && mParent != null) {
            try {
                mParent.childHasTransientStateChanged(this, newHasTransientState);
            } catch (AbstractMethodError e) {
                android.util.Log.e("ViewGroup", mParent.getClass().getSimpleName()
                        + " does not fully implement ViewParent", e);
            }
        }
    }

    protected void cleanupLayoutState(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->cleanupLayoutState(Landroid/view/View;)V");
    }

    public void clearChildFocus(View arg0) {
        mFocused = null;
        if (mParent != null) {
            mParent.clearChildFocus(this);
        }
    }

    public void clearDisappearingChildren() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->clearDisappearingChildren()V");
    }

    public void clearFocus() {
        if (mFocused == null) {
            super.clearFocus();
        } else {
            View focused = mFocused;
            mFocused = null;
            focused.clearFocus();
        }
    }

    @Override
    void unFocus(View focused) {
        if (mFocused == null) {
            super.unFocus(focused);
        } else {
            mFocused.unFocus(focused);
            mFocused = null;
        }
    }

    /** AOSP final-removal focus cleanup; temporary detach keeps this branch. */
    private void clearFocusOnRemoval(View child) {
        if (mFocused == child) {
            child.unFocus(null);
            clearChildFocus(child);
        }
    }

    protected void debug(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->debug(I)V");
    }

    /** AOSP ViewGroup.detachAllViewsFromParent. */
    protected void detachAllViewsFromParent() {
        List<View> children = mChildren;
        for (int i = children.size() - 1; i >= 0; i--) {
            View child = children.remove(i);
            child.mParent = null;
        }
    }

    /** AOSP ViewGroup.detachViewFromParent(View). */
    protected void detachViewFromParent(View child) {
        removeFromArray(indexOfChild(child));
    }

    /** AOSP ViewGroup.detachViewFromParent(int). */
    protected void detachViewFromParent(int index) {
        removeFromArray(index);
    }

    /** AOSP ViewGroup.detachViewsFromParent(int, int). */
    protected void detachViewsFromParent(int start, int count) {
        removeFromArray(start, count);
    }

    /**
     * AOSP ViewGroup.removeFromArray(int): drop one child slot and clear its
     * parent. Detaching is not removal — AOSP deliberately does not dispatch
     * detached-from-window here, because a detached child (RecyclerView's
     * scrap) stays attached to the window and may be re-attached through
     * {@link #attachViewToParent}.
     */
    private void removeFromArray(int index) {
        List<View> children = mChildren;
        if (index < 0 || index >= children.size()) {
            throw new IndexOutOfBoundsException();
        }
        View child = children.remove(index);
        child.mParent = null;
    }

    /** AOSP ViewGroup.removeFromArray(int, int): clamped range removal. */
    private void removeFromArray(int start, int count) {
        List<View> children = mChildren;
        int from = Math.max(0, start);
        int end = Math.min(children.size(), from + count);
        for (int i = end - 1; i >= from; i--) {
            View child = children.remove(i);
            child.mParent = null;
        }
    }

    public WindowInsets dispatchApplyWindowInsets(WindowInsets arg0) {
        WindowInsets insets = super.dispatchApplyWindowInsets(arg0);
        if (!insets.isConsumed()) {
            for (int i = 0; i < getChildCount(); i++) {
                insets = getChildAt(i).dispatchApplyWindowInsets(insets);
                if (insets.isConsumed()) {
                    break;
                }
            }
        }
        return insets;
    }

    public boolean dispatchCapturedPointerEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchCapturedPointerEvent(Landroid/view/MotionEvent;)Z");
    }

    @Override
    public void dispatchConfigurationChanged(Configuration arg0) {
        super.dispatchConfigurationChanged(arg0);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).dispatchConfigurationChanged(arg0);
        }
    }

    public void dispatchCreateViewTranslationRequest(Map<AutofillId, long[]> arg0, int[] arg1, TranslationCapability arg2, List<ViewTranslationRequest> arg3) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchCreateViewTranslationRequest(Ljava/util/Map;[ILandroid/view/translation/TranslationCapability;Ljava/util/List;)V");
    }

    public void dispatchDisplayHint(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchDisplayHint(I)V");
    }

    public boolean dispatchDragEvent(DragEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchDragEvent(Landroid/view/DragEvent;)Z");
    }

    /**
     * AOSP ViewGroup.java:282/286/302 draw-related group flags. Staging
     * carries only the two the draw chain reads; padding model is absent so
     * CLIP_TO_PADDING_MASK semantics reduce to explicit CLIP_TO_PADDING for
     * now (mGroupFlags defaults are set at first dispatch).
     */
    protected int mGroupFlags;

    // AOSP ViewGroup.java:282: FLAG_CLIP_CHILDREN = 0x1.
    static final int FLAG_CLIP_CHILDREN = 0x1;

    // AOSP ViewGroup.java:298: FLAG_DISALLOW_INTERCEPT = 0x80000.
    private static final int FLAG_DISALLOW_INTERCEPT = 0x80000;
    // AOSP ViewGroup.java:286: FLAG_CLIP_TO_PADDING = 0x2.
    static final int FLAG_CLIP_TO_PADDING = 0x2;
    // AOSP ViewGroup.java:426: FLAG_TOUCHSCREEN_BLOCKS_FOCUS = 0x4000000.
    static final int FLAG_TOUCHSCREEN_BLOCKS_FOCUS = 0x4000000;

    /** Lazy initViewGroup() default for the flags the draw chain reads
     *  (AOSP ViewGroup.java:726-727). */
    int stagingGroupFlags() {
        if (mGroupFlags == 0) {
            mGroupFlags = FLAG_CLIP_CHILDREN | FLAG_CLIP_TO_PADDING;
        }
        return mGroupFlags;
    }

    /**
     * AOSP ViewGroup.java:4253-4382 staging reduction: no run-animation leg
     * (FLAG_RUN_ANIMATION unset), no transient/disappearing views (models
     * absent), no Z preordering (plain index order), children counted
     * VISIBLE (no mViewFlags model yet). The clipToPadding save is dropped
     * until the padding model lands (fresh groups have FLAG_PADDING_NOT_NULL
     * unset, AOSP:3999-4005, so on-device the clip does not happen either).
     */
    @Override
    protected void dispatchDraw(Canvas arg0) {
        final List<View> children = mChildren;
        final int childrenCount = children.size();
        int flags = stagingGroupFlags();
        boolean more = false;
        final long drawingTime = getDrawingTime();
        for (int i = 0; i < childrenCount; i++) {
            final View child = children.get(i);
            if (child.getVisibility() != VISIBLE) {
                continue;
            }
            more |= drawChild(arg0, child, drawingTime);
        }
        // AOSP:4371-4376 FLAG_INVALIDATE_REQUIRED/animation-listener legs and
        // canvas.enableZ/disableZ stay inert without their models (base
        // Canvas enableZ/disableZ are no-ops, see those ports).
    }

    @Override
    public void dispatchDrawableHotspotChanged(float arg0, float arg1) {
        final List<View> children = mChildren;
        final int count = children.size();
        for (int i = 0; i < count; i++) {
            children.get(i).dispatchDrawableHotspotChanged(arg0, arg1);
        }
        super.dispatchDrawableHotspotChanged(arg0, arg1);
    }

    public void dispatchFinishTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchFinishTemporaryDetach()V");
    }

    protected void dispatchFreezeSelfOnly(SparseArray<Parcelable> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchFreezeSelfOnly(Landroid/util/SparseArray;)V");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (dispatchGenericFocusedEvent):
     * route a non-pointer generic-motion event to the focused child, or fall
     * through to this group when the group itself owns focus.
     */
    protected boolean dispatchGenericFocusedEvent(MotionEvent arg0) {
        View focused = getFocusedChild();
        if (focused != null) {
            return focused.dispatchGenericMotionEvent(arg0);
        }
        return super.dispatchGenericFocusedEvent(arg0);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (dispatchGenericPointerEvent):
     * send a non-hover pointer event to the child under the pointer, then to
     * this group. View.dispatchGenericMotionEvent calls this arm for scroll
     * and button actions; hover actions use dispatchHoverEvent instead.
     */
    protected boolean dispatchGenericPointerEvent(MotionEvent arg0) {
        View target = findTouchTarget((int) arg0.getX(), (int) arg0.getY());
        if (target != null) {
            MotionEvent childEvent = MotionEvent.obtain(arg0);
            childEvent.offsetLocation(-(target.getLeft() - getScrollX()),
                    -(target.getTop() - getScrollY()));
            boolean handled = target.dispatchGenericMotionEvent(childEvent);
            childEvent.recycle();
            if (handled) {
                return true;
            }
        }
        return super.dispatchGenericPointerEvent(arg0);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (dispatchHoverEvent), simplified
     * to the shell's single-pointer model: AOSP keeps a list of HoverTargets
     * because one batched event can touch several children, while a mouse
     * produces one position, so one hovered child is enough. Hover focus
     * still transfers with synthesized ENTER/EXIT events, and the group only
     * enters itself when no child handled the event.
     */
    protected boolean dispatchHoverEvent(MotionEvent arg0) {
        final int action = arg0.getAction();
        final boolean intercept = onInterceptHoverEvent(arg0);
        boolean handled = false;
        View target = action == MotionEvent.ACTION_HOVER_EXIT || intercept
                ? null
                : findTouchTarget((int) arg0.getX(), (int) arg0.getY());

        // Hover focus moved (or left): the previous child sees one EXIT.
        if (mHoveredChild != null && mHoveredChild != target) {
            dispatchHoverToChild(mHoveredChild, MotionEvent.ACTION_HOVER_EXIT, arg0);
            mHoveredChild = null;
        }
        if (target != null) {
            if (mHoveredChild != target) {
                // Enter this child first; AOSP synthesizes the ENTER when the
                // pointer arrived with a MOVE instead of a window ENTER.
                handled |= dispatchHoverToChild(target,
                        MotionEvent.ACTION_HOVER_ENTER, arg0);
                mHoveredChild = target;
            }
            if (action == MotionEvent.ACTION_HOVER_MOVE) {
                handled |= dispatchHoverToChild(target, action, arg0);
            }
        }

        // No child handled it: hover this group itself, transferring focus
        // with the same synthesized enter/exit contract.
        final boolean newHoveredSelf = !handled
                && action != MotionEvent.ACTION_HOVER_EXIT;
        if (newHoveredSelf != mHoveredSelf) {
            if (mHoveredSelf) {
                MotionEvent exit = MotionEvent.obtain(arg0);
                exit.setAction(MotionEvent.ACTION_HOVER_EXIT);
                handled |= super.dispatchHoverEvent(exit);
                exit.recycle();
                mHoveredSelf = false;
            }
            if (newHoveredSelf) {
                if (action != MotionEvent.ACTION_HOVER_ENTER) {
                    MotionEvent enter = MotionEvent.obtain(arg0);
                    enter.setAction(MotionEvent.ACTION_HOVER_ENTER);
                    handled |= super.dispatchHoverEvent(enter);
                    enter.recycle();
                }
                handled |= super.dispatchHoverEvent(arg0);
                mHoveredSelf = true;
            }
        } else if (newHoveredSelf) {
            handled |= super.dispatchHoverEvent(arg0);
        }
        return handled;
    }

    /** The child that currently owns hover focus, or null. */
    private View mHoveredChild;
    /** Whether this group itself currently owns hover focus. */
    private boolean mHoveredSelf;

    private boolean dispatchHoverToChild(View child, int action,
            MotionEvent event) {
        MotionEvent childEvent = MotionEvent.obtain(event);
        childEvent.setAction(action);
        childEvent.offsetLocation(-(child.getLeft() - getScrollX()),
                -(child.getTop() - getScrollY()));
        boolean handled = child.dispatchHoverEvent(childEvent);
        childEvent.recycle();
        return handled;
    }

    public boolean dispatchKeyEvent(KeyEvent arg0) {
        // AOSP ViewGroup.dispatchKeyEvent: only a focused (and laid-out)
        // branch receives key events; a group never handles its own keys
        // unless it owns focus.
        if (isFocused() && hasBounds()) {
            if (super.dispatchKeyEvent(arg0)) {
                return true;
            }
        } else if (mFocused != null && mFocused.hasBounds()) {
            if (mFocused.dispatchKeyEvent(arg0)) {
                return true;
            }
        }
        return false;
    }

    public boolean dispatchKeyEventPreIme(KeyEvent arg0) {
        if (isFocused() && hasBounds()) {
            return super.dispatchKeyEventPreIme(arg0);
        } else if (mFocused != null && mFocused.hasBounds()) {
            return mFocused.dispatchKeyEventPreIme(arg0);
        }
        return false;
    }

    public boolean dispatchKeyShortcutEvent(KeyEvent arg0) {
        return super.dispatchKeyEvent(arg0);
    }

    public void dispatchPointerCaptureChanged(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchPointerCaptureChanged(Z)V");
    }

    public void dispatchProvideAutofillStructure(ViewStructure arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchProvideAutofillStructure(Landroid/view/ViewStructure;I)V");
    }

    public void dispatchProvideStructure(ViewStructure arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchProvideStructure(Landroid/view/ViewStructure;)V");
    }

    /** AOSP ViewGroup restores itself, then every child subtree. */
    protected void dispatchRestoreInstanceState(
            SparseArray<Parcelable> container) {
        super.dispatchRestoreInstanceState(container);
        for (View child : new ArrayList<>(mChildren)) {
            child.dispatchRestoreInstanceState(container);
        }
    }

    /** AOSP ViewGroup saves itself, then every child subtree. */
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        super.dispatchSaveInstanceState(container);
        for (View child : new ArrayList<>(mChildren)) {
            child.dispatchSaveInstanceState(container);
        }
    }

    public void dispatchScrollCaptureSearch(Rect arg0, Point arg1, Consumer<ScrollCaptureTarget> arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchScrollCaptureSearch(Landroid/graphics/Rect;Landroid/graphics/Point;Ljava/util/function/Consumer;)V");
    }

    public void dispatchSetActivated(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchSetActivated(Z)V");
    }

    protected void dispatchSetPressed(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchSetPressed(Z)V");
    }

    public void dispatchSetSelected(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchSetSelected(Z)V");
    }

    public void dispatchStartTemporaryDetach() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchStartTemporaryDetach()V");
    }

    public void dispatchSystemUiVisibilityChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchSystemUiVisibilityChanged(I)V");
    }

    protected void dispatchThawSelfOnly(SparseArray<Parcelable> arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchThawSelfOnly(Landroid/util/SparseArray;)V");
    }

    public boolean dispatchTouchEvent(MotionEvent arg0) {
        final int action = arg0.getActionMasked();
        boolean handled = false;
        // AOSP contract: a container may claim the gesture from its child
        // at DOWN or at any later event (ScrollView-style interception).
        // A claimed gesture sends the current target one CANCEL.
        boolean intercepted = false;
        if (action == MotionEvent.ACTION_DOWN) {
            mFirstTouchTarget = null;
            // AOSP resetTouchState on DOWN: a new gesture always starts with
            // interception re-enabled.
            mGroupFlags &= ~FLAG_DISALLOW_INTERCEPT;
        }
        // AOSP: FLAG_DISALLOW_INTERCEPT silences interception for the rest of
        // the gesture once a scrolling child has claimed it.
        final boolean disallowIntercept =
                (mGroupFlags & FLAG_DISALLOW_INTERCEPT) != 0;
        if (action == MotionEvent.ACTION_DOWN) {
            intercepted = onInterceptTouchEvent(arg0);
        } else if (mFirstTouchTarget != null) {
            intercepted = !disallowIntercept && onInterceptTouchEvent(arg0);
        } else {
            // AOSP: no touch target and not an initial down means this group
            // keeps the gesture (it intercepted, or no child handled DOWN).
            // Children are not re-hit-tested in the middle of a gesture.
            intercepted = true;
        }
        if (!intercepted) {
            if (action == MotionEvent.ACTION_DOWN) {
                View target = findTouchTarget((int) arg0.getX(),
                        (int) arg0.getY());
                if (target != null) {
                    handled = dispatchTransformedTouchEvent(arg0, target);
                    if (handled) {
                        mFirstTouchTarget = target;
                    }
                }
            } else if (mFirstTouchTarget != null) {
                handled = dispatchTransformedTouchEvent(arg0, mFirstTouchTarget);
            }
        }
        if (intercepted && mFirstTouchTarget != null) {
            MotionEvent cancel = MotionEvent.obtain(arg0);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            dispatchTransformedTouchEvent(cancel, mFirstTouchTarget);
            cancel.recycle();
            mFirstTouchTarget = null;
        }
        if (action == MotionEvent.ACTION_UP
                || action == MotionEvent.ACTION_CANCEL) {
            mFirstTouchTarget = null;
            // AOSP resetTouchState: the gesture is over, so a child's
            // disallow-intercept request expires with it.
            mGroupFlags &= ~FLAG_DISALLOW_INTERCEPT;
        }
        if (!handled) {
            handled = super.dispatchTouchEvent(arg0);
        }
        return handled;
    }

    /** The child currently receiving the gesture, or null. */
    private View mFirstTouchTarget;

    private boolean dispatchTransformedTouchEvent(MotionEvent event, View target) {
        MotionEvent childEvent = MotionEvent.obtain(event);
        childEvent.offsetLocation(-(target.getLeft() - getScrollX()),
                -(target.getTop() - getScrollY()));
        boolean handled = target.dispatchTouchEvent(childEvent);
        childEvent.recycle();
        return handled;
    }

    /** Reverse-order hit test over visible children. */
    private View findTouchTarget(float x, float y) {
        for (int i = mChildren.size() - 1; i >= 0; i--) {
            View child = mChildren.get(i);
            if (child.getVisibility() != VISIBLE) {
                continue;
            }
            if (x >= child.getLeft() && x < child.getRight()
                    && y >= child.getTop() && y < child.getBottom()) {
                return child;
            }
        }
        return null;
    }

    public boolean dispatchTrackballEvent(MotionEvent arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchTrackballEvent(Landroid/view/MotionEvent;)Z");
    }

    public boolean dispatchUnhandledMove(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchUnhandledMove(Landroid/view/View;I)Z");
    }

    protected void dispatchVisibilityChanged(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchVisibilityChanged(Landroid/view/View;I)V");
    }

    public void dispatchWindowFocusChanged(boolean arg0) {
        super.dispatchWindowFocusChanged(arg0);
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            children.get(i).dispatchWindowFocusChanged(arg0);
        }
    }

    public void dispatchWindowInsetsAnimationEnd(WindowInsetsAnimation arg0) {
        super.dispatchWindowInsetsAnimationEnd(arg0);
        if (mInsetsAnimationDispatchMode == WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP) {
            return;
        }
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            getChildAt(i).dispatchWindowInsetsAnimationEnd(arg0);
        }
    }

    public void dispatchWindowInsetsAnimationPrepare(WindowInsetsAnimation arg0) {
        super.dispatchWindowInsetsAnimationPrepare(arg0);
        if (mInsetsAnimationDispatchMode == WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP) {
            return;
        }
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            getChildAt(i).dispatchWindowInsetsAnimationPrepare(arg0);
        }
    }

    public WindowInsets dispatchWindowInsetsAnimationProgress(WindowInsets arg0,
            List<WindowInsetsAnimation> arg1) {
        WindowInsets insets = super.dispatchWindowInsetsAnimationProgress(arg0,
                arg1);
        if (mInsetsAnimationDispatchMode == WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP) {
            return insets;
        }
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            getChildAt(i).dispatchWindowInsetsAnimationProgress(insets, arg1);
        }
        return insets;
    }

    public WindowInsetsAnimation.Bounds dispatchWindowInsetsAnimationStart(
            WindowInsetsAnimation arg0, WindowInsetsAnimation.Bounds arg1) {
        WindowInsetsAnimation.Bounds bounds =
                super.dispatchWindowInsetsAnimationStart(arg0, arg1);
        if (mInsetsAnimationDispatchMode == WindowInsetsAnimation.Callback.DISPATCH_MODE_STOP) {
            return bounds;
        }
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            getChildAt(i).dispatchWindowInsetsAnimationStart(arg0, bounds);
        }
        return bounds;
    }

    public void dispatchWindowSystemUiVisiblityChanged(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->dispatchWindowSystemUiVisiblityChanged(I)V");
    }

    public void dispatchWindowVisibilityChanged(int arg0) {
        super.dispatchWindowVisibilityChanged(arg0);
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            children.get(i).dispatchWindowVisibilityChanged(arg0);
        }
    }

    /**
     * AOSP ViewGroup.java:4567: drawChild forwards to the child's
     * draw(canvas, parent, drawingTime). The 3-arg draw is an ordinary JVM
     * virtual call, so a translated subclass overriding it runs its own
     * bytecode; otherwise the framework software leg (View.draw(C,V,J))
     * runs.
     */
    protected boolean drawChild(Canvas arg0, View arg1, long arg2) {
        return arg1.draw(arg0, this, arg2);
    }

    /**
     * AOSP ViewGroup.java:7750-7770 drawableStateChanged: forward a state
     * change to every child that duplicates its parent's state (the
     * notify-children bit is recorded when such a child is added).
     */
    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();

        if (mNotifyChildrenOnDrawableStateChange) {
            if (mAddStatesFromChildren) {
                throw new IllegalStateException("addStateFromChildren cannot be enabled if a"
                        + " child has duplicateParentState set to true");
            }

            final List<View> children = mChildren;
            final int count = children.size();
            for (int i = 0; i < count; i++) {
                final View child = children.get(i);
                if (child.isDuplicateParentStateEnabled()) {
                    child.refreshDrawableState();
                }
            }
        }
    }

    public void endViewTransition(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->endViewTransition(Landroid/view/View;)V");
    }

    public View findFocus() {
        if (isFocused()) {
            return this;
        }
        return mFocused == null ? null : mFocused.findFocus();
    }

    public OnBackInvokedDispatcher findOnBackInvokedDispatcherForChild(
            View arg0, View arg1) {
        // AOSP ViewGroup.java:findOnBackInvokedDispatcherForChild continues
        // the walk up the parent chain.
        ViewParent parent = getParent();
        if (parent != null) {
            return parent.findOnBackInvokedDispatcherForChild(this, arg1);
        }
        return null;
    }

    public void findViewsWithText(ArrayList<View> arg0, CharSequence arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->findViewsWithText(Ljava/util/ArrayList;Ljava/lang/CharSequence;I)V");
    }

    public View focusSearch(View arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->focusSearch(Landroid/view/View;I)Landroid/view/View;");
    }

    public void focusableViewAvailable(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->focusableViewAvailable(Landroid/view/View;)V");
    }

    public boolean gatherTransparentRegion(Region arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->gatherTransparentRegion(Landroid/graphics/Region;)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java ({@code
     * generateDefaultLayoutParams}): the base returns a WRAP_CONTENT pair,
     * not null. Containers override; their overrides port per wall.
     */
    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /**
     * AOSP ViewGroup.generateLayoutParams(AttributeSet) is abstract; the
     * shell falls back to the container's default params so inflation of a
     * plain container whose override has not ported still builds a tree.
     * Containers that override it (guest widgets like ConstraintLayout, or
     * ported platform containers) win.
     */
    public ViewGroup.LayoutParams generateLayoutParams(AttributeSet arg0) {
        return generateDefaultLayoutParams();
    }

    /** AOSP ViewGroup.generateLayoutParams(LayoutParams): copies by default. */
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams arg0) {
        return new ViewGroup.LayoutParams(arg0);
    }

    public CharSequence getAccessibilityClassName() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getAccessibilityClassName()Ljava/lang/CharSequence;");
    }

    /**
     * Ported verbatim from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java ({@code getChildAt}): out of
     * range indexes return {@code null}, matching the Javadoc; only the
     * ArrayList-backed inner helpers throw. androidx.activity's setContent
     * probes {@code content.getChildAt(0)} unguarded on a fresh window and
     * relies on the null return to take its create-new-ComposeView branch.
     */
    public View getChildAt(int arg0) {
        if (arg0 < 0 || arg0 >= mChildren.size()) {
            return null;
        }
        return mChildren.get(arg0);
    }

    public int getChildCount() {
        return mChildren.size();
    }

    /** AOSP ViewGroup.getChildDrawingOrder(int): index for one draw pass. */
    public final int getChildDrawingOrder(int arg0) {
        return getChildDrawingOrder(mChildren.size(), arg0);
    }

    /**
     * AOSP ViewGroup.getChildDrawingOrder(int, int): identity by default;
     * subclasses such as CoordinatorLayout override it when they enable
     * custom ordering.
     */
    protected int getChildDrawingOrder(int arg0, int arg1) {
        return arg1;
    }

    /**
     * AOSP ViewGroup.getChildMeasureSpec: the parent's spec and the child's
     * layout dimension combine into the child spec. An exact dimension is
     * always EXACTLY; MATCH_PARENT is as large as the parent allows (EXACTLY
     * only under an EXACTLY parent), WRAP_CONTENT is at most that space.
     */
    public static int getChildMeasureSpec(int arg0, int arg1, int arg2) {
        int specMode = MeasureSpec.getMode(arg0);
        int specSize = MeasureSpec.getSize(arg0);
        int size = Math.max(0, specSize - arg1);
        int resultSize = 0;
        int resultMode = 0;
        if (arg2 >= 0) {
            resultSize = arg2;
            resultMode = MeasureSpec.MODE_EXACTLY;
        } else if (specMode == MeasureSpec.MODE_EXACTLY) {
            resultSize = size;
            resultMode = arg2 == LayoutParams.MATCH_PARENT
                    ? MeasureSpec.MODE_EXACTLY : MeasureSpec.MODE_AT_MOST;
        } else if (specMode == MeasureSpec.MODE_AT_MOST) {
            resultSize = size;
            resultMode = MeasureSpec.MODE_AT_MOST;
        } else {
            resultSize = View.sUseZeroUnspecifiedMeasureSpec ? 0 : size;
            resultMode = MeasureSpec.MODE_UNSPECIFIED;
        }
        return MeasureSpec.makeMeasureSpec(resultSize, resultMode);
    }

    protected boolean getChildStaticTransformation(View arg0, Transformation arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getChildStaticTransformation(Landroid/view/View;Landroid/view/animation/Transformation;)Z");
    }

    public boolean getChildVisibleRect(View arg0, Rect arg1, Point arg2) {
        if (arg0 == null) {
            return false;
        }
        int dx = arg0.getLeft() - getScrollX();
        int dy = arg0.getTop() - getScrollY();
        arg1.offset(dx, dy);
        if (arg2 != null) {
            arg2.x += dx;
            arg2.y += dy;
        }
        return true;
    }

    /** AOSP ViewGroup.getClipChildren (lines 4596-4598): reads the
     * staged mGroupFlags bit. */
    public boolean getClipChildren() {
        return (mGroupFlags & FLAG_CLIP_CHILDREN) != 0;
    }

    /** AOSP ViewGroup.getClipToPadding (lines 4654-4656): reads the
     * staged mGroupFlags bit. */
    public boolean getClipToPadding() {
        return (mGroupFlags & FLAG_CLIP_TO_PADDING) != 0;
    }

    public int getDescendantFocusability() {
        // AOSP ViewGroup.java:getDescendantFocusability reads the
        // FOCUS_*_DESCENDANTS bits; staged as a plain field.
        return mDescendantFocusability;
    }

    public View getFocusedChild() {
        return mFocused;
    }

    public LayoutAnimationController getLayoutAnimation() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getLayoutAnimation()Landroid/view/animation/LayoutAnimationController;");
    }

    public Animation.AnimationListener getLayoutAnimationListener() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getLayoutAnimationListener()Landroid/view/animation/Animation$AnimationListener;");
    }

    public int getLayoutMode() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getLayoutMode()I");
    }

    public LayoutTransition getLayoutTransition() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getLayoutTransition()Landroid/animation/LayoutTransition;");
    }

    public int getNestedScrollAxes() {
        return mNestedScrollAxes;
    }

    public ViewGroupOverlay getOverlay() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getOverlay()Landroid/view/ViewGroupOverlay;");
    }

    public int getPersistentDrawingCache() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->getPersistentDrawingCache()I");
    }

    public boolean getTouchscreenBlocksFocus() {
        return (mGroupFlags & FLAG_TOUCHSCREEN_BLOCKS_FOCUS) != 0;
    }

    /**
     * AOSP {@code ViewGroup#setTouchscreenBlocksFocus} staging reduction: the
     * flag is stored, but the refocus leg that runs when the group already has
     * focus (deepest focused child / focusSearch / keyboard-navigation cluster)
     * awaits the focus-search model.
     */
    public void setTouchscreenBlocksFocus(boolean touchscreenBlocksFocus) {
        if (touchscreenBlocksFocus) {
            mGroupFlags |= FLAG_TOUCHSCREEN_BLOCKS_FOCUS;
        } else {
            mGroupFlags &= ~FLAG_TOUCHSCREEN_BLOCKS_FOCUS;
        }
    }

    /**
     * AOSP {@code ViewGroup#shouldBlockFocusForTouchscreen} staging reduction:
     * returns the group flag. AOSP further requires a touchscreen feature and
     * exempts keyboard-navigation clusters; the host has no PackageManager and
     * the shell models no navigation clusters, so those legs are omitted (the
     * default flag is false, so nothing blocks).
     */
    boolean shouldBlockFocusForTouchscreen() {
        return getTouchscreenBlocksFocus();
    }

    public boolean hasFocus() {
        // AOSP ViewGroup.hasFocus: this group counts as focused while its
        // own focus bit is set or its cached focused-child branch is present.
        return super.hasFocus() || mFocused != null;
    }

    @Override
    boolean hasFocusable(boolean allowAutoFocus, boolean dispatchExplicit) {
        // AOSP ViewGroup.java:1274-1296: unlike View, this leg does not check
        // enabled or ancestor touchscreen focus blocking, but it also counts a
        // focusable descendant when descendant focusability allows.
        if (getVisibility() != VISIBLE) {
            return false;
        }

        // Only use the effective focusable value when allowed.
        if ((allowAutoFocus || getFocusable() != FOCUSABLE_AUTO)
                && isFocusable()) {
            return true;
        }

        final int descendantFocusability = getDescendantFocusability();
        if (descendantFocusability != FOCUS_BLOCK_DESCENDANTS) {
            return hasFocusableChild(dispatchExplicit);
        }

        return false;
    }

    /**
     * AOSP {@code ViewGroup#hasFocusableChild}: true when any child is
     * focusable (dispatching to {@code hasExplicitFocusable} when the caller
     * asked for the explicit flavor).
     */
    boolean hasFocusableChild(boolean dispatchExplicit) {
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            final View child = children.get(i);
            if ((dispatchExplicit && child.hasExplicitFocusable())
                    || (!dispatchExplicit && child.hasFocusable())) {
                return true;
            }
        }
        return false;
    }

    /** AOSP ViewGroup.mChildTransientStateCount. */
    private int mChildTransientStateCount;

    /** AOSP ViewGroup.hasTransientState: own state or any transient child. */
    @Override
    public boolean hasTransientState() {
        return mChildTransientStateCount > 0 || super.hasTransientState();
    }

    public int indexOfChild(View arg0) {
        return mChildren.indexOf(arg0);
    }

    public final void invalidateChild(View arg0, Rect arg1) {
        mDirty = true;
        if (mParent != null) {
            mParent.onDescendantInvalidated(this, this);
        }
    }

    public ViewParent invalidateChildInParent(int[] arg0, Rect arg1) {
        mDirty = true;
        return mParent;
    }

    public boolean isAlwaysDrawnWithCacheEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isAlwaysDrawnWithCacheEnabled()Z");
    }

    public boolean isAnimationCacheEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isAnimationCacheEnabled()Z");
    }

    /** AOSP ViewGroup.isChildrenDrawingOrderEnabled: reads the group flag. */
    protected boolean isChildrenDrawingOrderEnabled() {
        return mChildrenDrawingOrderEnabled;
    }

    protected boolean isChildrenDrawnWithCacheEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isChildrenDrawnWithCacheEnabled()Z");
    }

    public boolean isLayoutSuppressed() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isLayoutSuppressed()Z");
    }

    public boolean isMotionEventSplittingEnabled() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isMotionEventSplittingEnabled()Z");
    }

    public boolean isTransitionGroup() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->isTransitionGroup()Z");
    }

    public void jumpDrawablesToCurrentState() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->jumpDrawablesToCurrentState()V");
    }

    public final void layout(int arg0, int arg1, int arg2, int arg3) {
        super.layout(arg0, arg1, arg2, arg3);
    }

    protected void measureChild(View arg0, int arg1, int arg2) {
        ViewGroup.LayoutParams lp = arg0.getLayoutParams();
        int childWidthMeasureSpec = getChildMeasureSpec(arg1,
                mPaddingLeft + mPaddingRight, lp.width);
        int childHeightMeasureSpec = getChildMeasureSpec(arg2,
                mPaddingTop + mPaddingBottom, lp.height);
        arg0.measure(childWidthMeasureSpec, childHeightMeasureSpec);
    }

    protected void measureChildWithMargins(View arg0, int arg1, int arg2, int arg3, int arg4) {
        final ViewGroup.LayoutParams params = arg0.getLayoutParams();
        final MarginLayoutParams lp = params instanceof MarginLayoutParams
                ? (MarginLayoutParams) params : null;
        final int leftMargin = lp == null ? 0 : lp.leftMargin;
        final int rightMargin = lp == null ? 0 : lp.rightMargin;
        final int topMargin = lp == null ? 0 : lp.topMargin;
        final int bottomMargin = lp == null ? 0 : lp.bottomMargin;
        int childWidthMeasureSpec = getChildMeasureSpec(arg1,
                mPaddingLeft + mPaddingRight + leftMargin + rightMargin
                        + arg2, params.width);
        int childHeightMeasureSpec = getChildMeasureSpec(arg3,
                mPaddingTop + mPaddingBottom + topMargin + bottomMargin
                        + arg4, params.height);
        arg0.measure(childWidthMeasureSpec, childHeightMeasureSpec);
    }

    protected void measureChildren(int arg0, int arg1) {
        final int count = mChildren.size();
        for (int i = 0; i < count; i++) {
            final View child = mChildren.get(i);
            if (child.getVisibility() != GONE) {
                measureChild(child, arg0, arg1);
            }
        }
    }

    public void notifySubtreeAccessibilityStateChanged(View arg0, View arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->notifySubtreeAccessibilityStateChanged(Landroid/view/View;Landroid/view/View;I)V");
    }

    public final void offsetDescendantRectToMyCoords(View arg0, Rect arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->offsetDescendantRectToMyCoords(Landroid/view/View;Landroid/graphics/Rect;)V");
    }

    public final void offsetRectIntoDescendantCoords(View arg0, Rect arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->offsetRectIntoDescendantCoords(Landroid/view/View;Landroid/graphics/Rect;)V");
    }

    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
    }

    /**
     * AOSP ViewGroup.onCreateDrawableState: with
     * {@code addStatesFromChildren} the container merges every child's
     * drawable state into its own, which is how a whole form enables its
     * submit button.
     */
    @Override
    protected int[] onCreateDrawableState(int arg0) {
        if (!mAddStatesFromChildren) {
            return super.onCreateDrawableState(arg0);
        }
        int need = 0;
        final int count = getChildCount();
        for (int i = 0; i < count; i++) {
            int[] childState = getChildAt(i).getDrawableState();
            if (childState != null) {
                need += childState.length;
            }
        }
        int[] state = super.onCreateDrawableState(arg0 + need);
        for (int i = 0; i < count; i++) {
            int[] childState = getChildAt(i).getDrawableState();
            if (childState != null) {
                state = mergeDrawableStates(state, childState);
            }
        }
        return state;
    }

    public void onDescendantInvalidated(View arg0, View arg1) {
        mDirty = true;
        if (mParent != null) {
            mParent.onDescendantInvalidated(this, arg1);
        }
    }

    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
    }

    public boolean onInterceptHoverEvent(MotionEvent arg0) {
        return false;
    }

    public boolean onInterceptTouchEvent(MotionEvent arg0) {
        return false;
    }

    protected void onLayout(boolean arg0, int arg1, int arg2, int arg3, int arg4) {
        // AOSP ViewGroup does not override View.onLayout; base containers
        // that do not lay out children are legal no-ops.
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onNestedFling): re-dispatch the
     * fling up the tree by default.
     */
    public boolean onNestedFling(View arg0, float arg1, float arg2, boolean arg3) {
        return dispatchNestedFling(arg1, arg2, arg3);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onNestedPreFling): re-dispatch the
     * pre-fling up the tree by default.
     */
    public boolean onNestedPreFling(View arg0, float arg1, float arg2) {
        return dispatchNestedPreFling(arg1, arg2);
    }

    public boolean onNestedPrePerformAccessibilityAction(View arg0, int arg1, Bundle arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->onNestedPrePerformAccessibilityAction(Landroid/view/View;ILandroid/os/Bundle;)Z");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onNestedPreScroll): re-dispatch the
     * pre-scroll up the tree by default.
     */
    public void onNestedPreScroll(View arg0, int arg1, int arg2, int[] arg3) {
        dispatchNestedPreScroll(arg1, arg2, arg3, null);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onNestedScroll): re-dispatch the
     * scroll up the tree by default.
     */
    public void onNestedScroll(View arg0, int arg1, int arg2, int arg3, int arg4) {
        dispatchNestedScroll(arg1, arg2, arg3, arg4, null);
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onNestedScrollAccepted): record
     * the accepted axes.
     */
    public void onNestedScrollAccepted(View arg0, View arg1, int arg2) {
        mNestedScrollAxes = arg2;
    }

    protected boolean onRequestFocusInDescendants(int arg0, Rect arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->onRequestFocusInDescendants(ILandroid/graphics/Rect;)Z");
    }

    public boolean onRequestSendAccessibilityEvent(View arg0, AccessibilityEvent arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->onRequestSendAccessibilityEvent(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)Z");
    }

    public PointerIcon onResolvePointerIcon(MotionEvent arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->onResolvePointerIcon(Landroid/view/MotionEvent;I)Landroid/view/PointerIcon;");
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onStartNestedScroll): a plain
     * ViewGroup does not cooperate with nested scrolling by default.
     */
    public boolean onStartNestedScroll(View arg0, View arg1, int arg2) {
        return false;
    }

    /**
     * Ported from aosp-mirror/platform_frameworks_base
     * core/java/android/view/ViewGroup.java (onStopNestedScroll): halt any
     * recursive nested scrolling in progress and clear the axes.
     */
    public void onStopNestedScroll(View arg0) {
        // Stop any recursive nested scrolling.
        stopNestedScroll();
        mNestedScrollAxes = 0;
    }

    /** AOSP ViewGroup.onViewAdded: an empty hook for subclasses. */
    public void onViewAdded(View child) {
    }

    /** AOSP ViewGroup.onViewRemoved: an empty hook for subclasses. */
    public void onViewRemoved(View child) {
    }

    public void propagateRequestedFrameRate(float arg0, boolean arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->propagateRequestedFrameRate(FZ)V");
    }

    public void recomputeViewAttributes(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->recomputeViewAttributes(Landroid/view/View;)V");
    }

    public void removeAllViews() {
        removeAllViewsInLayout();
    }

    public void removeAllViewsInLayout() {
        for (Object child : new ArrayList<>(mChildren)) {
            if (child instanceof View view) {
                clearFocusOnRemoval(view);
                if (view.mAttachInfo != null) {
                    view.dispatchDetachedFromWindow();
                }
                view.mParent = null;
                view.mAttached = 0;
                notifyViewRemoved(view);
            }
        }
        mChildren.clear();
    }

    /**
     * AOSP ViewGroup.removeDetachedView: finally remove a detached child.
     * Unlike detachViewFromParent this takes the child off the window, so the
     * attach info and frame go away and the removal hook fires. The LayoutTransition
     * and PFLAG_DRAWN legs are unmodelled machinery here.
     */
    protected void removeDetachedView(View child, boolean animate) {
        clearFocusOnRemoval(child);
        child.mParent = null;
        child.mAttachInfo = null;
        child.mLeft = 0;
        child.mTop = 0;
        child.mRight = 0;
        child.mBottom = 0;
        child.mRenderNode.setLeftTopRightBottom(0, 0, 0, 0);
        child.mAttached = 0;
        child.dispatchDetachedFromWindow();
        notifyViewRemoved(child);
    }

    public void removeView(View arg0) {
        removeViewInLayout(arg0);
    }

    public void removeViewAt(int arg0) {
        if (arg0 >= 0 && arg0 < mChildren.size()) {
            removeViewInLayout(mChildren.get(arg0));
        }
    }

    public void removeViewInLayout(View arg0) {
        if (arg0 == null) {
            return;
        }
        if (mChildren.remove(arg0)) {
            clearFocusOnRemoval(arg0);
            if (arg0.mAttachInfo != null) {
                arg0.dispatchDetachedFromWindow();
            }
            arg0.mParent = null;
            arg0.mAttached = 0;
            notifyViewRemoved(arg0);
            requestLayout();
        }
    }

    public void removeViews(int arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->removeViews(II)V");
    }

    public void removeViewsInLayout(int arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->removeViewsInLayout(II)V");
    }

    public void requestChildFocus(View arg0, View arg1) {
        if (getDescendantFocusability() == FOCUS_BLOCK_DESCENDANTS) {
            return;
        }
        // AOSP requestChildFocus: a child claim replaces both this group's
        // own focus and the previously focused child branch, then propagates.
        super.unFocus(arg1);
        if (mFocused != arg0) {
            if (mFocused != null) {
                mFocused.unFocus(arg1);
            }
            mFocused = arg0;
        }
        if (mParent != null) {
            mParent.requestChildFocus(this, arg1);
        }
    }

    /**
     * AOSP ViewGroup.requestChildRectangleOnScreen: a plain container does
     * not scroll; scrolling containers override this request.
     */
    public boolean requestChildRectangleOnScreen(View child, Rect rectangle,
            boolean immediate) {
        return false;
    }

    /**
     * AOSP ViewGroup.requestDisallowInterceptTouchEvent: remember the child's
     * request in the group flags, then pass it up to our own parent. The flag
     * suppresses onInterceptTouchEvent for the rest of the gesture and is
     * cleared with the touch state on UP/CANCEL.
     */
    @Override
    public void requestDisallowInterceptTouchEvent(boolean disallowIntercept) {
        if (disallowIntercept
                == ((mGroupFlags & FLAG_DISALLOW_INTERCEPT) != 0)) {
            return;
        }
        if (disallowIntercept) {
            mGroupFlags |= FLAG_DISALLOW_INTERCEPT;
        } else {
            mGroupFlags &= ~FLAG_DISALLOW_INTERCEPT;
        }
        if (mParent != null) {
            mParent.requestDisallowInterceptTouchEvent(disallowIntercept);
        }
    }

    public boolean requestFocus(int arg0, Rect arg1) {
        // AOSP ViewGroup.requestFocus(direction, rect): descendants first
        // (unless descendant focusability blocks), then this group itself.
        final List<View> children = mChildren;
        for (int i = 0; i < children.size(); i++) {
            View child = children.get(i);
            if (child.getVisibility() == View.VISIBLE && child.isFocusable()
                    && child.requestFocus(arg0, arg1)) {
                return true;
            }
        }
        return super.requestFocus(arg0, arg1);
    }

    public boolean requestSendAccessibilityEvent(View arg0, AccessibilityEvent arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->requestSendAccessibilityEvent(Landroid/view/View;Landroid/view/accessibility/AccessibilityEvent;)Z");
    }

    public void requestTransparentRegion(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->requestTransparentRegion(Landroid/view/View;)V");
    }

    public boolean restoreDefaultFocus() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->restoreDefaultFocus()Z");
    }

    public void scheduleLayoutAnimation() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->scheduleLayoutAnimation()V");
    }

    /** AOSP setAddStatesFromChildren: records the flag and republishes. */
    public void setAddStatesFromChildren(boolean arg0) {
        if (mAddStatesFromChildren != arg0) {
            mAddStatesFromChildren = arg0;
            refreshDrawableState();
        }
    }

    public void setAlwaysDrawnWithCacheEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setAlwaysDrawnWithCacheEnabled(Z)V");
    }

    public void setAnimationCacheEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setAnimationCacheEnabled(Z)V");
    }

    protected void setChildrenDrawingCacheEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setChildrenDrawingCacheEnabled(Z)V");
    }

    /** AOSP ViewGroup.setChildrenDrawingOrderEnabled: sets the group flag. */
    protected void setChildrenDrawingOrderEnabled(boolean arg0) {
        mChildrenDrawingOrderEnabled = arg0;
    }

    protected void setChildrenDrawnWithCacheEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setChildrenDrawnWithCacheEnabled(Z)V");
    }

    /**
     * AOSP ViewGroup.setClipChildren (lines 4608-4620): the device compares
     * against the flag, updates via setBooleanFlag, syncs every child's
     * RenderNode clip bounds and invalidates; the shell keeps the flag
     * update (children render-node plumbing and invalidate land with the
     * draw chain).
     */
    public void setClipChildren(boolean arg0) {
        boolean previousValue = (mGroupFlags & FLAG_CLIP_CHILDREN) == FLAG_CLIP_CHILDREN;
        if (arg0 != previousValue) {
            if (arg0) {
                mGroupFlags |= FLAG_CLIP_CHILDREN;
            } else {
                mGroupFlags &= ~FLAG_CLIP_CHILDREN;
            }
        }
    }

    /**
     * AOSP ViewGroup.setClipToPadding (lines 4633-4638): flag compare + bit
     * update + invalidate(true); the shell keeps the flag update
     * (invalidate rides the draw chain).
     */
    public void setClipToPadding(boolean arg0) {
        boolean previousValue = (mGroupFlags & FLAG_CLIP_TO_PADDING) == FLAG_CLIP_TO_PADDING;
        if (arg0 != previousValue) {
            if (arg0) {
                mGroupFlags |= FLAG_CLIP_TO_PADDING;
            } else {
                mGroupFlags &= ~FLAG_CLIP_TO_PADDING;
            }
        }
    }

    public void setDescendantFocusability(int arg0) {
        // AOSP ViewGroup.java:setDescendantFocusability validates the mode
        // and writes the FOCUS_*_DESCENDANTS bits.
        if (arg0 != FOCUS_AFTER_DESCENDANTS
                && arg0 != FOCUS_BEFORE_DESCENDANTS
                && arg0 != FOCUS_BLOCK_DESCENDANTS) {
            throw new IllegalArgumentException(
                    "must be one of FOCUS_BEFORE_DESCENDANTS, "
                    + "FOCUS_AFTER_DESCENDANTS, FOCUS_BLOCK_DESCENDANTS");
        }
        mDescendantFocusability = arg0;
    }

    public void setLayoutAnimation(LayoutAnimationController arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setLayoutAnimation(Landroid/view/animation/LayoutAnimationController;)V");
    }

    public void setLayoutAnimationListener(Animation.AnimationListener arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setLayoutAnimationListener(Landroid/view/animation/Animation$AnimationListener;)V");
    }

    public void setLayoutMode(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setLayoutMode(I)V");
    }

    public void setLayoutTransition(LayoutTransition arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setLayoutTransition(Landroid/animation/LayoutTransition;)V");
    }

    public void setMotionEventSplittingEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setMotionEventSplittingEnabled(Z)V");
    }

    /** AOSP ViewGroup.setOnHierarchyChangeListener. */
    public void setOnHierarchyChangeListener(
            OnHierarchyChangeListener listener) {
        mOnHierarchyChangeListener = listener;
    }

    public void setPersistentDrawingCache(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setPersistentDrawingCache(I)V");
    }

    public void setRequestedFrameRate(float arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setRequestedFrameRate(F)V");
    }

    protected void setStaticTransformationsEnabled(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setStaticTransformationsEnabled(Z)V");
    }

    public void setTransitionGroup(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->setTransitionGroup(Z)V");
    }

    public void setWindowInsetsAnimationCallback(WindowInsetsAnimation.Callback arg0) {
        super.setWindowInsetsAnimationCallback(arg0);
        mInsetsAnimationDispatchMode = arg0 != null
                ? arg0.getDispatchMode()
                : WindowInsetsAnimation.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE;
    }

    /**
     * AOSP ViewGroup.shouldDelayChildPressedState: containers delay their
     * children's pressed state so a scroll can cancel it (Compose's clickable
     * modifier queries this on every pointer down).
     */
    public boolean shouldDelayChildPressedState() {
        return true;
    }

    public boolean showContextMenuForChild(View arg0) {
        return showContextMenuForChild(arg0, 0.0f, 0.0f);
    }

    public boolean showContextMenuForChild(View arg0, float arg1, float arg2) {
        if (getContext() instanceof android.app.Activity) {
            return ((android.app.Activity) getContext())
                    .showContextMenuForView(arg0);
        }
        if (mParent != null) {
            return mParent.showContextMenuForChild(arg0, arg1, arg2);
        }
        return false;
    }

    public ActionMode startActionModeForChild(View arg0, ActionMode.Callback arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->startActionModeForChild(Landroid/view/View;Landroid/view/ActionMode$Callback;)Landroid/view/ActionMode;");
    }

    public ActionMode startActionModeForChild(View arg0, ActionMode.Callback arg1, int arg2) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->startActionModeForChild(Landroid/view/View;Landroid/view/ActionMode$Callback;I)Landroid/view/ActionMode;");
    }

    public void startLayoutAnimation() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->startLayoutAnimation()V");
    }

    public void startViewTransition(View arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->startViewTransition(Landroid/view/View;)V");
    }

    public void suppressLayout(boolean arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->suppressLayout(Z)V");
    }

    public void updateViewLayout(View arg0, ViewGroup.LayoutParams arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/view/ViewGroup;->updateViewLayout(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public ViewGroup() {
        }
        public static class LayoutParams {

        public static final int FILL_PARENT = -1;
        public static final int MATCH_PARENT = -1;
        public static final int WRAP_CONTENT = -2;
        public int height;
        public LayoutAnimationController.AnimationParameters layoutAnimationParameters;
        public int width;

        public LayoutParams(Context arg0, AttributeSet arg1) {
            // AOSP LayoutParams(Context, AttributeSet) reads layout_width /
            // layout_height through the theme; both accept an enum
            // (match_parent/wrap_content) or a dimension.
            android.content.res.TypedArray a = arg0.obtainStyledAttributes(arg1,
                    new int[] {ATTR_LAYOUT_WIDTH, ATTR_LAYOUT_HEIGHT});
            try {
                setBaseAttributes(a, 0, 1);
            } finally {
                a.close();
            }
        }

        /** android.R.attr.layout_width / layout_height, packed ids. */
        static final int ATTR_LAYOUT_WIDTH = 0x010100F4;
        static final int ATTR_LAYOUT_HEIGHT = 0x010100F5;

        public LayoutParams(ViewGroup.LayoutParams arg0) {
            width = arg0.width;
            height = arg0.height;
        }

        public LayoutParams(int arg0, int arg1) {
            width = arg0;
            height = arg1;
        }

        /** AOSP base LayoutParams has no direction-dependent state. */
        public void resolveLayoutDirection(int arg0) {
            // MarginLayoutParams resolves its relative margins here.
        }

        /**
         * Ported from AOSP ViewGroup.LayoutParams.setBaseAttributes: pulls
         * the width/height dimension values out of the styled array.
         */
        protected void setBaseAttributes(TypedArray arg0, int arg1, int arg2) {
            width = arg0.getLayoutDimension(arg1, "layout_width");
            height = arg0.getLayoutDimension(arg2, "layout_height");
        }

            /** Scratch mirror constructor (SkeletonGen). */
            public LayoutParams() {
            }
        }
        public static class MarginLayoutParams extends ViewGroup.LayoutParams {

            /** AOSP MarginLayoutParams.DEFAULT_MARGIN_RELATIVE. */
            public static final int DEFAULT_MARGIN_RELATIVE = Integer.MIN_VALUE;

            /** android.R.attr.layout_margin* packed ids. */
            private static final int ATTR_LAYOUT_MARGIN = 0x010100F6;
            private static final int ATTR_LAYOUT_MARGIN_LEFT = 0x010100F7;
            private static final int ATTR_LAYOUT_MARGIN_TOP = 0x010100F8;
            private static final int ATTR_LAYOUT_MARGIN_RIGHT = 0x010100F9;
            private static final int ATTR_LAYOUT_MARGIN_BOTTOM = 0x010100FA;
            private static final int ATTR_LAYOUT_MARGIN_START = 0x010103B5;
            private static final int ATTR_LAYOUT_MARGIN_END = 0x010103B6;
            private static final int ATTR_LAYOUT_MARGIN_HORIZONTAL = 0x0101053B;
            private static final int ATTR_LAYOUT_MARGIN_VERTICAL = 0x0101053C;

            public int bottomMargin;
            public int leftMargin;
            public int rightMargin;
            public int topMargin;

            private int mMarginStart = DEFAULT_MARGIN_RELATIVE;
            private int mMarginEnd = DEFAULT_MARGIN_RELATIVE;
            private boolean mNeedsResolve;

            public MarginLayoutParams(Context arg0, AttributeSet arg1) {
                super(arg0, arg1);
                TypedArray a = arg0.obtainStyledAttributes(arg1, new int[] {
                        ATTR_LAYOUT_MARGIN, ATTR_LAYOUT_MARGIN_LEFT,
                        ATTR_LAYOUT_MARGIN_TOP, ATTR_LAYOUT_MARGIN_RIGHT,
                        ATTR_LAYOUT_MARGIN_BOTTOM, ATTR_LAYOUT_MARGIN_START,
                        ATTR_LAYOUT_MARGIN_END, ATTR_LAYOUT_MARGIN_HORIZONTAL,
                        ATTR_LAYOUT_MARGIN_VERTICAL});
                try {
                    int margin = a.getDimensionPixelSize(0,
                            DEFAULT_MARGIN_RELATIVE);
                    if (margin != DEFAULT_MARGIN_RELATIVE) {
                        leftMargin = margin;
                        topMargin = margin;
                        rightMargin = margin;
                        bottomMargin = margin;
                        mMarginStart = margin;
                        mMarginEnd = margin;
                    }
                    leftMargin = a.getDimensionPixelSize(1, leftMargin);
                    topMargin = a.getDimensionPixelSize(2, topMargin);
                    rightMargin = a.getDimensionPixelSize(3, rightMargin);
                    bottomMargin = a.getDimensionPixelSize(4, bottomMargin);
                    int marginStart = a.getDimensionPixelSize(5,
                            DEFAULT_MARGIN_RELATIVE);
                    if (marginStart != DEFAULT_MARGIN_RELATIVE) {
                        mMarginStart = marginStart;
                    } else if (mMarginStart == DEFAULT_MARGIN_RELATIVE
                            && margin != DEFAULT_MARGIN_RELATIVE) {
                        mMarginStart = margin;
                    }
                    int marginEnd = a.getDimensionPixelSize(6,
                            DEFAULT_MARGIN_RELATIVE);
                    if (marginEnd != DEFAULT_MARGIN_RELATIVE) {
                        mMarginEnd = marginEnd;
                    } else if (mMarginEnd == DEFAULT_MARGIN_RELATIVE
                            && margin != DEFAULT_MARGIN_RELATIVE) {
                        mMarginEnd = margin;
                    }
                    int horizontal = a.getDimensionPixelSize(7,
                            DEFAULT_MARGIN_RELATIVE);
                    if (horizontal != DEFAULT_MARGIN_RELATIVE) {
                        leftMargin = horizontal;
                        rightMargin = horizontal;
                    }
                    int vertical = a.getDimensionPixelSize(8,
                            DEFAULT_MARGIN_RELATIVE);
                    if (vertical != DEFAULT_MARGIN_RELATIVE) {
                        topMargin = vertical;
                        bottomMargin = vertical;
                    }
                    mNeedsResolve = mMarginStart != DEFAULT_MARGIN_RELATIVE
                            || mMarginEnd != DEFAULT_MARGIN_RELATIVE;
                } finally {
                    a.recycle();
                }
            }

            public MarginLayoutParams(int arg0, int arg1) {
                super(arg0, arg1);
            }

            public MarginLayoutParams(MarginLayoutParams arg0) {
                super(arg0);
                leftMargin = arg0.leftMargin;
                topMargin = arg0.topMargin;
                rightMargin = arg0.rightMargin;
                bottomMargin = arg0.bottomMargin;
                mMarginStart = arg0.mMarginStart;
                mMarginEnd = arg0.mMarginEnd;
                mNeedsResolve = arg0.mNeedsResolve;
            }

            public MarginLayoutParams(ViewGroup.LayoutParams arg0) {
                super(arg0);
            }

            public int getLayoutDirection() {
                return LAYOUT_DIRECTION_LTR;
            }

            public int getMarginEnd() {
                if (mMarginEnd != DEFAULT_MARGIN_RELATIVE) {
                    return mMarginEnd;
                }
                return rightMargin;
            }

            public int getMarginStart() {
                if (mMarginStart != DEFAULT_MARGIN_RELATIVE) {
                    return mMarginStart;
                }
                return leftMargin;
            }

            public boolean isMarginRelative() {
                return mMarginStart != DEFAULT_MARGIN_RELATIVE
                        || mMarginEnd != DEFAULT_MARGIN_RELATIVE;
            }

            public void resolveLayoutDirection(int arg0) {
                if (!isMarginRelative()) {
                    return;
                }
                final boolean rtl = arg0 == LAYOUT_DIRECTION_RTL;
                if (rtl) {
                    leftMargin = getMarginEnd();
                    rightMargin = getMarginStart();
                } else {
                    leftMargin = getMarginStart();
                    rightMargin = getMarginEnd();
                }
                mNeedsResolve = false;
            }

            public void setMarginEnd(int arg0) {
                mMarginEnd = arg0;
                rightMargin = arg0;
                mNeedsResolve = true;
            }

            public void setMarginStart(int arg0) {
                mMarginStart = arg0;
                leftMargin = arg0;
                mNeedsResolve = true;
            }

            public void setMargins(int arg0, int arg1, int arg2, int arg3) {
                leftMargin = arg0;
                topMargin = arg1;
                rightMargin = arg2;
                bottomMargin = arg3;
                mNeedsResolve = isMarginRelative();
            }

            /** AOSP ViewGroup.LayoutParams.resolveLayoutDirection entry. */
            boolean needsResolve() {
                return mNeedsResolve;
            }

            /** Scratch mirror constructor (SkeletonGen). */
            public MarginLayoutParams() {
            }
        }
        public static interface OnHierarchyChangeListener {

        public abstract void onChildViewAdded(View arg0, View arg1);

        public abstract void onChildViewRemoved(View arg0, View arg1);
        }
    }
