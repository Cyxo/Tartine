package tartine.tx;

/**
 * Semver of the DEX-to-JVM translator (ADR-0008), tracked independently of
 * the Tartine module versions: a translator change bumps this version even
 * when it only rides along in a main-module patch (AGENTS.md "Versioning").
 *
 * <p>Query it from code/tooling through {@link #version()}; the individual
 * components stay public so a report can print {@code MAJOR.MINOR.PATCH}
 * without parsing the string.
 */
public final class TranslatorVersion {

    /** Compatibility breaks. Only the maintainer moves this. */
    public static final int MAJOR = 0;
    /** New translator behavior or a significant emission change. */
    public static final int MINOR = 5;
    /** Fixes that do not change the translator's contract. */
    public static final int PATCH = 20;

    /** The semver string, {@code MAJOR.MINOR.PATCH}. */
    public static final String VERSION = MAJOR + "." + MINOR + "." + PATCH;

    private TranslatorVersion() {
    }

    /** The translator semver, for logs, probes and tooling. */
    public static String version() {
        return VERSION;
    }
}
