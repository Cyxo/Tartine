package android.content;

import android.os.Bundle;
import android.os.IBinder;

/**
 * Broadcast receiver with the AOSP pending-result state. Tartine delivers no
 * system broadcasts, but apps construct receivers (usually anonymous
 * subclasses) to register them, so construction and the local result state
 * must behave exactly like the platform.
 */
public class BroadcastReceiver {

    private PendingResult mPendingResult;
    private boolean mDebugUnregister;
    private boolean mOrderedHint;
    private boolean mInitialStickyBroadcast;

    public BroadcastReceiver() {
    }

    public final void abortBroadcast() {
        if (mPendingResult != null) {
            mPendingResult.mAbortBroadcast = true;
        }
    }

    public final void clearAbortBroadcast() {
        if (mPendingResult != null) {
            mPendingResult.mAbortBroadcast = false;
        }
    }

    public final boolean getAbortBroadcast() {
        return mPendingResult != null && mPendingResult.mAbortBroadcast;
    }

    public final boolean getDebugUnregister() {
        return mDebugUnregister;
    }

    public final int getResultCode() {
        return mPendingResult != null ? mPendingResult.mResultCode : 0;
    }

    public final String getResultData() {
        return mPendingResult != null ? mPendingResult.mResultData : null;
    }

    public final Bundle getResultExtras(boolean makeMap) {
        if (mPendingResult == null) {
            return null;
        }
        if (mPendingResult.mResultExtras == null && makeMap) {
            mPendingResult.mResultExtras = new Bundle();
        }
        return mPendingResult.mResultExtras;
    }

    public String getSentFromPackage() {
        return mPendingResult != null ? mPendingResult.mSentFromPackage : null;
    }

    public int getSentFromUid() {
        return mPendingResult != null ? mPendingResult.mSentFromUid : 0;
    }

    public final BroadcastReceiver.PendingResult goAsync() {
        PendingResult res = mPendingResult;
        mPendingResult = null;
        return res;
    }

    public final boolean isInitialStickyBroadcast() {
        return mInitialStickyBroadcast;
    }

    public final boolean isOrderedBroadcast() {
        return mOrderedHint
                || (mPendingResult != null && mPendingResult.mOrderedHint);
    }

    public void onReceive(Context arg0, Intent arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/content/BroadcastReceiver;->onReceive(Landroid/content/Context;Landroid/content/Intent;)V");
    }

    /** No ActivityManager service exists on the host, so no service is bound. */
    public IBinder peekService(Context arg0, Intent arg1) {
        return null;
    }

    public final void setDebugUnregister(boolean arg0) {
        mDebugUnregister = arg0;
    }

    /** AOSP BroadcastReceiver.setPendingResult (framework-internal). */
    final void setPendingResult(PendingResult result) {
        mPendingResult = result;
    }

    public final void setOrderedHint(boolean arg0) {
        mOrderedHint = arg0;
    }

    public final void setResult(int arg0, String arg1, Bundle arg2) {
        if (mPendingResult != null) {
            mPendingResult.mResultCode = arg0;
            mPendingResult.mResultData = arg1;
            mPendingResult.mResultExtras = arg2;
        }
    }

    public final void setResultCode(int arg0) {
        if (mPendingResult != null) {
            mPendingResult.mResultCode = arg0;
        }
    }

    public final void setResultData(String arg0) {
        if (mPendingResult != null) {
            mPendingResult.mResultData = arg0;
        }
    }

    public final void setResultExtras(Bundle arg0) {
        if (mPendingResult != null) {
            mPendingResult.mResultExtras = arg0;
        }
    }

    /** Mutable ordered-broadcast result, shared with the receiver. */
    public static class PendingResult {
        int mResultCode;
        String mResultData;
        Bundle mResultExtras;
        boolean mAbortBroadcast;
        boolean mOrderedHint;
        String mSentFromPackage;
        int mSentFromUid;

        public final void abortBroadcast() {
            mAbortBroadcast = true;
        }

        public final void clearAbortBroadcast() {
            mAbortBroadcast = false;
        }

        public final void finish() {
        }

        public final boolean getAbortBroadcast() {
            return mAbortBroadcast;
        }

        public final int getResultCode() {
            return mResultCode;
        }

        public final String getResultData() {
            return mResultData;
        }

        public final Bundle getResultExtras(boolean makeMap) {
            if (mResultExtras == null && makeMap) {
                mResultExtras = new Bundle();
            }
            return mResultExtras;
        }

        public final void setResult(int arg0, String arg1, Bundle arg2) {
            mResultCode = arg0;
            mResultData = arg1;
            mResultExtras = arg2;
        }

        public final void setResultCode(int arg0) {
            mResultCode = arg0;
        }

        public final void setResultData(String arg0) {
            mResultData = arg0;
        }

        public final void setResultExtras(Bundle arg0) {
            mResultExtras = arg0;
        }
    }
}
