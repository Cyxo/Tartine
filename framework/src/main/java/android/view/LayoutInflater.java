package android.view;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.util.AttributeSet;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import org.xmlpull.v1.XmlPullParser;

/**
 * Tartine: the XML-to-view inflater, ported from AOSP
 * {@code android.view.LayoutInflater}. Reads a compiled layout document
 * (through {@code Resources.getLayout}, which the host backs with
 * {@code tartine.apk.BinaryXml}) and builds the view tree: element names map
 * to widget classes, {@code Factory}/{@code Factory2} hooks and the app's
 * {@code onCreateView} get first refusal, and each child's layout params come
 * from the parent container.
 *
 * <p>The platform's {@code PhoneLayoutInflater} name mapping is folded into
 * {@link #onCreateView(String, AttributeSet)}: a name without a package
 * prefix is tried against {@code android.widget.}, {@code android.webkit.}
 * and {@code android.app.}. Guest widget classes (androidx, an app's own
 * views) load through the thread context class loader the launcher installs.
 */
public class LayoutInflater {

    private static final String[] CLASS_PREFIXES = {
        "android.widget.", "android.webkit.", "android.app."
    };

    private final Context mContext;
    /** AOSP mConstructorArgs[0]: the themed context for the current tag. */
    private Context mConstructorContext;
    private LayoutInflater.Factory mFactory;
    private LayoutInflater.Factory2 mFactory2;
    private LayoutInflater.Factory2 mPrivateFactory;
    private LayoutInflater.Filter mFilter;
    /**
     * AOSP {@code mFactorySet}: a factory may be installed once per
     * inflater. Clones do not inherit the flag, which is what lets a
     * Fragment install its factory on {@code getLayoutInflater()} even
     * though the activity inflater already carries AppCompat's.
     */
    private boolean mFactorySet;

    /**
     * The shell's inflater is the PhoneLayoutInflater equivalent (it carries
     * the platform name prefixes); AOSP's concrete subclass has a public
     * {@code (Context)} constructor, so widening this one keeps the shell's
     * service registry able to build it without recursing through
     * {@link #from(Context)}.
     */
    public LayoutInflater(Context context) {
        mContext = context;
    }

    protected LayoutInflater(LayoutInflater original, Context newContext) {
        mContext = newContext;
        mFactory = original.mFactory;
        mFactory2 = original.mFactory2;
        mPrivateFactory = original.mPrivateFactory;
        mFilter = original.mFilter;
        // AOSP deliberately does not copy mFactorySet: a cloned inflater
        // may merge one more factory on top of the inherited ones.
    }

    public static LayoutInflater from(Context context) {
        LayoutInflater inflater = (LayoutInflater) context
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        if (inflater == null) {
            inflater = new LayoutInflater(context);
        }
        return inflater;
    }

    public LayoutInflater cloneInContext(Context newContext) {
        return new LayoutInflater(this, newContext);
    }

    public Context getContext() {
        return mContext;
    }

    public final LayoutInflater.Factory getFactory() {
        return mFactory;
    }

    public final LayoutInflater.Factory2 getFactory2() {
        return mFactory2;
    }

    public LayoutInflater.Filter getFilter() {
        return mFilter;
    }

    public void setFactory(LayoutInflater.Factory factory) {
        if (mFactorySet) {
            throw new IllegalStateException(
                    "A factory has already been set on this LayoutInflater");
        }
        if (factory == null) {
            throw new NullPointerException("Given factory can not be null");
        }
        mFactorySet = true;
        if (mFactory == null) {
            mFactory = factory;
        } else {
            mFactory = new FactoryMerger(factory, null, mFactory, mFactory2);
        }
    }

    public void setFactory2(LayoutInflater.Factory2 factory) {
        if (mFactorySet) {
            throw new IllegalStateException(
                    "A factory has already been set on this LayoutInflater");
        }
        if (factory == null) {
            throw new NullPointerException("Given factory can not be null");
        }
        mFactorySet = true;
        if (mFactory == null) {
            mFactory = mFactory2 = factory;
        } else {
            mFactory = mFactory2 = new FactoryMerger(factory, factory, mFactory, mFactory2);
        }
    }

