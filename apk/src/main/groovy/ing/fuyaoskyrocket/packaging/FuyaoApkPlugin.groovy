package ing.fuyaoskyrocket.packaging

import org.gradle.api.*
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.gradle.work.DisableCachingByDefault

/** All outputs of one invocation share one reservation. No reservation during sync or help. */
@DisableCachingByDefault(because = 'A build number must never be reused')
abstract class ReserveBuildNumber extends DefaultTask {
    // Only the persistent counter is shared with other Gradle processes. The
    // receipt on disk is diagnostic and can be overwritten by a concurrent build.
    @Internal int allocated
    @Internal abstract RegularFileProperty getCounterFile()
    @OutputFile abstract RegularFileProperty getReceiptFile()
    @Input abstract Property<Integer> getOffset()
    @Input abstract Property<Integer> getFloor()

    ReserveBuildNumber() { outputs.upToDateWhen { false } }

    @TaskAction
    void reserve() {
        int baseline = offset.get()
        int minimum = floor.get()
        if (baseline < 0 || minimum < 0) throw new GradleException('Invalid build baseline')
        int sequence
        new RandomAccessFile(counterFile.get().asFile, 'rw').withCloseable { counter ->
            counter.channel.lock().withCloseable {
                if (counter.length() > 16) throw new GradleException('Invalid build counter')
                int previous = counter.length() == 0 ? baseline : Integer.parseInt(counter.readLine().trim())
                if (previous < baseline) throw new GradleException('Build counter precedes the train baseline')
                sequence = Math.max(Math.addExact(previous - baseline, 1), minimum)
                int next = Math.addExact(baseline, sequence)
                counter.seek(0)
                counter.writeBytes(next.toString() + '\n')
                counter.setLength(counter.filePointer)
                counter.getFD().sync()
            }
        }
        allocated = sequence
        def receipt = receiptFile.get().asFile
        receipt.parentFile.mkdirs()
        receipt.text = sequence.toString()
        logger.lifecycle("Reserved APK build sequence $sequence")
    }
}

/** Scan source text rather than compiled resources, so review points at the offending line. */
@DisableCachingByDefault(because = 'Fast source check without generated output')
abstract class LintFuyaoCopy extends DefaultTask {
    @InputFiles @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getSources()

    @TaskAction
    void verify() {
        def separator = ~/(?i)\x{b7}|\\u+00b7|&#(?:0*183|x0*b7);|&middot;/
        def errors = []
        sources.files.each { file ->
            file.eachLine('UTF-8') { line, number ->
                if (separator.matcher(line).find()) {
                    errors.add("${file.name}:$number")
                }
            }
        }
        if (errors) {
            throw new GradleException("U+00B7 is not allowed in UI copy. Use a sentence, a qualifier in parentheses or separate rows.\n" +
                errors.sort().join('\n'))
        }
    }
}

/** One resource set per application build, shared by its variants and ABI splits. */
@DisableCachingByDefault(because = 'The timestamp belongs to this invocation')
abstract class WriteFuyaoBuildInfo extends DefaultTask {
    @Input abstract Property<String> getMarketingVersion()
    @Input abstract Property<String> getRevision()
    @Input @Optional abstract Property<String> getTimestamp()
    @OutputDirectory abstract DirectoryProperty getOutputDir()

    WriteFuyaoBuildInfo() { outputs.upToDateWhen { false } }

    @TaskAction
    void writeInfo() {
        def version = marketingVersion.get()
        def hash = revision.get()
        def time = timestamp.getOrElse(System.currentTimeMillis().toString())
        if (!(version ==~ /[0-9]+(\.[0-9]+){1,2}/)) throw new GradleException('Invalid marketing version')
        if (hash && !(hash ==~ /(?i)[0-9a-f]{40}([0-9a-f]{24})?/)) throw new GradleException('Expected a full Git commit hash')
        if (!(time ==~ /[0-9]{13}/)) throw new GradleException('Expected a build timestamp in epoch milliseconds')
        def file = outputDir.file('values/fuyao_build.xml').get().asFile
        file.parentFile.mkdirs()
        file.setText("""<resources>
    <string name="fuyao_product_version" translatable="false">${version}</string>
    <string name="fuyao_build_revision" translatable="false">${hash}</string>
    <string name="fuyao_build_epoch" translatable="false">${time}</string>
</resources>
""", 'UTF-8')
    }
}

abstract class FuyaoApk {
    abstract Property<String> getRevision()
    abstract Property<String> getTimestamp()
    abstract Property<String> getProduct()
    abstract Property<String> getMarketingVersion()
    abstract Property<String> getTrain()
    abstract Property<Integer> getCodeBase()
    abstract Property<Integer> getSequenceWidth()
    abstract Property<Integer> getSequenceOffset()
}

