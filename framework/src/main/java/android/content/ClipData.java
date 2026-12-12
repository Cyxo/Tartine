package android.content;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.view.textclassifier.TextLinks;
import java.util.ArrayList;
import java.util.List;

/**
 * AOSP {@code ClipData}: a label, a description (MIME types and extras) and
 * one or more {@link Item}s. Items carry plain text, HTML text, a URI or an
 * intent; only an item's plain text mirrors to the desktop clipboard.
 *
 * <p>Parceling is a documented degradation: the desktop clipboard is
 * process-local, so {@link #writeToParcel} drops the clip instead of
 * serializing it.
 */
public class ClipData implements Parcelable {

    public static Parcelable.Creator CREATOR;

    private final ClipDescription mDescription;
    private final List<Item> mItems;

    /** AOSP copy constructor: deep-copies the description and items. */
    public ClipData(ClipData other) {
        if (other == null) {
            throw new NullPointerException("other");
        }
        mDescription = new ClipDescription(other.mDescription);
        mItems = new ArrayList<>(other.mItems.size());
        for (Item item : other.mItems) {
            mItems.add(new Item(item));
        }
    }

    /** AOSP constructor from a description and one item. */
    public ClipData(ClipDescription description, Item item) {
        if (description == null || item == null) {
            throw new NullPointerException("description and item");
        }
        mDescription = description;
        mItems = new ArrayList<>();
        mItems.add(item);
    }

    /** AOSP constructor from a label, MIME types and one item. */
    public ClipData(CharSequence label, String[] mimeTypes, Item item) {
        mDescription = new ClipDescription(label, mimeTypes);
        mItems = new ArrayList<>();
        mItems.add(item);
    }

    public void addItem(Item item) {
        if (item == null) {
            throw new NullPointerException("item");
        }
        mItems.add(item);
    }

    /** AOSP resolves content URIs with the resolver; the shell keeps the item. */
    public void addItem(ContentResolver resolver, Item item) {
        addItem(item);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public ClipDescription getDescription() {
        return mDescription;
    }

    public Item getItemAt(int index) {
        return mItems.get(index);
    }

    public int getItemCount() {
        return mItems.size();
    }

    /** AOSP {@code newPlainText}: one {@code text/plain} item. */
    public static ClipData newPlainText(CharSequence label, CharSequence text) {
        return new ClipData(label, new String[] {
                ClipDescription.MIMETYPE_TEXT_PLAIN}, new Item(text));
    }

    /** AOSP {@code newHtmlText}: plain text plus an HTML representation. */
    public static ClipData newHtmlText(CharSequence label, CharSequence text,
            String htmlText) {
        return new ClipData(label, new String[] {
                ClipDescription.MIMETYPE_TEXT_HTML}, new Item(text, htmlText));
    }

    /** AOSP {@code newIntent}: one intent item. */
    public static ClipData newIntent(CharSequence label, Intent intent) {
        return new ClipData(label, new String[] {
                ClipDescription.MIMETYPE_TEXT_INTENT}, new Item(intent));
    }

    /** AOSP {@code newRawUri}: a URI item without content resolution. */
    public static ClipData newRawUri(CharSequence label, Uri uri) {
        return new ClipData(label, new String[] {
                ClipDescription.MIMETYPE_TEXT_URILIST}, new Item(uri));
    }

    /**
     * AOSP {@code newUri}: resolving the content type and read permission
     * needs a live provider; the shell copies the URI directly.
     */
    public static ClipData newUri(ContentResolver resolver, CharSequence label,
            Uri uri) {
        return newRawUri(label, uri);
    }

    @Override
    public String toString() {
        return "ClipData{description=" + mDescription + ", items=" + mItems
                + '}';
    }

    /** Parceling is process-local: the clip is intentionally not serialized. */
    @Override
    public void writeToParcel(Parcel dest, int flags) {
    }

    /**
     * AOSP {@code ClipData.Item}: one clip payload. At most one payload kind
     * is meaningful at a time; {@link #coerceToText} picks the text form.
     */
    public static class Item {

        private final CharSequence mText;
        private final String mHtmlText;
        private final Intent mIntent;
        private final Uri mUri;
        private final TextLinks mTextLinks;

        public Item(Intent intent) {
            this(null, null, intent, null);
        }

        public Item(Uri uri) {
            this(null, null, null, uri);
        }

        public Item(CharSequence text) {
            this(text, null, null, null);
        }

        public Item(CharSequence text, Intent intent, Uri uri) {
            this(text, null, intent, uri);
        }

        public Item(CharSequence text, String htmlText) {
            this(text, htmlText, null, null);
        }

        public Item(CharSequence text, String htmlText, Intent intent, Uri uri) {
            mText = text;
            mHtmlText = htmlText;
            mIntent = intent;
            mUri = uri;
            mTextLinks = null;
        }

        private Item(Item other) {
            mText = other.mText;
            mHtmlText = other.mHtmlText;
            mIntent = other.mIntent;
            mUri = other.mUri;
            mTextLinks = other.mTextLinks;
        }

        /**
         * AOSP coercion order: text, then URI, then the intent's text form
         * ({@code Intent.toUri} is still a named framework gap).
         */
        public CharSequence coerceToText(Context context) {
            if (mText != null) {
                return mText;
            }
            if (mUri != null) {
                return mUri.toString();
            }
            if (mIntent != null) {
                return mIntent.toString();
            }
            return null;
        }

        public CharSequence coerceToStyledText(Context context) {
            return mText;
        }

        /** HTML when the clip carries it, else the plain text as a fallback. */
        public String coerceToHtmlText(Context context) {
            if (mHtmlText != null) {
                return mHtmlText;
            }
            return mText == null ? null : mText.toString();
        }

        public String getHtmlText() {
            return mHtmlText;
        }

        public Intent getIntent() {
            return mIntent;
        }

        public IntentSender getIntentSender() {
            return null;
        }

        public CharSequence getText() {
            return mText;
        }

        public TextLinks getTextLinks() {
            return mTextLinks;
        }

        public Uri getUri() {
            return mUri;
        }

        @Override
        public String toString() {
            if (mText != null) {
                return "Item{" + mText + '}';
            }
            if (mUri != null) {
                return "Item{" + mUri + '}';
            }
            if (mIntent != null) {
                return "Item{" + mIntent + '}';
            }
            return "Item{}";
        }
    }
}
