package android.accounts;

import android.os.Parcel;
import android.os.Parcelable;

    public class Account implements Parcelable {

    public static Parcelable.Creator CREATOR;
    public String name;
    public String type;

    public Account(Parcel arg0) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/accounts/Account;-><init>(Landroid/os/Parcel;)V");
    }

    /** AOSP Account value object: a name and authenticator type. */
    public Account(String arg0, String arg1) {
        name = java.util.Objects.requireNonNull(arg0, "name");
        type = java.util.Objects.requireNonNull(arg1, "type");
    }

    public int describeContents() {
        return 0;
    }

    /** AOSP Account equality is by name and type, not object identity. */
    public boolean equals(Object arg0) {
        return arg0 instanceof Account other
                && name.equals(other.name) && type.equals(other.type);
    }

    public int hashCode() {
        return java.util.Objects.hash(name, type);
    }

    public String toString() {
        return "Account {name=" + name + ", type=" + type + "}";
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/accounts/Account;->writeToParcel(Landroid/os/Parcel;I)V");
    }

        /** Scratch mirror constructor (SkeletonGen). */
        public Account() {
        }
    }