class FuyaoApkPlugin implements Plugin<Project> {
    void apply(Project project) {
        def spec = project.extensions.create('fuyaoApk', FuyaoApk)
        def copyLint = project.tasks.register('lintFuyaoCopy', LintFuyaoCopy) { task ->
            task.group = 'verification'
            task.description = 'Check application text and localized resources for middle dots.'
            def dirs = project.rootProject.allprojects.collect { it.file('src') }
            if (project.name == 'catalog') {
                dirs += ['themes', 'rendering', 'navigation/src', 'registry'].collect { project.rootProject.file(it) }
            }
            dirs.each { dir ->
                task.sources.from(project.fileTree(dir) {
                    include '**/*.kt', '**/*.java', '**/res/**/*.xml', '**/assets/**/*.json', 'components.json'
                })
            }
        }
        project.tasks.matching { it.name in ['preBuild', 'check', 'lint'] }.configureEach {
            dependsOn(copyLint)
        }
        spec.product.convention(project.rootProject.name)
        spec.sequenceWidth.convention(3)
        spec.sequenceOffset.convention(0)
        def reservation = project.tasks.register('reserveBuildNumber', ReserveBuildNumber) { task ->
            task.counterFile.set(project.rootProject.layout.projectDirectory.file('.build-counter'))
            task.receiptFile.set(project.layout.buildDirectory.file('intermediates/build-number/sequence.txt'))
            task.offset.set(spec.sequenceOffset)
            task.floor.set(project.providers.gradleProperty('fuyaoBuildFloor').map { Integer.parseInt(it) }.orElse(0))
        }
        def sequence = reservation.map { it.allocated }
        // Never attribute an exported source tree to a surrounding checkout (e.g. build/consumers).
        def root = project.rootProject.projectDir
        if (root.name == 'android' && !new File(root, '.git').exists()) root = root.parentFile
        def revision = project.providers.environmentVariable('BUILD_COMMIT_HASH')
            .orElse(project.providers.gradleProperty('buildCommitHash'))
        if (new File(root, '.git').exists()) {
            def head = project.providers.exec {
                workingDir(root)
                commandLine('git', 'rev-parse', '--verify', 'HEAD')
                ignoreExitValue = true
            }
            revision = revision.orElse(head.standardOutput.asText.map { it.trim() })
        }
        spec.revision.convention(revision.orElse(''))
        spec.timestamp.convention(project.providers.environmentVariable('BUILD_TIMESTAMP')
            .orElse(project.providers.gradleProperty('buildTimestamp')))
        def buildInfo = project.tasks.register('writeFuyaoBuildInfo', WriteFuyaoBuildInfo) { task ->
            task.marketingVersion.set(spec.marketingVersion)
            task.revision.set(spec.revision)
            task.timestamp.set(spec.timestamp)
            task.outputDir.set(project.layout.buildDirectory.dir('generated/fuyaoBuildInfo/res'))
        }
        def components = project.extensions.getByName('androidComponents')
        def requested = project.providers.gradleProperty('buildABI')
            .orElse(project.providers.environmentVariable('BUILD_ABI')).orNull
        def supported = ['arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64']
        def targets = requested ? requested.split(',')*.trim().unique() : supported
        if (!targets || !supported.containsAll(targets)) throw new GradleException('Invalid APK ABI selection')
        def bundle = project.gradle.startParameter.taskNames.any { it.tokenize(':').last().startsWith('bundle') }
        // CI signs the real application ID after Gradle exits. The explicitly
        // unsigned variants still have their independent application ID suffix.
        def external = project.providers.gradleProperty('fuyaoExternalSigning').orNull == 'true'
        components.finalizeDsl({ android ->
            if (external) {
                android.buildTypes.getByName('release').signingConfig = null
                android.buildTypes.getByName('debug').signingConfig = null
            }
            if (!bundle) {
                def abi = android.splits.abi
                abi.enable = true
                abi.reset()
                abi.include(*targets)
                abi.universalApk = !requested
            }
        } as Action)
        components.onVariants(components.selector().all(), { variant ->
            variant.sources.res.addGeneratedSourceDirectory(buildInfo, { it.outputDir } as kotlin.jvm.functions.Function1)
            String product = spec.product.get()
            String marketing = spec.marketingVersion.get()
            String name = variant.name
            String suffix = [debug: '-debug', debugUnsigned: '-debug-unsigned', releaseUnsigned: '-unsigned'][variant.buildType] ?: ''
            def appId = variant.applicationId
            def build
            if (spec.train.present) {
                String train = spec.train.get()
                int base = spec.codeBase.get()
                int width = spec.sequenceWidth.get()
                if (!(train ==~ /[0-9]+[A-Z]+/) || width < 3 || width > 6 || base < 1) {
                    throw new GradleException('Invalid APK build train or version base')
                }
                build = sequence.map { train + it }
                def code = sequence.map { int number ->
                    long value = Long.parseLong(base.toString() + number.toString().padLeft(width, '0'))
                    if (value > 2100000000L) throw new GradleException('APK version code exceeds the Android limit')
                    (int) value
                }
                variant.outputs.each { output ->
                    output.versionName.set(build.map { it + suffix })
                    output.versionCode.set(code)
                }
            } else {
                // Apps with an existing fixed version use their current code in the filename.
                build = variant.outputs.first().versionCode.map { it.toString() }
            }
            def stem = appId.zip(build) { id, number -> "${product}-${id}-${marketing}(${number})".toString() }
            variant.outputs.each { output ->
                String abi = output.filters.find { it.filterType.name() == 'ABI' }?.identifier ?: 'universal'
                output.outputFileName.set(stem.map { "${it}-${abi}-${name}.apk".toString() })
            }
        } as Action)
    }
}
