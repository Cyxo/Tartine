package android.net;

import android.os.Parcel;
import android.os.Parcelable;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * AOSP {@code android.net.Uri}: an immutable URI string with lazily parsed
 * components plus the mutable {@link Builder}. Component parsing delegates to
 * {@code java.net.URI} (raw = encoded, plain = decoded), so DSN/HTTP URIs
 * round-trip exactly; the builder re-composes the string the way AOSP does.
 */
public class Uri implements Comparable<Uri>, Parcelable {
    private String uriString;
    private java.net.URI parsed;
    private boolean parseTried;

    /** Parsed components, or null when the string is not RFC 2396 parseable. */
    private java.net.URI parts() {
        if (!parseTried) {
            parseTried = true;
            try {
                parsed = uriString == null ? null : java.net.URI.create(uriString);
            } catch (IllegalArgumentException e) {
                parsed = null; // AOSP is lenient: components answer null
            }
        }
        return parsed;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel arg0, int arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/net/Uri;->writeToParcel(Landroid/os/Parcel;I)V");
    }
    public static Parcelable.Creator CREATOR;
    public static Uri EMPTY;

    /** AOSP Uri.buildUpon: a builder seeded with the encoded components. */
    public Uri.Builder buildUpon() {
        Builder builder = new Builder();
        builder.scheme(getScheme());
        builder.encodedAuthority(getEncodedAuthority());
        builder.encodedPath(getEncodedPath());
        builder.encodedQuery(getEncodedQuery());
        builder.encodedFragment(getEncodedFragment());
        return builder;
    }

    public int compareTo(Uri arg0) {
        return toString().compareTo(arg0.toString());
    }

    /** AOSP Uri.decode: percent-decoding, '+' left alone. */
    public static String decode(String arg0) {
        if (arg0 == null) {
            return null;
        }
        StringBuilder out = new StringBuilder(arg0.length());
        for (int i = 0; i < arg0.length(); i++) {
            char c = arg0.charAt(i);
            if (c == '%' && i + 2 < arg0.length()) {
                int high = Character.digit(arg0.charAt(i + 1), 16);
                int low = Character.digit(arg0.charAt(i + 2), 16);
                if (high >= 0 && low >= 0) {
                    out.append((char) ((high << 4) | low));
                    i += 2;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    public static String encode(String arg0) {
        return encode(arg0, null);
    }

    /** AOSP Uri.encode: unreserved characters plus {@code allowed} survive. */
    public static String encode(String arg0, String allowed) {
        if (arg0 == null) {
            return null;
        }
        StringBuilder out = new StringBuilder(arg0.length());
        for (int i = 0; i < arg0.length(); i++) {
            char c = arg0.charAt(i);
            boolean keep = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z'
                    || c >= '0' && c <= '9' || c == '-' || c == '_'
                    || c == '.' || c == '~' || allowed != null
                    && allowed.indexOf(c) >= 0;
            if (keep) {
                out.append(c);
            } else {
                byte[] bytes = String.valueOf(c).getBytes(
                        java.nio.charset.StandardCharsets.UTF_8);
                for (byte b : bytes) {
                    out.append('%').append(String.format("%02X", b & 0xFF));
                }
            }
        }
        return out.toString();
    }

    /** AOSP Uri.equals: string comparison of the URI. */
    public boolean equals(Object arg0) {
        return arg0 instanceof Uri
                && java.util.Objects.equals(uriString, ((Uri) arg0).uriString);
    }

    /** AOSP Uri.fromFile: a file:// URI for the absolute path. */
    public static Uri fromFile(File arg0) {
        return parse("file://" + arg0.getAbsolutePath().replace('\\', '/'));
    }

    /** AOSP Uri.fromParts: scheme + opaque part + fragment. */
    public static Uri fromParts(String arg0, String arg1, String arg2) {
        return new Builder().scheme(arg0).opaquePart(arg1)
                .encodedFragment(arg2).build();
    }

    public String getAuthority() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getAuthority();
    }

    public boolean getBooleanQueryParameter(String arg0, boolean arg1) {
        String value = getQueryParameter(arg0);
        return value == null ? arg1 : Boolean.parseBoolean(value);
    }

    public String getEncodedAuthority() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawAuthority();
    }

    public String getEncodedFragment() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawFragment();
    }

    public String getEncodedPath() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawPath();
    }

