package android.content;

import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * AOSP {@code ClipDescription}: the label and MIME types that describe a
 * {@link ClipData}. Extras and classification metadata are retained for
 * readback; the desktop clipboard has no equivalent and supplies none.
 */
public class ClipDescription implements Parcelable {

    public static final int CLASSIFICATION_COMPLETE = 3;
    public static final int CLASSIFICATION_NOT_COMPLETE = 1;
    public static final int CLASSIFICATION_NOT_PERFORMED = 2;
    public static Parcelable.Creator CREATOR;
    public static final String EXTRA_IS_REMOTE_DEVICE = "android.content.extra.IS_REMOTE_DEVICE";
    public static final String EXTRA_IS_SENSITIVE = "android.content.extra.IS_SENSITIVE";
    public static final String MIMETYPE_TEXT_HTML = "text/html";
    public static final String MIMETYPE_TEXT_INTENT = "text/vnd.android.intent";
    public static final String MIMETYPE_TEXT_PLAIN = "text/plain";
    public static final String MIMETYPE_TEXT_URILIST = "text/uri-list";
    public static final String MIMETYPE_UNKNOWN = "application/octet-stream";

    private final CharSequence mLabel;
    private final String[] mMimeTypes;
    private final long mTimestamp;
    private PersistableBundle mExtras;

    /** AOSP copy constructor. */
    public ClipDescription(ClipDescription other) {
        if (other == null) {
            throw new NullPointerException("other");
        }
        mLabel = other.mLabel;
        mMimeTypes = other.mMimeTypes.clone();
        mTimestamp = other.mTimestamp;
        mExtras = other.mExtras;
    }

    /** AOSP constructor; null MIME types mean "no declared types". */
    public ClipDescription(CharSequence label, String[] mimeTypes) {
        mLabel = label;
        mMimeTypes = mimeTypes == null ? new String[0] : mimeTypes.clone();
        mTimestamp = System.currentTimeMillis();
    }

    /** AOSP wildcard MIME matching ({@code type/*}, {@code *}{@code /*}). */
    public static boolean compareMimeTypes(String concrete, String desired) {
        if (concrete == null || desired == null) {
            return false;
        }
        int concreteSlash = concrete.indexOf('/');
        int desiredSlash = desired.indexOf('/');
        if (concreteSlash < 0 || desiredSlash < 0) {
            return concrete.equals(desired);
        }
        String type = concrete.substring(0, concreteSlash);
        String subtype = concrete.substring(concreteSlash + 1);
        String desiredType = desired.substring(0, desiredSlash);
        String desiredSubtype = desired.substring(desiredSlash + 1);
        if (!"*".equals(type) && !"*".equals(desiredType)
                && !type.equals(desiredType)) {
            return false;
        }
        return "*".equals(subtype) || "*".equals(desiredSubtype)
                || subtype.equals(desiredSubtype);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    /** The declared MIME types matching {@code mimeType}, or null if none. */
    public String[] filterMimeTypes(String mimeType) {
        List<String> matches = new ArrayList<>();
        for (String candidate : mMimeTypes) {
            if (compareMimeTypes(candidate, mimeType)) {
                matches.add(candidate);
            }
        }
        return matches.isEmpty() ? null : matches.toArray(new String[0]);
    }

    public int getClassificationStatus() {
        return CLASSIFICATION_NOT_PERFORMED;
    }

    public float getConfidenceScore(String mimeType) {
        return 0.0f;
    }

    public PersistableBundle getExtras() {
        return mExtras;
    }

    public CharSequence getLabel() {
        return mLabel;
    }

    public String getMimeType(int index) {
        return mMimeTypes[index];
    }

    public int getMimeTypeCount() {
        return mMimeTypes.length;
    }

    public long getTimestamp() {
        return mTimestamp;
    }

    public boolean hasMimeType(String mimeType) {
        for (String candidate : mMimeTypes) {
            if (compareMimeTypes(candidate, mimeType)) {
                return true;
            }
        }
        return false;
    }

    /** AOSP styled text means a text MIME type beyond plain text. */
    public boolean isStyledText() {
        for (String mimeType : mMimeTypes) {
            if (mimeType.startsWith("text/")
                    && !MIMETYPE_TEXT_PLAIN.equals(mimeType)) {
                return true;
            }
        }
        return false;
    }

    public void setExtras(PersistableBundle extras) {
        mExtras = extras;
    }

    @Override
    public String toString() {
        return "ClipDescription{label=" + mLabel + ", mimeTypes="
                + Arrays.toString(mMimeTypes) + '}';
    }

    /** Parceling is process-local: the description is not serialized. */
    @Override
    public void writeToParcel(Parcel dest, int flags) {
    }
}
