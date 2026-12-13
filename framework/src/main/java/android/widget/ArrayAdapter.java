package android.widget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tartine: array-backed list adapter, mirroring AOSP
 * {@code android.widget.ArrayAdapter}. Rows inflate the resource and fill its
 * {@code android.R.id.text1} TextView with the item string.
 */
public class ArrayAdapter<T> extends BaseAdapter {

    /** android.R.id.text1. */
    private static final int TEXT_ID = 0x01020014;

    private final Context mContext;
    private final int mResource;
    private final List<T> mObjects;
    private LayoutInflater mInflater;
    private int mDropDownResource;
    private boolean mNotifyOnChange = true;

    public ArrayAdapter(Context context, int resource) {
        this(context, resource, new ArrayList<T>());
    }

    public ArrayAdapter(Context context, int resource, int textViewResourceId) {
        this(context, resource, textViewResourceId, new ArrayList<T>());
    }

    public ArrayAdapter(Context context, int resource, T[] objects) {
        this(context, resource, 0, Arrays.asList(objects));
    }

    public ArrayAdapter(Context context, int resource, int textViewResourceId,
            T[] objects) {
        this(context, resource, textViewResourceId, Arrays.asList(objects));
    }

    public ArrayAdapter(Context context, int resource, List<T> objects) {
        this(context, resource, 0, objects);
    }

    public ArrayAdapter(Context context, int resource, int textViewResourceId,
            List<T> objects) {
        mContext = context;
        mResource = resource;
        mDropDownResource = resource;
        mObjects = objects == null ? new ArrayList<T>() : objects;
        mInflater = LayoutInflater.from(context);
    }

    public Context getContext() {
        return mContext;
    }

    public int getCount() {
        return mObjects.size();
    }

    public T getItem(int position) {
        return mObjects.get(position);
    }

    public int getPosition(T item) {
        return mObjects.indexOf(item);
    }

    public long getItemId(int position) {
        return position;
    }

    public View getView(int position, View convertView, ViewGroup parent) {
        return createView(position, convertView, parent, mResource);
    }

    public View getDropDownView(int position, View convertView,
            ViewGroup parent) {
        return createView(position, convertView, parent, mDropDownResource);
    }

    private View createView(int position, View convertView, ViewGroup parent,
            int resource) {
        View view = convertView;
        if (view == null) {
            view = mInflater.inflate(resource, parent, false);
        }
        TextView text = view instanceof TextView ? (TextView) view
                : view.findViewById(TEXT_ID);
        if (text != null) {
            T item = getItem(position);
            text.setText(item == null ? "" : item.toString());
        }
        return view;
    }

    public void setDropDownViewResource(int resource) {
        mDropDownResource = resource;
    }

    public void add(T object) {
        mObjects.add(object);
        notifyChanged();
    }

    public void addAll(List<T> items) {
        mObjects.addAll(items);
        notifyChanged();
    }

    public void insert(T object, int index) {
        mObjects.add(index, object);
        notifyChanged();
    }

    public void remove(T object) {
        mObjects.remove(object);
        notifyChanged();
    }

    public void clear() {
        mObjects.clear();
        notifyChanged();
    }

    public void setNotifyOnChange(boolean notifyOnChange) {
        mNotifyOnChange = notifyOnChange;
    }

    private void notifyChanged() {
        if (mNotifyOnChange) {
            notifyDataSetChanged();
        }
    }
}