    /** AOSP's activity-owned fallback, preserved when Fragment installs its factory. */
    public void setPrivateFactory(LayoutInflater.Factory2 factory) {
        mPrivateFactory = factory;
    }

    public void setFilter(LayoutInflater.Filter filter) {
        mFilter = filter;
    }

    public View inflate(int resource, ViewGroup root) {
        return inflate(resource, root, root != null);
    }

    public View inflate(int resource, ViewGroup root, boolean attachToRoot) {
        XmlResourceParser parser = getContext().getResources().getLayout(resource);
        try {
            return inflate(parser, root, attachToRoot);
        } finally {
            parser.close();
        }
    }

    public View inflate(XmlPullParser parser, ViewGroup root) {
        return inflate(parser, root, root != null);
    }

    public View inflate(XmlPullParser parser, ViewGroup root, boolean attachToRoot) {
        synchronized (this) {
            try {
                AttributeSet attrs = asAttributes(parser);
                int type;
                while ((type = parser.next()) != XmlPullParser.START_TAG
                        && type != XmlPullParser.END_DOCUMENT) {
                    // skip text and processing instructions
                }
                if (type != XmlPullParser.START_TAG) {
                    throw new RuntimeException(
                            parser.getPositionDescription() + ": No start tag found!");
                }
                String name = parser.getName();
                if ("merge".equals(name)) {
                    if (root == null || !attachToRoot) {
                        throw new RuntimeException(
                                "<merge /> can be used only with a valid "
                                        + "ViewGroup root and attachToRoot=true");
                    }
                    rInflate(parser, root, attrs, false);
                    return root;
                }
                View temp = createViewFromTag(root, name, attrs);
                ViewGroup.LayoutParams params = null;
                if (root != null) {
                    params = root.generateLayoutParams(attrs);
                    if (!attachToRoot) {
                        temp.setLayoutParams(params);
                    }
                }
                rInflateChildren(parser, temp, attrs, true);
                if (root != null && attachToRoot) {
                    root.addView(temp, params);
                }
                return root == null || !attachToRoot ? temp : root;
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException("Error inflating XML", e);
            }
        }
    }

    private void rInflateChildren(XmlPullParser parser, View parent,
            AttributeSet attrs, boolean finishInflate) throws Exception {
        rInflate(parser, parent, attrs, finishInflate);
    }

    /**
     * Recursive descent over the element's children, mirroring AOSP
     * {@code LayoutInflater.rInflate}: handles {@code <include>},
     * {@code <requestFocus>}, {@code <tag>} and {@code <merge>} specially,
     * and otherwise creates and attaches each child.
     */
    private void rInflate(XmlPullParser parser, View parent, AttributeSet attrs,
            boolean finishInflate) throws Exception {
        final int depth = parser.getDepth();
        int type;
        while (((type = parser.next()) != XmlPullParser.END_TAG
                || parser.getDepth() > depth)
                && type != XmlPullParser.END_DOCUMENT) {
            if (type != XmlPullParser.START_TAG) {
                continue;
            }
            String name = parser.getName();
            if ("requestFocus".equals(name)) {
                View focus = parent;
                if (focus instanceof ViewGroup) {
                    ViewGroup group = (ViewGroup) focus;
                    if (group.getChildCount() > 0) {
                        group.getChildAt(0).requestFocus();
                    }
                }
                continue;
            }
            if ("tag".equals(name)) {
                continue;
            }
            if ("include".equals(name)) {
                inflateInclude(parent, asAttributes(parser));
                continue;
            }
            if ("merge".equals(name)) {
                rInflate(parser, parent, asAttributes(parser), finishInflate);
                continue;
            }
            View view = createViewFromTag(parent, name, asAttributes(parser));
            ViewGroup group = parent instanceof ViewGroup ? (ViewGroup) parent : null;
            ViewGroup.LayoutParams params = null;
            if (group != null) {
                params = group.generateLayoutParams(asAttributes(parser));
            }
            rInflateChildren(parser, view, asAttributes(parser), true);
            if (group != null) {
                group.addView(view, params);
            }
        }
        if (finishInflate && parent instanceof ViewGroup) {
            ((ViewGroup) parent).onFinishInflate();
        }
    }

