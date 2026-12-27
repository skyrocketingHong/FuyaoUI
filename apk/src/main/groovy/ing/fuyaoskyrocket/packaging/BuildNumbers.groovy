package ing.fuyaoskyrocket.packaging

import org.gradle.api.GradleException

/** One confirmed baseline per release cycle. A leading digit alone never identifies a channel. */
final class BuildNumbers {
    private static final String NUM = /(?:0|[1-9][0-9]*)/
    private static final String PRE = /(?:${NUM}|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*)/
    private static final String META = /[0-9a-zA-Z-]+/
    private static final def VERSION = ~/(${NUM})\.(${NUM})\.(${NUM})(?:-${PRE}(?:\.${PRE})*)?(?:\+${META}(?:\.${META})*)?/

    final int counter
    final int serial
    final boolean promoted
    final boolean resetSerial
    final int codeBase
    final String train
    final String releaseTrain

    static String display(String version) {
        if (!(version ==~ VERSION)) throw new GradleException("Invalid SemVer: $version")
        if (version.contains('-') || version.contains('+')) return version
        return version.replaceFirst(/(\.0){1,2}$/, '')
    }

    // Derive the production train from the target minor, even after a stale migration.
    static String lettersFor(BigInteger minor) {
        StringBuilder result = new StringBuilder()
        BigInteger index = minor + 1
        while (index > 0) {
            def (quotient, digit) = (index - 1).divideAndRemainder(BigInteger.valueOf(26))
            result.append((char) (65 + digit.intValue()))
            index = quotient
        }
        return result.reverse().toString()
    }

    BuildNumbers(String version, String baseline) {
        def values = new Properties()
        values.load(new StringReader(baseline))
        def last = (values.getProperty('LAST_VERSION', '') =~ VERSION)
        def target = (version =~ VERSION)
        def build = (values.getProperty('LAST_BUILD', '') =~ /([1-9][0-9]*)([A-Z]+)([1-9][0-9]*)/)
        if (!last.matches() || !target.matches() || !build.matches()) {
            throw new GradleException('Invalid product version or build baseline')
        }
        counter = Integer.parseInt(values.getProperty('LAST_COUNTER'))
        int previous = Integer.parseInt(values.getProperty('LAST_CODE'))
        serial = Integer.parseInt(build.group(3))
        if (counter < 0 || previous < 1 || previous > 2100000000 || serial > 9999 || previous % 100000 != serial) {
            throw new GradleException('Invalid Android build baseline')
        }
        // Reserve a fresh range for each release. The two package IDs do not share an upgrade path.
        codeBase = (previous.intdiv(100000) + 1) * 100000
        train = build.group(1) + build.group(2)
        def before = (1..3).collect { last.group(it).toBigInteger() }
        def after = (1..3).collect { target.group(it).toBigInteger() }
        promoted = before != after
        resetSerial = after[0] != before[0] || after[1] != before[1]
        def changed = (0..2).find { before[it] != after[it] }
        if ((promoted && after[changed] < before[changed]) ||
            (after[0] != before[0] && (after[1] || after[2])) ||
            (after[1] != before[1] && after[2])) {
            throw new GradleException('Product version regressed or lower fields were not reset')
        }
        if (after[0] != before[0]) {
            releaseTrain = (build.group(1).toBigInteger() + 1).toString() + 'A'
        } else if (promoted) {
            String letters = lettersFor(after[1])
            String recorded = build.group(2)
            if (letters.size() < recorded.size() || (letters.size() == recorded.size() && letters < recorded)) {
                throw new GradleException('Release train would regress. Verify the recorded baseline.')
            }
            releaseTrain = build.group(1) + letters
        } else {
            releaseTrain = train
        }
    }

    String digits(int n, boolean beta) {
        if (n < serial || n > 9999) throw new GradleException('Beta sequence outside 1..9999')
        if (beta) return '9' + n
        // An unpromoted local release is a rehearsal, not a new product version.
        if (!promoted) return (n + 1).toString()
        return (resetSerial ? n - serial + 1 : Math.max(serial + 1, n)).toString()
    }

    int code(int n, boolean beta) {
        int result = codeBase + (promoted && !beta ? 100000 : 0) + Integer.parseInt(digits(n, beta))
        if (result > 2100000000) throw new GradleException('APK version code exceeds the Android limit')
        return result
    }
}
