package android.content;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PatternMatcher;
import android.util.Printer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlSerializer;

    public class IntentFilter implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public static final int MATCH_ADJUSTMENT_MASK = 65535;
    public static final int MATCH_ADJUSTMENT_NORMAL = 32768;
    public static final int MATCH_CATEGORY_EMPTY = 1048576;
    public static final int MATCH_CATEGORY_HOST = 3145728;
    public static final int MATCH_CATEGORY_MASK = 268369920;
    public static final int MATCH_CATEGORY_PATH = 5242880;
    public static final int MATCH_CATEGORY_PORT = 4194304;
    public static final int MATCH_CATEGORY_SCHEME = 2097152;
    public static final int MATCH_CATEGORY_SCHEME_SPECIFIC_PART = 5767168;
    public static final int MATCH_CATEGORY_TYPE = 6291456;
    public static final int NO_MATCH_ACTION = -3;
    public static final int NO_MATCH_CATEGORY = -4;
    public static final int NO_MATCH_DATA = -2;
    public static final int NO_MATCH_TYPE = -1;
    public static final int SYSTEM_HIGH_PRIORITY = 1000;
    public static final int SYSTEM_LOW_PRIORITY = -1000;

    /** AOSP IntentFilter state: actions, categories and the data filters. */
    private final List<String> mActions = new ArrayList<>();
    private final List<String> mCategories = new ArrayList<>();
    private final List<String> mDataSchemes = new ArrayList<>();
    private final List<String> mDataTypes = new ArrayList<>();
    private boolean mHasPartialTypes;
    private int mPriority;

    public IntentFilter() {
    }

    /** AOSP copy constructor: duplicates every list and the priority. */
    public IntentFilter(IntentFilter arg0) {
        mActions.addAll(arg0.mActions);
        mCategories.addAll(arg0.mCategories);
        mDataSchemes.addAll(arg0.mDataSchemes);
        mDataTypes.addAll(arg0.mDataTypes);
        mPriority = arg0.mPriority;
    }

    /** AOSP IntentFilter(String action): a single-action filter. */
    public IntentFilter(String arg0) {
        addAction(arg0);
    }

    /** AOSP IntentFilter(String action, String dataType). */
    public IntentFilter(String arg0, String arg1) {
        addAction(arg0);
        addDataType(arg1);
    }

    public final Iterator<String> actionsIterator() {
        return mActions.iterator();
    }

    public final void addAction(String arg0) {
        if (!mActions.contains(arg0)) {
            mActions.add(arg0);
        }
    }

    public final void addCategory(String arg0) {
        if (!mCategories.contains(arg0)) {
            mCategories.add(arg0);
        }
    }

    public final void addDataAuthority(String arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->addDataAuthority(Ljava/lang/String;Ljava/lang/String;)V");
    }

    public final void addDataPath(String arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->addDataPath(Ljava/lang/String;I)V");
    }

    public final void addDataScheme(String arg0) {
        // AOSP normalises a null scheme to the empty string.
        String scheme = arg0 == null ? "" : arg0;
        if (!mDataSchemes.contains(scheme)) {
            mDataSchemes.add(scheme);
        }
    }

    public final void addDataSchemeSpecificPart(String arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->addDataSchemeSpecificPart(Ljava/lang/String;I)V");
    }

    /** Ported from AOSP IntentFilter.addDataType: wildcard types fold. */
    public final void addDataType(String arg0) {
        final int slashpos = arg0.indexOf('/');
        final int typelen = arg0.length();
        if (slashpos > 0 && typelen >= slashpos + 2) {
            if (typelen == slashpos + 2 && arg0.charAt(slashpos + 1) == '*') {
                // "image/*" stores the "image" prefix for partial matching.
                String str = arg0.substring(0, slashpos);
                if (!mDataTypes.contains(str)) {
                    mDataTypes.add(str);
                }
                mHasPartialTypes = true;
            } else {
                if (!mDataTypes.contains(arg0)) {
                    mDataTypes.add(arg0);
                }
            }
        }
    }

    public final void addUriRelativeFilterGroup(UriRelativeFilterGroup arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->addUriRelativeFilterGroup(Landroid/content/UriRelativeFilterGroup;)V");
    }

    /** Ported from AOSP IntentFilter.asPredicate. */
    public Predicate<Intent> asPredicate() {
        return intent -> match(intent.getAction(), intent.getType(),
                intent.getScheme(), intent.getData(), intent.getCategories(),
                null) >= 0;
    }

    /** Ported from AOSP IntentFilter.asPredicateWithTypeResolution. */
    public Predicate<Intent> asPredicateWithTypeResolution(ContentResolver arg0) {
        return intent -> match(arg0, intent, true, null) >= 0;
    }

    public final Iterator<IntentFilter.AuthorityEntry> authoritiesIterator() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->authoritiesIterator()Ljava/util/Iterator;");
    }

    public final Iterator<String> categoriesIterator() {
        return mCategories.iterator();
    }

    public final void clearUriRelativeFilterGroups() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->clearUriRelativeFilterGroups()V");
    }

    public final int countActions() {
        return mActions.size();
    }

    public final int countCategories() {
        return mCategories.size();
    }

    public final int countDataAuthorities() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->countDataAuthorities()I");
    }

    public final int countDataPaths() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->countDataPaths()I");
    }

    public final int countDataSchemeSpecificParts() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->countDataSchemeSpecificParts()I");
    }

    public final int countDataSchemes() {
        return mDataSchemes.size();
    }

    public final int countDataTypes() {
        return mDataTypes.size();
    }

    public final int countUriRelativeFilterGroups() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->countUriRelativeFilterGroups()I");
    }

    public static IntentFilter create(String arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->create(Ljava/lang/String;Ljava/lang/String;)Landroid/content/IntentFilter;");
    }

    public final int describeContents() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->describeContents()I");
    }

    public void dump(Printer arg0, String arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->dump(Landroid/util/Printer;Ljava/lang/String;)V");
    }

    public final String getAction(int arg0) {
        return mActions.get(arg0);
    }

    public final String getCategory(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->getCategory(I)Ljava/lang/String;");
    }

    public final IntentFilter.AuthorityEntry getDataAuthority(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->getDataAuthority(I)Landroid/content/IntentFilter$AuthorityEntry;");
    }

    public final PatternMatcher getDataPath(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->getDataPath(I)Landroid/os/PatternMatcher;");
    }

    public final String getDataScheme(int arg0) {
        return mDataSchemes.get(arg0);
    }

    public final PatternMatcher getDataSchemeSpecificPart(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->getDataSchemeSpecificPart(I)Landroid/os/PatternMatcher;");
    }

    public final String getDataType(int arg0) {
        return mDataTypes.get(arg0);
    }

    public final int getPriority() {
        return mPriority;
    }

    public final UriRelativeFilterGroup getUriRelativeFilterGroup(int arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->getUriRelativeFilterGroup(I)Landroid/content/UriRelativeFilterGroup;");
    }

    public final boolean hasAction(String arg0) {
        return mActions.contains(arg0);
    }

    public final boolean hasCategory(String arg0) {
        return mCategories.contains(arg0);
    }

    public final boolean hasDataAuthority(Uri arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->hasDataAuthority(Landroid/net/Uri;)Z");
    }

    public final boolean hasDataPath(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->hasDataPath(Ljava/lang/String;)Z");
    }

    public final boolean hasDataScheme(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->hasDataScheme(Ljava/lang/String;)Z");
    }

    public final boolean hasDataSchemeSpecificPart(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->hasDataSchemeSpecificPart(Ljava/lang/String;)Z");
    }

    public final boolean hasDataType(String arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->hasDataType(Ljava/lang/String;)Z");
    }

    /** Ported from AOSP IntentFilter.match(ContentResolver, Intent, ...). */
    public final int match(ContentResolver arg0, Intent arg1, boolean arg2, String arg3) {
        String type = arg2 ? arg1.resolveType(arg0) : arg1.getType();
        return match(arg1.getAction(), type, arg1.getScheme(),
                arg1.getData(), arg1.getCategories(), arg3);
    }

    /** Ported from AOSP IntentFilter.match(action, type, scheme, data, ...). */
    public final int match(String arg0, String arg1, String arg2, Uri arg3, Set<String> arg4, String arg5) {
        if (arg0 != null && !matchAction(arg0)) {
            return NO_MATCH_ACTION;
        }
        int dataMatch = matchData(arg1, arg2, arg3);
        if (dataMatch < 0) {
            return dataMatch;
        }
        if (matchCategories(arg4) != null) {
            return NO_MATCH_CATEGORY;
        }
        return dataMatch;
    }

    public final boolean matchAction(String arg0) {
        return mActions.contains(arg0);
    }

    /**
     * Ported from AOSP IntentFilter.matchCategories: returns the first
     * intent category the filter does not contain, or null when all match.
     */
    public final String matchCategories(Set<String> arg0) {
        if (arg0 == null) {
            return null;
        }
        Iterator<String> it = arg0.iterator();
        while (it.hasNext()) {
            String category = it.next();
            if (!mCategories.contains(category)) {
                return category;
            }
        }
        return null;
    }

    /** Ported from AOSP IntentFilter.matchData (scheme and MIME type). */
    public final int matchData(String arg0, String arg1, Uri arg2) {
        int match = MATCH_CATEGORY_EMPTY;
        if (mDataTypes.isEmpty() && mDataSchemes.isEmpty()) {
            return arg0 == null && arg2 == null
                    ? MATCH_CATEGORY_EMPTY + MATCH_ADJUSTMENT_NORMAL
                    : NO_MATCH_DATA;
        }
        if (!mDataSchemes.isEmpty()) {
            String scheme = arg1 == null ? "" : arg1;
            if (!mDataSchemes.contains(scheme)) {
                return NO_MATCH_DATA;
            }
            match = MATCH_CATEGORY_SCHEME;
        }
        if (!mDataTypes.isEmpty()) {
            if (findMimeType(arg0)) {
                match = MATCH_CATEGORY_TYPE;
            } else {
                return NO_MATCH_TYPE;
            }
        } else if (arg0 != null) {
            return NO_MATCH_TYPE;
        }
        return match + MATCH_ADJUSTMENT_NORMAL;
    }

    /** Ported from AOSP IntentFilter.findMimeType (wildcard aware). */
    private boolean findMimeType(String type) {
        if (type == null) {
            return false;
        }
        if (mDataTypes.contains(type)) {
            return true;
        }
        if ("*/*".equals(type)) {
            return !mDataTypes.isEmpty();
        }
        if (mHasPartialTypes && mDataTypes.contains("*")) {
            return true;
        }
        int slashpos = type.indexOf('/');
        if (slashpos > 0) {
            if (mHasPartialTypes
                    && mDataTypes.contains(type.substring(0, slashpos))) {
                return true;
            }
            if (type.length() == slashpos + 2
                    && type.charAt(slashpos + 1) == '*') {
                for (String value : mDataTypes) {
                    if (type.regionMatches(0, value, 0, slashpos + 1)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public final int matchDataAuthority(Uri arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->matchDataAuthority(Landroid/net/Uri;)I");
    }

    public final Iterator<PatternMatcher> pathsIterator() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->pathsIterator()Ljava/util/Iterator;");
    }

    public void readFromXml(XmlPullParser arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->readFromXml(Lorg/xmlpull/v1/XmlPullParser;)V");
    }

    public final Iterator<PatternMatcher> schemeSpecificPartsIterator() {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->schemeSpecificPartsIterator()Ljava/util/Iterator;");
    }

    public final Iterator<String> schemesIterator() {
        return mDataSchemes.iterator();
    }

    public final void setPriority(int arg0) {
        mPriority = arg0;
    }

    public final Iterator<String> typesIterator() {
        return mDataTypes.iterator();
    }

    public final void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->writeToParcel(Landroid/os/Parcel;I)V");
    }

    public void writeToXml(XmlSerializer arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter;->writeToXml(Lorg/xmlpull/v1/XmlSerializer;)V");
    }
        public static class AuthorityEntry {

        public AuthorityEntry(String arg0, String arg1) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter$AuthorityEntry;-><init>(Ljava/lang/String;Ljava/lang/String;)V");
        }

        public boolean equals(Object arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter$AuthorityEntry;->equals(Ljava/lang/Object;)Z");
        }

        public String getHost() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter$AuthorityEntry;->getHost()Ljava/lang/String;");
        }

        public int getPort() {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter$AuthorityEntry;->getPort()I");
        }

        public int match(Uri arg0) {
            throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/IntentFilter$AuthorityEntry;->match(Landroid/net/Uri;)I");
        }

            /** Scratch mirror constructor (SkeletonGen). */
            public AuthorityEntry() {
            }
        }
    }
