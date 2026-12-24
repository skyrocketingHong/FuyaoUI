package ing.fuyaoskyrocket.packaging

import groovy.xml.XmlNodePrinter
import groovy.xml.XmlParser
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*

/** Build the Beta overlay from the same launcher and splash artwork as Release. */
@CacheableTask
abstract class BetaIconResources extends DefaultTask {
    @InputFiles @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getArtwork()
    @Input abstract Property<Float> getCenterY()
    @OutputDirectory abstract DirectoryProperty getOutputDir()

    private static final String ANDROID = 'http://schemas.android.com/apk/res/android'
    // The inner 66 dp circle remains safe even on a circular launcher mask.
    private static final String PLATE = 'M59.55,71.8 H71.95 A4.2,4.2 0 0,1 71.95,80.2 H59.55 A4.2,4.2 0 0,1 59.55,71.8 Z'
    private static final String CLEARANCE = 'M59.55,70.7 H71.95 A5.3,5.3 0 0,1 71.95,81.3 H59.55 A5.3,5.3 0 0,1 59.55,70.7 Z'
    // Outlined letters need no font at boot. The counters are cut with even-odd fill.
    private static final String LETTERS =
        'M57.8,73.78H59.93Q61.42,73.78 61.42,74.96Q61.42,75.63 60.78,75.89Q61.6,76.15 61.6,77.0Q61.6,78.22 60.0,78.22H57.8Z ' +
        'M58.86,74.67H59.86Q60.35,74.67 60.35,75.11Q60.35,75.56 59.86,75.56H58.86Z ' +
        'M58.86,76.41H59.93Q60.5,76.41 60.5,76.87Q60.5,77.33 59.93,77.33H58.86Z ' +
        'M62.13,73.78H65.39V74.74H63.19V75.52H65.15V76.44H63.19V77.26H65.47V78.22H62.13Z ' +
        'M65.79,73.78H69.55V74.78H68.2V78.22H67.13V74.78H65.79Z ' +
        'M69.16,78.22L70.83,73.78H72.03L73.7,78.22H72.53L72.25,77.37H70.61L70.33,78.22Z ' +
        'M70.91,76.46H71.95L71.43,74.89Z'

    private static Node badge(Node vector, float y) {
        vector.appendNode('group', ['android:translateY':y - 76, 'android:pivotX':65.75, 'android:pivotY':76])
    }

    private static void addBadge(Node vector, float y, boolean animated) {
        def mount = badge(vector, y)
        def face = mount.appendNode('group', ['android:pivotX':65.75, 'android:pivotY':76])
        face.appendNode('group', ['android:translateY':0.7]).appendNode('path',
            ['android:pathData':PLATE, 'android:fillColor':'#330B1015'])
        face.appendNode('path', ['android:pathData':PLATE, 'android:fillColor':'#242931',
            'android:strokeColor':'#CBFFFFFF', 'android:strokeWidth':0.48])
        def letters = face.appendNode('path', ['android:pathData':LETTERS, 'android:fillColor':'#FAFBFD',
            'android:fillType':'evenOdd'])
        if (animated) {
            face.attributes()['android:name'] = 'betaPlate'
            letters.attributes()['android:name'] = 'betaLetters'
        }
    }

    private static void themedBadge(Node vector, float y) {
        // Cut a clear channel in the alpha mask, then draw the lettering in negative space.
        def original = vector.children().toList()
        vector.children().clear()
        def frame = badge(vector, y)
        def cropped = frame.appendNode('group')
        cropped.appendNode('clip-path', ['android:pathData':'M0,-5 H108 V113 H0 Z ' + CLEARANCE,
            'android:fillType':'evenOdd'])
        def artwork = cropped.appendNode('group', ['android:translateY':76 - y])
        original.each { artwork.append(it) }
        frame.appendNode('path', ['android:pathData':PLATE + ' ' + LETTERS,
            'android:fillColor':'#FFFFFFFF', 'android:fillType':'evenOdd'])
    }

    private static void track(Node avd, String name, String property, int start, int duration) {
        def target = avd.appendNode('target', ['android:name':name])
        def attr = target.appendNode('aapt:attr', [name:'android:animation'])
        // A static renderer sees the complete badge. Animated windows hold the first
        // keyframe through the delay instead of flashing the final frame on entry.
        def animator = attr.appendNode('objectAnimator', ['android:duration':start + duration,
            'android:interpolator':'@android:anim/linear_interpolator'])
        def values = animator.appendNode('propertyValuesHolder',
            ['android:propertyName':property, 'android:valueType':'floatType'])
        values.appendNode('keyframe', ['android:fraction':0, 'android:value':0])
        values.appendNode('keyframe', ['android:fraction':start / (float)(start + duration), 'android:value':0])
        values.appendNode('keyframe', ['android:fraction':1, 'android:value':1,
            'android:interpolator':'@android:interpolator/fast_out_slow_in'])
    }

    private static void write(File root, String path, Node node) {
        def file = new File(root, path)
        file.parentFile.mkdirs()
        file.withPrintWriter('UTF-8') { writer -> new XmlNodePrinter(writer).print(node) }
    }

    @TaskAction void generate() {
        render(outputDir.get().asFile, artwork.files, centerY.get())
    }

    private static void render(File root, Set<File> files, float y) {
        root.deleteDir()
        root.mkdirs()
        def parser = new XmlParser(false, false)
        def drawables = files.findAll { it.parentFile.name == 'drawable' }.collectEntries { [(it.name):it] }
        def icons = files.findAll { it.parentFile.name.startsWith('mipmap-anydpi') }
        if (icons) {
            def badge = new Node(null, 'vector', ['xmlns:android':ANDROID, 'android:width':'108dp',
                'android:height':'108dp', 'android:viewportWidth':108, 'android:viewportHeight':108])
            addBadge(badge, y, false)
            write(root, 'drawable/fuyao_beta_badge.xml', badge)
        }
        icons.each { file ->
            def icon = parser.parse(file)
            def front = icon.foreground[0]
            def ref = front.attributes().remove('android:drawable')
            if (!ref) throw new GradleException("Expected a launcher foreground reference in ${file.name}")
            def layers = front.appendNode('layer-list')
            layers.appendNode('item', ['android:drawable':ref])
            layers.appendNode('item', ['android:drawable':'@drawable/fuyao_beta_badge'])
            write(root, file.parentFile.name + '/' + file.name, icon)
        }
        drawables.findAll { name, file -> name.endsWith('_monochrome.xml') }.each { name, file ->
            def vector = parser.parse(file)
            themedBadge(vector, y)
            write(root, 'drawable/' + name, vector)
        }
        drawables.findAll { name, file -> name.startsWith('avd_splash_') }.each { name, file ->
            def avd = parser.parse(file)
            def source = avd.attributes()['android:drawable'].tokenize('/').last()
            def vector = parser.parse(drawables[source + '.xml'])
            def scale = Float.parseFloat(vector.attributes()['android:viewportWidth']) / 108f
            def overlay = vector.appendNode('group', ['android:scaleX':scale, 'android:scaleY':scale])
            addBadge(overlay, y, true)
            write(root, 'drawable/' + source + '_beta_art.xml', vector)
            avd.attributes()['xmlns:aapt'] = 'http://schemas.android.com/aapt'
            avd.attributes()['android:drawable'] = '@drawable/' + source + '_beta_art'
            track(avd, 'betaPlate', 'scaleX', 365, 260)
            track(avd, 'betaLetters', 'fillAlpha', 530, 174)
            write(root, 'drawable/' + name, avd)
        }
    }
}
