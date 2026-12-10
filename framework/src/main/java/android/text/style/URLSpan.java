package android.text.style;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Parcel;
import android.text.ParcelableSpan;
import android.util.Log;
import android.view.View;

/**
 * AOSP URLSpan: a clickable run that opens its URL through an ACTION_VIEW
 * intent. Ported from frameworks/base
 * core/java/android/text/style/URLSpan.java.
 */
public class URLSpan extends ClickableSpan implements ParcelableSpan {

    /** AOSP TextUtils.URL_SPAN parcel type id. */
    private static final int SPAN_TYPE_ID = 11;

    /** AOSP Browser.EXTRA_APPLICATION_ID (the provider class is not modeled). */
    private static final String EXTRA_APPLICATION_ID =
            "com.android.browser.application_id";

    private static final String LOG_TAG = "URLSpan";

    private final String url;

    public URLSpan(String url) {
        this.url = url;
    }

    /** AOSP parcel constructor: reads the URL written by writeToParcel. */
    public URLSpan(Parcel src) {
        url = src.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public int getSpanTypeId() {
        return SPAN_TYPE_ID;
    }

    public String getURL() {
        return url;
    }

    @Override
    public void onClick(View widget) {
        Uri uri = Uri.parse(getURL());
        Context context = widget.getContext();
        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
        intent.putExtra(EXTRA_APPLICATION_ID, context.getPackageName());
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Log.w(LOG_TAG, "Activity not found for " + uri);
        }
    }

    @Override
    public String toString() {
        return "URLSpan{" + url + '}';
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(url);
    }
}
