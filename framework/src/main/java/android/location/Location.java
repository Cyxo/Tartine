package android.location;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.Locale;

/**
 * Tartine: a location fix, mirroring the AOSP data shape apps read. No host
 * positioning backend exists, so instances come from test or caller code.
 */
public class Location implements Parcelable {

    public static final int FORMAT_DEGREES = 0;
    public static final int FORMAT_MINUTES = 1;
    public static final int FORMAT_SECONDS = 2;

    private String mProvider;
    private long mTime;
    private double mLatitude;
    private double mLongitude;
    private boolean mHasAltitude;
    private double mAltitude;
    private boolean mHasSpeed;
    private float mSpeed;
    private boolean mHasBearing;
    private float mBearing;
    private boolean mHasAccuracy;
    private float mAccuracy;
    private Bundle mExtras;

    public Location(String provider) {
        mProvider = provider;
        mTime = System.currentTimeMillis();
    }

    public Location(Location location) {
        if (location != null) {
            mProvider = location.mProvider;
            mTime = location.mTime;
            mLatitude = location.mLatitude;
            mLongitude = location.mLongitude;
            mHasAltitude = location.mHasAltitude;
            mAltitude = location.mAltitude;
            mHasSpeed = location.mHasSpeed;
            mSpeed = location.mSpeed;
            mHasBearing = location.mHasBearing;
            mBearing = location.mBearing;
            mHasAccuracy = location.mHasAccuracy;
            mAccuracy = location.mAccuracy;
            mExtras = location.mExtras;
        }
    }

    public String getProvider() {
        return mProvider;
    }

    public void setProvider(String provider) {
        mProvider = provider;
    }

    public long getTime() {
        return mTime;
    }

    public void setTime(long time) {
        mTime = time;
    }

    public double getLatitude() {
        return mLatitude;
    }

    public void setLatitude(double latitude) {
        mLatitude = latitude;
    }

    public double getLongitude() {
        return mLongitude;
    }

    public void setLongitude(double longitude) {
        mLongitude = longitude;
    }

    public boolean hasAltitude() {
        return mHasAltitude;
    }

    public double getAltitude() {
        return mAltitude;
    }

    public void setAltitude(double altitude) {
        mAltitude = altitude;
        mHasAltitude = true;
    }

    public void removeAltitude() {
        mAltitude = 0.0f;
        mHasAltitude = false;
    }

    public boolean hasSpeed() {
        return mHasSpeed;
    }

    public float getSpeed() {
        return mSpeed;
    }

    public void setSpeed(float speed) {
        mSpeed = speed;
        mHasSpeed = true;
    }

    public void removeSpeed() {
        mSpeed = 0.0f;
        mHasSpeed = false;
    }

    public boolean hasBearing() {
        return mHasBearing;
    }

    public float getBearing() {
        return mBearing;
    }

    public void setBearing(float bearing) {
        mBearing = bearing;
        mHasBearing = true;
    }

    public void removeBearing() {
        mBearing = 0.0f;
        mHasBearing = false;
    }

    public boolean hasAccuracy() {
        return mHasAccuracy;
    }

    public float getAccuracy() {
        return mAccuracy;
    }

    public void setAccuracy(float accuracy) {
        mAccuracy = accuracy;
        mHasAccuracy = true;
    }

    public void removeAccuracy() {
        mAccuracy = 0.0f;
        mHasAccuracy = false;
    }

    public Bundle getExtras() {
        return mExtras;
    }

    public void setExtras(Bundle extras) {
        mExtras = extras;
    }

    public float distanceTo(Location dest) {
        if (dest == null) {
            return 0.0f;
        }
        return Math.abs((float) (mLatitude - dest.mLatitude)
                + (float) (mLongitude - dest.mLongitude));
    }

    public static String convert(double coordinate, int outputType) {
        return String.format(Locale.US, "%.6f", coordinate);
    }

    public static double convert(String coordinate) {
        return Double.parseDouble(coordinate);
    }

    public static void distanceBetween(double startLatitude,
            double startLongitude, double endLatitude, double endLongitude,
            float[] results) {
        if (results != null && results.length > 0) {
            results[0] = 0.0f;
        }
    }

    public void dump(android.util.Printer printer, String prefix) {
    }

    @Override
    public String toString() {
        return "Location[" + mProvider + " " + mLatitude + "," + mLongitude
                + "]";
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
    }
}