    /**
     * AOSP {@code LayoutInflater.parseInclude}: resolves the include's
     * {@code android:layout} resource and splices that document into the
     * current parent. A {@code <merge>} root contributes its children
     * directly; any other root is created as one child whose layout params
     * come from the include element.
     */
    private void inflateInclude(View parent, AttributeSet attrs)
            throws Exception {
        if (attrs == null || !(parent instanceof ViewGroup)) {
            return;
        }
        int layoutId = attrs.getAttributeResourceValue(null, "layout", 0);
        if (layoutId == 0) {
            throw new RuntimeException("Unable to resolve an <include> layout"
                    + " attribute");
        }
        XmlPullParser parser = mContext.getResources().getXml(layoutId);
        int type;
        do {
            type = parser.next();
        } while (type != XmlPullParser.START_TAG
                && type != XmlPullParser.END_DOCUMENT);
        if (type != XmlPullParser.START_TAG) {
            return;
        }
        String name = parser.getName();
        if ("merge".equals(name)) {
            rInflate(parser, parent, asAttributes(parser), false);
            return;
        }
        View view = createViewFromTag(parent, name, asAttributes(parser));
        ViewGroup group = (ViewGroup) parent;
        ViewGroup.LayoutParams params = group.generateLayoutParams(attrs);
        rInflateChildren(parser, view, asAttributes(parser), true);
        group.addView(view, params);
    }

    /**
     * AOSP {@code LayoutInflater.createViewFromTag}: a factory gets first
     * refusal, then the platform {@code onCreateView} resolution runs.
     */
    private View createViewFromTag(View parent, String name, AttributeSet attrs) {
        String viewName = name;
        if ("view".equals(viewName)) {
            viewName = attrs == null ? null
                    : attrs.getAttributeValue(null, "class");
            if (viewName == null) {
                viewName = "android.view.View";
            }
        }
        // AOSP createViewFromTag: descendants inherit their parent's themed
        // context (TextInputLayout installs its edit-text overlay this way).
        Context context = parent == null ? mContext : parent.getContext();
        Context previous = mConstructorContext;
        mConstructorContext = context;
        try {
            View view = null;
            if (mFactory2 != null) {
                view = mFactory2.onCreateView(parent, viewName, context, attrs);
            } else if (mFactory != null) {
                view = mFactory.onCreateView(viewName, context, attrs);
            }
            if (view == null && mPrivateFactory != null) {
                view = mPrivateFactory.onCreateView(parent, viewName, context, attrs);
            }
            if (view == null) {
                view = onCreateView(parent, viewName, attrs);
            }
            return view;
        } finally {
            mConstructorContext = previous;
        }
    }

    public final View createView(String name, String prefix, AttributeSet attrs) {
        return createView(mContext, name, prefix, attrs);
    }

    public final View createView(Context context, String name, String prefix,
            AttributeSet attrs) {
        // A factory gets first refusal, then the activity's private factory.
        View view = null;
        if (mFactory2 != null) {
            view = mFactory2.onCreateView(null, name, context, attrs);
        } else if (mFactory != null) {
            view = mFactory.onCreateView(name, context, attrs);
        }
        if (view == null && mPrivateFactory != null) {
            view = mPrivateFactory.onCreateView(null, name, context, attrs);
        }
        return view == null ? onCreateView(null, name, attrs) : view;
    }

