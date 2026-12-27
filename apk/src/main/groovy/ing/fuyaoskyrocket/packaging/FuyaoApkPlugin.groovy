package ing.fuyaoskyrocket.packaging

import org.gradle.api.*
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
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
    @Input abstract Property<Integer> getBaselineCounter()
    @Input abstract Property<Integer> getBaselineSerial()
    @Input abstract Property<Integer> getFloor()
    @Input abstract Property<Boolean> getPromoteLastBatch()

    ReserveBuildNumber() { outputs.upToDateWhen { false } }

    @TaskAction
    void reserve() {
        int baseline = baselineCounter.get()
        int r = baselineSerial.get()
        int minimum = floor.get()
        if (baseline < 0 || minimum < 0) throw new GradleException('Invalid build baseline')
        int sequence
        new RandomAccessFile(counterFile.get().asFile, 'rw').withCloseable { counter ->
            counter.channel.lock().withCloseable {
                if (counter.length() > 16) throw new GradleException('Invalid build counter')
                String raw = counter.length() == 0 ? baseline.toString() : counter.readLine().trim()
                if (!(raw ==~ /[0-9]+/) || counter.filePointer != counter.length()) throw new GradleException('Invalid build counter')
                int previous = Math.max(baseline, Integer.parseInt(raw))
                // A release-only promotion does not create one more development batch.
                int batches = previous - baseline
                if (promoteLastBatch.get() && batches > 0) batches--
                sequence = Math.max(Math.addExact(batches, r), minimum)
                if (sequence > 9999) throw new GradleException('Beta sequence exhausted for this train')
                int next = Math.addExact(baseline, sequence - r + 1)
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
    abstract Property<String> getProductVersion()
    abstract RegularFileProperty getBaselineFile()
    /** Optical vertical center of the Beta mark in the 108-unit adaptive icon. */
    abstract Property<Float> getBetaBadgeCenterY()
    Provider<String> getMarketingVersion() { productVersion.map { BuildNumbers.display(it) } }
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
        def motionLint = project.tasks.register('lintFuyaoMotion', LintFuyaoMotion) { task ->
            task.group = 'verification'
            task.description = 'Keep application navigation and control motion in FuyaoUI.'
            def modules = project.name == 'catalog' ? [project] : project.rootProject.allprojects
            modules.each { module ->
                task.sources.from(module.fileTree('src') {
                    include '*/*/**/*.kt', '*/*/**/*.java', '*/res/anim*/*.xml'
                    exclude 'test*/**', 'androidTest*/**', '*Test/**', '*/testFixtures/**'
                })
            }
        }
        project.tasks.matching { it.name in ['preBuild', 'check', 'lint'] }.configureEach {
            dependsOn(copyLint, motionLint)
        }
        spec.product.convention(project.rootProject.name)
        spec.baselineFile.convention(project.rootProject.layout.projectDirectory.file('build-baseline.properties'))
        def baseline = project.providers.fileContents(spec.baselineFile).asText
        def numbers = spec.productVersion.zip(baseline) { version, contents -> new BuildNumbers(version, contents) }
        def packages = project.gradle.startParameter.taskNames.collect { it.tokenize(':').last() }
            .findAll { it ==~ /(?:assemble|bundle|install|build).*/ }
        boolean releaseOnly = !packages.isEmpty() && packages.every { it.endsWith('Release') }
        def reservation = project.tasks.register('reserveBuildNumber', ReserveBuildNumber) { task ->
            task.counterFile.set(project.rootProject.layout.projectDirectory.file('.build-counter'))
            task.receiptFile.set(project.layout.buildDirectory.file('intermediates/build-number/sequence.txt'))
            task.baselineCounter.set(numbers.map { it.counter })
            task.baselineSerial.set(numbers.map { it.serial })
            task.promoteLastBatch.set(numbers.map { releaseOnly && it.promoted })
            def floor = project.providers.gradleProperty('fuyaoBuildFloor').map { Integer.parseInt(it) }.orElse(0)
            def run = project.providers.gradleProperty('fuyaoBuildRound').map { Integer.parseInt(it) }.orElse(1)
            task.floor.set(floor.zip(run) { minimum, round ->
                if (minimum < 0 || round < 1) throw new GradleException('Invalid build floor or round')
                Math.max(minimum, Math.addExact(numbers.get().serial, round - 1))
            })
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
        spec.betaBadgeCenterY.convention(76.4f)
        def betaIcons = project.tasks.register('generateBetaIcons', BetaIconResources) { task ->
            task.centerY.set(spec.betaBadgeCenterY)
            task.artwork.from(project.fileTree('src/main/res') {
                include 'mipmap-anydpi*/ic_launcher*.xml', 'drawable/ic_launcher*monochrome.xml',
                    'drawable/avd_splash_*.xml', 'drawable/ic_splash_*.xml', 'drawable/ic_launcher*_artwork.xml'
            })
            task.outputDir.set(project.layout.buildDirectory.dir('generated/fuyaoBetaIcons/res'))
        }
        def components = project.extensions.getByName('androidComponents')
        def requested = project.providers.gradleProperty('buildABI')
            .orElse(project.providers.environmentVariable('BUILD_ABI')).orNull
        def supported = ['arm64-v8a', 'armeabi-v7a', 'x86', 'x86_64']
        def targets = requested ? requested.split(',')*.trim().unique() : supported
        if (!targets || !supported.containsAll(targets)) throw new GradleException('Invalid APK ABI selection')
        def bundle = project.gradle.startParameter.taskNames.any { it.tokenize(':').last().startsWith('bundle') }
        // Only the CI signing step can access the publishing credentials.
        def external = project.providers.gradleProperty('fuyaoExternalSigning').orNull == 'true'
        if (external && project.providers.environmentVariable('GITHUB_ACTIONS').orNull != 'true') {
            throw new GradleException('External signing is reserved for GitHub Actions')
        }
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
            boolean beta = variant.buildType.startsWith('debug')
            if (beta) {
                variant.sources.res.addGeneratedSourceDirectory(betaIcons, { it.outputDir } as kotlin.jvm.functions.Function1)
            }
            def appId = variant.applicationId
            def plan = numbers.get()
            def build = sequence.map { int n -> (beta ? plan.train : plan.releaseTrain) + plan.digits(n, beta) }
            def code = sequence.map { int n -> plan.code(n, beta) }
            variant.outputs.each { output ->
                output.versionName.set(build)
                output.versionCode.set(code)
            }
            def stem = appId.zip(build) { id, number -> "${product}-${id}-${marketing}(${number})".toString() }
            variant.outputs.each { output ->
                String abi = output.filters.find { it.filterType.name() == 'ABI' }?.identifier ?: 'universal'
                output.outputFileName.set(stem.map { "${it}-${abi}-${name}.apk".toString() })
            }
        } as Action)
    }
}
