package android.location;

/**
 * Tartine: provider selection preferences, mirroring AOSP's deprecated
 * {@code android.location.Criteria}. The desktop has no positioning backend;
 * the values are recorded and ignored by the host.
 */
public class Criteria {

    public static final int NO_REQUIREMENT = 0;
    public static final int POWER_LOW = 1;
    public static final int POWER_MEDIUM = 2;
    public static final int POWER_HIGH = 3;
    public static final int ACCURACY_FINE = 1;
    public static final int ACCURACY_COARSE = 2;

    private int mHorizontalAccuracy;
    private int mVerticalAccuracy;
    private int mSpeedAccuracy;
    private int mBearingAccuracy;
    private int mPowerRequirement;
    private boolean mAltitudeRequired;
    private boolean mBearingRequired;
    private boolean mSpeedRequired;
    private boolean mCostAllowed;

    public Criteria() {
    }

    public Criteria(Criteria criteria) {
        if (criteria != null) {
            mHorizontalAccuracy = criteria.mHorizontalAccuracy;
            mVerticalAccuracy = criteria.mVerticalAccuracy;
            mSpeedAccuracy = criteria.mSpeedAccuracy;
            mBearingAccuracy = criteria.mBearingAccuracy;
            mPowerRequirement = criteria.mPowerRequirement;
            mAltitudeRequired = criteria.mAltitudeRequired;
            mBearingRequired = criteria.mBearingRequired;
            mSpeedRequired = criteria.mSpeedRequired;
            mCostAllowed = criteria.mCostAllowed;
        }
    }

    public int getAccuracy() {
        return mHorizontalAccuracy;
    }

    public void setAccuracy(int accuracy) {
        mHorizontalAccuracy = accuracy;
    }

    public int getVerticalAccuracy() {
        return mVerticalAccuracy;
    }

    public void setVerticalAccuracy(int accuracy) {
        mVerticalAccuracy = accuracy;
    }

    public int getSpeedAccuracy() {
        return mSpeedAccuracy;
    }

    public void setSpeedAccuracy(int accuracy) {
        mSpeedAccuracy = accuracy;
    }

    public int getBearingAccuracy() {
        return mBearingAccuracy;
    }

    public void setBearingAccuracy(int accuracy) {
        mBearingAccuracy = accuracy;
    }

    public int getPowerRequirement() {
        return mPowerRequirement;
    }

    public void setPowerRequirement(int powerRequirement) {
        mPowerRequirement = powerRequirement;
    }

    public boolean isAltitudeRequired() {
        return mAltitudeRequired;
    }

    public void setAltitudeRequired(boolean altitudeRequired) {
        mAltitudeRequired = altitudeRequired;
    }

    public boolean isBearingRequired() {
        return mBearingRequired;
    }

    public void setBearingRequired(boolean bearingRequired) {
        mBearingRequired = bearingRequired;
    }

    public boolean isSpeedRequired() {
        return mSpeedRequired;
    }

    public void setSpeedRequired(boolean speedRequired) {
        mSpeedRequired = speedRequired;
    }

    public boolean isCostAllowed() {
        return mCostAllowed;
    }

    public void setCostAllowed(boolean costAllowed) {
        mCostAllowed = costAllowed;
    }
}