    /**
     * AOSP {@code PhoneLayoutInflater.onCreateView}: resolves simple names
     * against the platform prefixes, then falls back to the fully-qualified
     * name loaded through the guest class loader.
     */
    protected View onCreateView(View parent, String name, AttributeSet attrs) {
        // AOSP: a bare <View> tag names android.view.View (layout XML written
        // with the platform base class rather than a widget).
        if ("View".equals(name)) {
            name = "android.view.View";
        }
        if (name.indexOf('.') == -1) {
            for (String prefix : CLASS_PREFIXES) {
                View view = tryCreate(prefix + name, attrs);
                if (view != null) {
                    return view;
                }
            }
        }
        View view = tryCreate(name, attrs);
        if (view == null) {
            throw new RuntimeException(
                    "Unable to inflate view: " + name + " (no two-argument "
                            + "(Context, AttributeSet) constructor found)");
        }
        return view;
    }

    protected View onCreateView(String name, AttributeSet attrs) {
        return onCreateView(null, name, attrs);
    }

    public View onCreateView(Context context, View parent, String name,
            AttributeSet attrs) {
        return onCreateView(parent, name, attrs);
    }

    /** Instantiates a widget via its {@code (Context, AttributeSet)} ctor. */
    private View tryCreate(String className, AttributeSet attrs) {
        Class<?> clazz = loadClass(className);
        if (clazz == null || !View.class.isAssignableFrom(clazz)) {
            return null;
        }
        if (mFilter != null && !mFilter.onLoadClass(clazz)) {
            return null;
        }
        try {
            Constructor<?> ctor = clazz.getConstructor(
                    Context.class, AttributeSet.class);
            Context context = mConstructorContext == null ? mContext : mConstructorContext;
            return (View) ctor.newInstance(context, attrs);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (InstantiationException | IllegalAccessException e) {
            throw new RuntimeException("Could not instantiate view " + className, e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new RuntimeException("Could not instantiate view " + className, cause);
        }
    }

    private static Class<?> loadClass(String className) {
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = LayoutInflater.class.getClassLoader();
        }
        try {
            return Class.forName(className, true, loader);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static AttributeSet asAttributes(XmlPullParser parser) {
        return parser instanceof AttributeSet ? (AttributeSet) parser : null;
    }

    /** Scratch mirror constructor (SkeletonGen). */
    public LayoutInflater() {
        this(null);
    }

    /**
     * AOSP {@code FactoryMerger}: consults the newly installed factory
     * first and the previously installed one second, so a later factory
     * (the fragment manager's) does not displace the earlier one
     * (AppCompat's view inflater). Each side is tried through its
     * {@link Factory2} overload when available.
     */
    private static class FactoryMerger implements LayoutInflater.Factory2 {

        private final LayoutInflater.Factory mF1;
        private final LayoutInflater.Factory2 mF12;
        private final LayoutInflater.Factory mF2;
        private final LayoutInflater.Factory2 mF22;

        FactoryMerger(LayoutInflater.Factory f1, LayoutInflater.Factory2 f12,
                LayoutInflater.Factory f2, LayoutInflater.Factory2 f22) {
            mF1 = f1;
            mF12 = f12;
            mF2 = f2;
            mF22 = f22;
        }

        @Override
        public View onCreateView(String name, Context context, AttributeSet attrs) {
            View view = mF1.onCreateView(name, context, attrs);
            if (view != null) {
                return view;
            }
            return mF2.onCreateView(name, context, attrs);
        }

        @Override
        public View onCreateView(View parent, String name, Context context,
                AttributeSet attrs) {
            View view = mF12 != null
                    ? mF12.onCreateView(parent, name, context, attrs)
                    : mF1.onCreateView(name, context, attrs);
            if (view != null) {
                return view;
            }
            return mF22 != null
                    ? mF22.onCreateView(parent, name, context, attrs)
                    : mF2.onCreateView(name, context, attrs);
        }
    }

    public static interface Factory2 extends LayoutInflater.Factory {

        public abstract View onCreateView(View arg0, String arg1, Context arg2,
                AttributeSet arg3);
    }

    public static interface Factory {

        public abstract View onCreateView(String arg0, Context arg1, AttributeSet arg2);
    }

    public static interface Filter {

        public abstract boolean onLoadClass(Class arg0);
    }
}
