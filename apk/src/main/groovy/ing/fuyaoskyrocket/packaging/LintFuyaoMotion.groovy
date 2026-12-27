package ing.fuyaoskyrocket.packaging

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.tasks.*
import org.gradle.work.DisableCachingByDefault

/** Check application call sites, including qualified calls and Kotlin import aliases.
 * Native splash vectors are app assets. Conditional BackHandlers own business state. */
@DisableCachingByDefault(because = 'Source policy check with no generated output')
abstract class LintFuyaoMotion extends DefaultTask {
    @InputFiles @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getSources()

    private static final def NON_CODE = ~/(?s)\/\*.*?\*\/|\/\/[^\r\n]*|""".*?"""|"(?:[^"\\]++|\\.)*+"|'(?:[^'\\]++|\\.)*+'/
    private static final def IMPORT = ~/(?m)^\s*import\s+([\w.]+)\.(\w+|\*)(?:\s+as\s+(\w+))?/
    private static final def CALL = ~/\b(\w+)(?=\s*(?:<[^<>\n]+>)?\s*[({])/
    private static final def MOTION = ~/AnimatedContent|AnimatedVisibility|Crossfade|SharedTransitionLayout|SharedTransitionScope|sharedBounds|sharedElement|animateBounds|animateContentSize|animate\w+AsState|animateItem|animateScrollToPage|Animatable|SeekableTransitionState|rememberInfiniteTransition|updateTransition|tween|spring|keyframes|infiniteRepeatable|fadeIn|fadeOut|slide(?:In|Out)\w*|scaleIn|scaleOut|expandVertically|shrinkVertically|BoundsTransform|ContentTransform/
    private static final def NAVIGATION = ~/NavHost|PredictiveBackHandler|setCustomAnimations|overridePendingTransition|overrideActivityTransition|rememberSeekableTransitionState/
    private static final def PROPERTY = ~/\b(?:ValueAnimator|ObjectAnimator|AnimatorInflater|AnimationUtils)\s*\.\s*(?:of\w+|loadAnimator|loadAnimation)\s*\(|\.\s*animate\s*\(\s*\)\s*\?*\.\s*(?:alpha|rotation\w*|translation\w*|scale\w*|setDuration)\s*\(|\bOnBackAnimationCallback\b|\b(?:Fuyao)?BackHandler\s*(?:\(\s*(?:(?:enabled\s*=\s*)?true\s*)?\)|\{)/

    static List<String> violations(String text) {
        // Keep offsets, including line breaks, for the diagnostic.
        String code = text.replaceAll(NON_CODE) { String match -> match.replaceAll(/[^\n]/, ' ') }
        Map aliases = [:]
        boolean composeNavigation = false
        def imports = IMPORT.matcher(code)
        while (imports.find()) {
            aliases[imports.group(3) ?: imports.group(2)] = imports.group(2)
            if (imports.group(1) == 'androidx.navigation.compose' && imports.group(2) in ['composable', '*']) {
                composeNavigation = true
            }
        }
        List<String> errors = []
        def calls = CALL.matcher(code)
        while (calls.find()) {
            String name = aliases.getOrDefault(calls.group(1), calls.group(1))
            if (name ==~ MOTION || name ==~ NAVIGATION ||
                    (name == 'composable' && (composeNavigation || code.contains('androidx.navigation.compose.composable')))) {
                errors.add("${code.substring(0, calls.start()).count('\n') + 1} (${name})".toString())
            }
        }
        def property = PROPERTY.matcher(code)
        while (property.find()) {
            errors.add("${code.substring(0, property.start()).count('\n') + 1} (independent animation or back handling)".toString())
        }
        return errors
    }

    @TaskAction
    void verify() {
        List<String> errors = []
        for (File source : sources.files) {
            if (source.name.endsWith('.xml')) {
                if (!source.name.startsWith('splash_')) errors.add(source.name + ' (animation resource)')
            } else {
                for (String error : violations(source.getText('UTF-8'))) errors.add(source.name + ':' + error)
            }
        }
        if (errors) throw new GradleException('Use FuyaoNavHost, fuyaoPage and shared FuyaoUI motion. ' +
            'Keep draft and selection guards conditional.\n' + errors.sort().join('\n'))
    }
}