    public String getEncodedQuery() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawQuery();
    }

    public String getEncodedSchemeSpecificPart() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawSchemeSpecificPart();
    }

    public String getEncodedUserInfo() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getRawUserInfo();
    }

    public String getFragment() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getFragment();
    }

    public String getHost() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getHost();
    }

    /** AOSP Uri.getLastPathSegment: the text after the final '/'. */
    public String getLastPathSegment() {
        String path = getEncodedPath();
        if (path == null) {
            return null;
        }
        int slash = path.lastIndexOf('/');
        return decode(path.substring(slash + 1));
    }

    public String getPath() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getPath();
    }

    /** AOSP Uri.getPathSegments: decoded segments, no empty leading one. */
    public List<String> getPathSegments() {
        List<String> segments = new ArrayList<>();
        String path = getEncodedPath();
        if (path == null) {
            return segments;
        }
        for (String segment : path.split("/")) {
            if (!segment.isEmpty()) {
                segments.add(decode(segment));
            }
        }
        return segments;
    }

    public int getPort() {
        java.net.URI parts = parts();
        return parts == null ? -1 : parts.getPort();
    }

    public String getQuery() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getQuery();
    }

    /** AOSP Uri.getQueryParameter: the first decoded value, else null. */
    public String getQueryParameter(String arg0) {
        List<String> values = getQueryParameters(arg0);
        return values.isEmpty() ? null : values.get(0);
    }

    /** AOSP Uri.getQueryParameterNames: decoded names, in order. */
    public Set<String> getQueryParameterNames() {
        Set<String> names = new LinkedHashSet<>();
        String query = getEncodedQuery();
        if (query == null) {
            return names;
        }
        for (String pair : query.split("&")) {
            int equals = pair.indexOf('=');
            names.add(decode(equals < 0 ? pair : pair.substring(0, equals)));
        }
        return names;
    }

    /** AOSP Uri.getQueryParameters: every decoded value for the name. */
    public List<String> getQueryParameters(String arg0) {
        List<String> values = new ArrayList<>();
        String query = getEncodedQuery();
        if (query == null || arg0 == null) {
            return values;
        }
        for (String pair : query.split("&")) {
            int equals = pair.indexOf('=');
            String name = decode(equals < 0 ? pair : pair.substring(0, equals));
            if (arg0.equals(name)) {
                values.add(equals < 0 ? null : decode(pair.substring(equals + 1)));
            }
        }
        return values;
    }

    /**
     * AOSP Uri.getScheme: the part before the first ':' when it is a valid
     * RFC 2396 scheme, else null (relative or opaque-without-scheme URIs).
     */
    public String getScheme() {
        if (uriString == null) {
            return null;
        }
        int colon = uriString.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        for (int i = 0; i < colon; i++) {
            char c = uriString.charAt(i);
            boolean letter = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
            boolean later = c >= '0' && c <= '9'
                    || c == '+' || c == '-' || c == '.';
            if (!letter && (i == 0 || !later)) {
                return null;
            }
        }
        return uriString.substring(0, colon);
    }

    public String getSchemeSpecificPart() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getSchemeSpecificPart();
    }

    public String getUserInfo() {
        java.net.URI parts = parts();
        return parts == null ? null : parts.getUserInfo();
    }

    /** AOSP Uri.hashCode: the URI string's hash. */
    public int hashCode() {
        return uriString == null ? 0 : uriString.hashCode();
    }

    public boolean isAbsolute() {
        return getScheme() != null;
    }

    public boolean isHierarchical() {
        return !isOpaque();
    }

    public boolean isOpaque() {
        java.net.URI parts = parts();
        return parts != null && parts.isOpaque();
    }

    public boolean isRelative() {
        return !isAbsolute();
    }

    /** AOSP Uri.normalizeScheme: lower-cases only the scheme. */
    public Uri normalizeScheme() {
        String scheme = getScheme();
        if (scheme == null) {
            return this;
        }
        return parse(scheme.toLowerCase(java.util.Locale.ROOT)
                + uriString.substring(scheme.length()));
    }

    public static Uri parse(String arg0) {
        Uri u = new Uri();
        u.uriString = arg0;
        return u;
    }

    public String toString() {
        return (uriString == null) ? "" : uriString;
    }

    /** AOSP Uri.withAppendedPath: append one encoded path segment. */
    public static Uri withAppendedPath(Uri arg0, String arg1) {
        return arg0.buildUpon().appendEncodedPath(arg1).build();
    }

    public static void writeToParcel(Parcel arg0, Uri arg1) {
        throw new UnsupportedOperationException("Tartine: not implemented: Landroid/net/Uri;->writeToParcel(Landroid/os/Parcel;Landroid/net/Uri;)V");
    }

    /** AOSP Uri.Builder: mutable URI components, re-composed on build. */
    public static class Builder {
        private String mScheme;
        private String mAuthority;
        private String mPath;
        private String mQuery;
        private String mFragment;
        private String mOpaquePart;

        public Builder() {
        }

        public Uri.Builder appendEncodedPath(String arg0) {
            if (arg0 == null) {
                return this;
            }
            String current = mPath == null ? "" : mPath;
            if (!current.isEmpty() && !current.endsWith("/")
                    && !arg0.startsWith("/")) {
                current += "/";
            }
            mPath = current + arg0;
            return this;
        }

        public Uri.Builder appendPath(String arg0) {
            return appendEncodedPath(encode(arg0));
        }

        public Uri.Builder appendQueryParameter(String arg0, String arg1) {
            String pair = encode(arg0) + "=" + encode(arg1);
            mQuery = mQuery == null || mQuery.isEmpty()
                    ? pair : mQuery + "&" + pair;
            return this;
        }

        public Uri.Builder authority(String arg0) {
            mAuthority = arg0;
            return this;
        }

        /** AOSP Builder.build: an immutable Uri for the composed string. */
        public Uri build() {
            return Uri.parse(toString());
        }

        public Uri.Builder clearQuery() {
            mQuery = null;
            return this;
        }

        public Uri.Builder encodedAuthority(String arg0) {
            mAuthority = arg0;
            return this;
        }

        public Uri.Builder encodedFragment(String arg0) {
            mFragment = arg0;
            return this;
        }

        public Uri.Builder encodedOpaquePart(String arg0) {
            mOpaquePart = arg0;
            return this;
        }

        public Uri.Builder encodedPath(String arg0) {
            mPath = arg0;
            return this;
        }

        public Uri.Builder encodedQuery(String arg0) {
            mQuery = arg0;
            return this;
        }

        public Uri.Builder fragment(String arg0) {
            mFragment = arg0;
            return this;
        }

        public Uri.Builder opaquePart(String arg0) {
            mOpaquePart = arg0;
            return this;
        }

        public Uri.Builder path(String arg0) {
            mPath = arg0;
            return this;
        }

        public Uri.Builder query(String arg0) {
            mQuery = arg0;
            return this;
        }

        public Uri.Builder scheme(String arg0) {
            mScheme = arg0;
            return this;
        }

        /** AOSP Builder.toString: scheme://authority/path?query#fragment. */
        public String toString() {
            StringBuilder out = new StringBuilder();
            if (mScheme != null) {
                out.append(mScheme).append(':');
            }
            if (mOpaquePart != null) {
                out.append(mOpaquePart);
            } else {
                if (mAuthority != null) {
                    out.append("//").append(mAuthority);
                }
                if (mPath != null) {
                    out.append(mPath);
                }
                if (mQuery != null) {
                    out.append('?').append(mQuery);
                }
            }
            if (mFragment != null) {
                out.append('#').append(mFragment);
            }
            return out.toString();
        }
    }
}
