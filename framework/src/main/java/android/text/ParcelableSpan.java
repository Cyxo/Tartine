package android.text;

import android.os.Parcelable;

/** AOSP ParcelableSpan: a span that can be written into a parcel. */
public interface ParcelableSpan extends Parcelable {
    int getSpanTypeId();
}
