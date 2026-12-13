package android.widget;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import java.util.List;
import java.util.Map;

/**
 * Tartine: map-backed list adapter, mirroring AOSP
 * {@code android.widget.SimpleAdapter}. Each row maps the named keys onto the
 * paired target view ids; text, images and drawables are understood.
 */
public class SimpleAdapter extends BaseAdapter {

    private final Context mContext;
    private final List<? extends Map<String, ?>> mData;
    private final int mResource;
    private final String[] mFrom;
    private final int[] mTo;
    private final LayoutInflater mInflater;

    public SimpleAdapter(Context context,
            List<? extends Map<String, ?>> data, int resource, String[] from,
            int[] to) {
        mContext = context;
        mData = data;
        mResource = resource;
        mFrom = from;
        mTo = to;
        mInflater = LayoutInflater.from(context);
    }

    public int getCount() {
        return mData.size();
    }

    public Object getItem(int position) {
        return mData.get(position);
    }

    public long getItemId(int position) {
        return position;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = mInflater.inflate(mResource, parent, false);
        }
        Map<String, ?> data = mData.get(position);
        for (int i = 0; i < mTo.length; i++) {
            View target = view.findViewById(mTo[i]);
            Object value = data.get(mFrom[i]);
            bind(target, value);
        }
        return view;
    }

    public View getDropDownView(int position, View convertView,
            ViewGroup parent) {
        return getView(position, convertView, parent);
    }

    private static void bind(View target, Object value) {
        if (target instanceof TextView) {
            ((TextView) target).setText(value == null
                    ? "" : value.toString());
        } else if (target instanceof ImageView) {
            ImageView image = (ImageView) target;
            if (value instanceof Integer) {
                image.setImageResource((Integer) value);
            } else if (value instanceof Drawable) {
                image.setImageDrawable((Drawable) value);
            }
        }
    }
}
