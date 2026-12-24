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
    final int codeBase
    final String train
    final String releaseTrain

    static String display(String version) {
        if (!(version ==~ VERSION)) throw new GradleException("Invalid SemVer: $version")
        if (version.contains('-') || version.contains('+')) return version
        return version.replaceFirst(/(\.0){1,2}$/, '')
    }

    private static String nextLetters(String letters) {
        int i = letters.size() - 1
        while (i >= 0 && letters[i] == 'Z') i--
        if (i < 0) return 'A' * (letters.size() + 1)
        return letters.substring(0, i) + letters[i].next() + 'A' * (letters.size() - 1 - i)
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
        if (counter < 0 || previous < 1 || previous > 2100000000 || serial > 9999) {
            throw new GradleException('Invalid Android build baseline')
        }
        // Reserve a fresh range for each release. The two package IDs do not share an upgrade path.
        codeBase = (previous.intdiv(100000) + 1) * 100000
        train = build.group(1) + build.group(2)
        def before = (1..3).collect { last.group(it).toBigInteger() }
        def after = (1..3).collect { target.group(it).toBigInteger() }
        promoted = before != after
        def changed = (0..2).find { before[it] != after[it] }
        if ((promoted && after[changed] < before[changed]) ||
            (after[0] != before[0] && (after[1] || after[2])) ||
            (after[1] != before[1] && after[2])) {
            throw new GradleException('Product version regressed or lower fields were not reset')
        }
        if (after[0] != before[0]) {
            releaseTrain = (build.group(1).toBigInteger() + 1).toString() + 'A'
        } else if (after[1] != before[1]) {
            releaseTrain = build.group(1) + nextLetters(build.group(2))
        } else {
            releaseTrain = train
        }
    }

    String digits(int n, boolean beta) {
        if (n < serial || n > 9999) throw new GradleException('Beta sequence outside 1..9999')
        if (beta) return '9' + n
        // An unpromoted local release is a rehearsal, not a new product version.
        if (!promoted) return (n + 1).toString()
        return (train == releaseTrain ? Math.max(serial + 1, n) : n - serial + 1).toString()
    }

    int code(int n, boolean beta) {
        int result = codeBase + (promoted && !beta ? 100000 : 0) + Integer.parseInt(digits(n, beta))
        if (result > 2100000000) throw new GradleException('APK version code exceeds the Android limit')
        return result
    }
}
