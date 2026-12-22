import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use(keystoreProperties::load)
}

// -Ptrierarch.abis=arm64-v8a (default), armeabi-v7a, or both comma-separated.
// Guest builds read TRIERARCH_ARCH, CC and TRIERARCH_GUEST_SYSROOT through
// trierarch-packages/scripts/guest-toolchain.sh. armhf leaves CC unset so the
// packages use clang and a Debian armhf sysroot. Overrides:
//   -Ptrierarch.guestCc.<aarch64|armhf>=<command>
//   -Ptrierarch.guestSysroot.<aarch64|armhf>=<dir>
data class AbiSpec(
    val abi: String,
    /** Gradle task name suffix. */
    val suffix: String,
    val rustTarget: String,
    /** Linux guest architecture directory name under dist/linux. */
    val guestArch: String,
    /** TRIERARCH_ARCH value understood by trierarch-packages/scripts/guest-toolchain.sh. */
    val toolchainArch: String,
    /** Default guest CC; null lets the packages pick. */
    val defaultGuestCc: String?,
)

val knownAbis = listOf(
    AbiSpec(
        abi = "arm64-v8a",
        suffix = "Arm64",
        rustTarget = "aarch64-linux-android",
        guestArch = "aarch64",
        toolchainArch = "arm64",
        defaultGuestCc = "aarch64-linux-gnu-gcc",
    ),
    AbiSpec(
        abi = "armeabi-v7a",
        suffix = "Armv7",
        rustTarget = "armv7-linux-androideabi",
        guestArch = "armhf",
        toolchainArch = "armhf",
        defaultGuestCc = null,
    ),
)

val selectedAbis: List<AbiSpec> = run {
    val requested = providers.gradleProperty("trierarch.abis").getOrElse("arm64-v8a")
        .split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    check(requested.isNotEmpty()) { "trierarch.abis is empty; use one of ${knownAbis.map { it.abi }}" }
    requested.map { name ->
        knownAbis.firstOrNull { it.abi == name }
            ?: error("Unsupported ABI '$name' in trierarch.abis; use one of ${knownAbis.map { it.abi }}")
    }
}
val unselectedAbis = knownAbis.filter { known -> selectedAbis.none { it.abi == known.abi } }

val packagesDirectory = rootProject.projectDir.parentFile.resolve("trierarch-packages")
val nativeProjectDirectory = packagesDirectory.resolve("native")
val nativeJniLibsDirectory = layout.buildDirectory.dir("generated/jniLibs")
val cliCommandJniLibsDirectory = layout.buildDirectory.dir("generated/cliCommandJniLibs")
val prootJniLibsDirectory = layout.buildDirectory.dir("generated/prootJniLibs")
val x11JniLibsDirectory = layout.buildDirectory.dir("generated/x11JniLibs")
val x11AssetsDirectory = layout.buildDirectory.dir("generated/x11Assets")
val waylandJniLibsDirectory = layout.buildDirectory.dir("generated/waylandJniLibs")
val adrenotoolsJniLibsDirectory = layout.buildDirectory.dir("generated/adrenotoolsJniLibs")
// VirGL is an executable host plus private shared libraries, so it is packaged
// as APK assets and extracted to the app's private files directory at runtime.
val virglAssetsDirectory = layout.buildDirectory.dir("generated/virglAssets")
// PipeWire's Android daemon, policy manager, and AAudio sink are built by the
// companion package and consumed as private runtime assets.
val pipewireAssetsDirectory = layout.buildDirectory.dir("generated/pipewireAssets")
val guestCompatibilityProjectDirectory = packagesDirectory.resolve("compat")
val gbmShimProjectDirectory = packagesDirectory.resolve("gbm-shim")
val gbmShimAssetsDirectory = layout.buildDirectory.dir("generated/gbmShimAssets")
val guestCompatibilityAssetsDirectory = layout.buildDirectory.dir("generated/guestCompatibilityAssets")
val waylandImeBridgeProjectDirectory = packagesDirectory.resolve("wayland-ime-bridge")
val waylandImeBridgeAssetsDirectory = layout.buildDirectory.dir("generated/waylandImeBridgeAssets")
val sessionSupervisorProjectDirectory = packagesDirectory.resolve("session-supervisor")
val sessionSupervisorAssetsDirectory = layout.buildDirectory.dir("generated/sessionSupervisorAssets")
val droidspacesSupervisorAssetsDirectory = layout.buildDirectory.dir("generated/droidspacesSupervisorAssets")
val dmabufDeviceReportProjectDirectory = packagesDirectory.resolve("dmabuf-device-report")
val dmabufDeviceReportAssetsDirectory = layout.buildDirectory.dir("generated/dmabufDeviceReportAssets")
val inputReaderProjectDirectory = packagesDirectory.resolve("input-reader")
val inputReaderAssetsDirectory = layout.buildDirectory.dir("generated/inputReaderAssets")

/** Companion package output for an Android-native artifact: <pkg>/dist/android/<abi>. */
fun androidDist(pkg: String, spec: AbiSpec): File =
    packagesDirectory.resolve("$pkg/dist/android/${spec.abi}")

/** Guest executable output: dist/<name> on arm64, dist/linux/<arch>/<name> otherwise. */
fun guestBinary(projectDirectory: File, name: String, spec: AbiSpec): File =
    if (spec.abi == "arm64-v8a") {
        projectDirectory.resolve("dist/$name")
    } else {
        projectDirectory.resolve("dist/linux/${spec.guestArch}/$name")
    }

/** Android supervisor output: dist/<name> on arm64, dist/android/<abi>/<name> otherwise. */
fun androidBinary(projectDirectory: File, name: String, spec: AbiSpec): File =
    if (spec.abi == "arm64-v8a") {
        projectDirectory.resolve("dist/$name")
    } else {
        projectDirectory.resolve("dist/android/${spec.abi}/$name")
    }

fun guestSysrootOverrideFor(spec: AbiSpec): String? =
    providers.gradleProperty("trierarch.guestSysroot.${spec.guestArch}").orNull?.let { File(it).absolutePath }

fun guestCcFor(spec: AbiSpec): String? =
    providers.gradleProperty("trierarch.guestCc.${spec.guestArch}").orNull ?: spec.defaultGuestCc

val guestToolchainScript = packagesDirectory.resolve("scripts/guest-toolchain.sh")

val preBuildDependencies = mutableListOf<Any>()

val cleanUnselectedAbiOutputs by tasks.registering(Delete::class) {
    group = "build"
    description = "Removes generated runtime payloads for ABIs not selected by trierarch.abis."
    unselectedAbis.forEach { spec ->
        delete(nativeJniLibsDirectory.map { it.dir(spec.abi) })
        delete(cliCommandJniLibsDirectory.map { it.dir(spec.abi) })
        delete(prootJniLibsDirectory.map { it.dir(spec.abi) })
        delete(x11JniLibsDirectory.map { it.dir(spec.abi) })
        delete(waylandJniLibsDirectory.map { it.dir(spec.abi) })
        delete(adrenotoolsJniLibsDirectory.map { it.dir(spec.abi) })
        delete(virglAssetsDirectory.map { it.dir("virgl/${spec.abi}") })
        delete(pipewireAssetsDirectory.map { it.dir("pipewire/${spec.abi}") })
        delete(guestCompatibilityAssetsDirectory.map { it.dir("compat/${spec.abi}") })
        delete(gbmShimAssetsDirectory.map { it.dir("gbm-shim/${spec.abi}") })
        delete(waylandImeBridgeAssetsDirectory.map { it.dir("wayland-ime/${spec.abi}") })
        delete(sessionSupervisorAssetsDirectory.map { it.dir("wayland-session/${spec.abi}") })
        delete(droidspacesSupervisorAssetsDirectory.map { it.dir("droidspaces-session/${spec.abi}") })
        delete(dmabufDeviceReportAssetsDirectory.map { it.dir("wayland-dmabuf/${spec.abi}") })
        delete(inputReaderAssetsDirectory.map { it.dir("input-reader/${spec.abi}") })
    }
}
preBuildDependencies += cleanUnselectedAbiOutputs

// The XKB bundle is ABI-independent; take it from the first selected ABI.
val packageX11Assets by tasks.registering(Sync::class) {
    group = "build"
    description = "Packages the Trierarch Lorie XKB runtime asset."
    val xkb = androidDist("x11-host", selectedAbis.first()).resolve("assets/lorie_xkb_bundled.zip")
    from(xkb)
    into(x11AssetsDirectory)
    doFirst {
        check(xkb.isFile) {
            "Missing Lorie XKB runtime asset at $xkb. Build trierarch-packages/x11-host first."
        }
    }
}
preBuildDependencies += packageX11Assets

selectedAbis.forEach { spec ->
    val abi = spec.abi
    val sfx = spec.suffix

    // Guest toolchain
    val guestCc = guestCcFor(spec)
    val guestSysrootOverride = guestSysrootOverrideFor(spec)

    /** Environment shared by every package script that cross-compiles for this ABI. */
    fun Exec.abiEnvironment() {
        environment("ABI", abi)
        environment("TRIERARCH_ABI", abi)
        environment("TRIERARCH_ARCH", spec.toolchainArch)
        inputs.property("trierarchArch", spec.toolchainArch)
    }

    fun Exec.guestEnvironment() {
        abiEnvironment()
        guestCc?.let { environment("CC", it) }
        guestSysrootOverride?.let { environment("TRIERARCH_GUEST_SYSROOT", it) }
        inputs.property("guestCc", guestCc ?: "")
        inputs.property("guestSysroot", guestSysrootOverride ?: "")
        if (guestToolchainScript.isFile) inputs.file(guestToolchainScript)
    }

    // arm64 fetches a Wayland-only sysroot here; armhf scripts fetch theirs on demand.
    val prepareWaylandImeBridgeSysroot = if (spec.abi == "arm64-v8a") {
        tasks.register<Exec>("prepareWaylandImeBridgeSysroot$sfx") {
            group = "build"
            description = "Fetches the pinned Debian arm64 Wayland client build sysroot."
            workingDir(waylandImeBridgeProjectDirectory)
            guestSysrootOverride?.let { environment("TRIERARCH_WAYLAND_IME_SYSROOT", it) }
            commandLine("bash", "scripts/fetch-debian-arm64-sysroot.sh")
            inputs.file(waylandImeBridgeProjectDirectory.resolve("scripts/fetch-debian-arm64-sysroot.sh"))
            outputs.dir(
                guestSysrootOverride?.let(::File)
                    ?: waylandImeBridgeProjectDirectory.resolve(".sysroot/debian-bookworm-arm64"),
            )
        }
    } else {
        null
    }

    // Android-native Rust host
    val cleanNativeJniLibs = tasks.register<Delete>("cleanNativeJniLibs$sfx") {
        delete(nativeJniLibsDirectory.map { it.dir(abi) })
    }

    val buildNative = tasks.register<Exec>("buildNative$sfx") {
        group = "build"
        description = "Builds Trierarch's Rust PTY host for Android $abi."
        workingDir(nativeProjectDirectory)
        commandLine(
            "cargo", "ndk", "-t", abi, "-P", "24",
            "-o", nativeJniLibsDirectory.get().asFile.absolutePath,
            "build", "--release", "--lib", "--bin", "trierarch",
        )
        inputs.dir(nativeProjectDirectory.resolve("src"))
        inputs.file(nativeProjectDirectory.resolve("Cargo.toml"))
        inputs.file(nativeProjectDirectory.resolve("Cargo.lock"))
        inputs.file(
            nativeProjectDirectory.parentFile.resolve("wayland-ime-bridge/data/trierarch-wayland-ime.desktop"),
        )
        outputs.dir(nativeJniLibsDirectory.map { it.dir(abi) })
        dependsOn(cleanNativeJniLibs)
    }
    preBuildDependencies += buildNative

    val packageCliCommand = tasks.register<Copy>("packageCliCommand$sfx") {
        group = "build"
        description = "Packages Trierarch's internal CLI for Android $abi."
        dependsOn(buildNative)
        from(nativeProjectDirectory.resolve("target/${spec.rustTarget}/release/trierarch"))
        into(cliCommandJniLibsDirectory.map { it.dir(abi) })
        rename { "libtrierarch-cli.so" }
    }
    preBuildDependencies += packageCliCommand

    // PRoot
    // Runtime comparison: consume the independently maintained PRoot package.
    // Its source revision and Android build recipe are recorded with the package.
    val prootOutputDirectory = androidDist("proot", spec)
    val packageProot = tasks.register<Sync>("packageProot$sfx") {
        group = "build"
        description = "Packages the Trierarch PRoot $abi runtime."
        from(prootOutputDirectory.resolve("proot")) { rename { "libproot.so" } }
        from(prootOutputDirectory.resolve("loader")) { rename { "libproot_loader.so" } }
        into(prootJniLibsDirectory.map { it.dir(abi) })
        inputs.files(
            prootOutputDirectory.resolve("proot"),
            prootOutputDirectory.resolve("loader"),
        )
        doFirst {
            check(prootOutputDirectory.resolve("proot").isFile) {
                "Missing PRoot executable at ${prootOutputDirectory.resolve("proot")}. " +
                    "Build trierarch-packages/proot for $abi first."
            }
            check(prootOutputDirectory.resolve("loader").isFile) {
                "Missing PRoot loader at ${prootOutputDirectory.resolve("loader")}. " +
                    "Build trierarch-packages/proot for $abi first."
            }
        }
    }
    preBuildDependencies += packageProot

    // Lorie X11 (built and versioned by the independent X11-host package)
    val x11RuntimeDirectory = androidDist("x11-host", spec)
    val packageX11Library = tasks.register<Sync>("packageX11Library$sfx") {
        group = "build"
        description = "Packages the Trierarch Lorie X11 $abi library."
        val library = x11RuntimeDirectory.resolve("libXlorie.so")
        from(library)
        into(x11JniLibsDirectory.map { it.dir(abi) })
        doFirst {
            check(library.isFile) {
                "Missing Lorie library at $library. Build trierarch-packages/x11-host for $abi first."
            }
        }
    }
    preBuildDependencies += packageX11Library

    // Wayland host
    val waylandRuntimeDirectory = androidDist("wayland-host", spec)
    val packageWayland = tasks.register<Sync>("packageWayland$sfx") {
        group = "build"
        description = "Packages the Trierarch Wayland host $abi libraries."
        notCompatibleWithConfigurationCache("Wayland artifacts are copied from an external package workspace")
        from(waylandRuntimeDirectory)
        into(waylandJniLibsDirectory.map { it.dir(abi) })
        doFirst {
            listOf(
                "libtrierarch-wayland-host.so" to "Wayland host",
                "libwayland-server.so" to "Wayland server library",
                "libffi.so" to "libffi",
            ).forEach { (name, label) ->
                check(waylandRuntimeDirectory.resolve(name).isFile) {
                    "Missing $label at ${waylandRuntimeDirectory.resolve(name)}. " +
                        "Build trierarch-packages/wayland-host for $abi first."
                }
            }
        }
    }
    preBuildDependencies += packageWayland

    // AdrenoTools (arm64 only)
    val adrenotoolsRuntimeDirectory = androidDist("adrenotools", spec)
    val adrenotoolsSupported = abi == "arm64-v8a"
    val packageAdrenotools = tasks.register<Sync>("packageAdrenotools$sfx") {
        group = "build"
        description = "Packages the AdrenoTools Turnip runtime for $abi (no-op on 32-bit)."
        notCompatibleWithConfigurationCache("AdrenoTools artifacts are copied from an external package workspace")
        if (adrenotoolsSupported) from(adrenotoolsRuntimeDirectory) { include("*.so") }
        into(adrenotoolsJniLibsDirectory.map { it.dir(abi) })
        doFirst {
            check(!adrenotoolsSupported || adrenotoolsRuntimeDirectory.resolve("libadrenotools.so").isFile) {
                "Missing AdrenoTools runtime. Populate $adrenotoolsRuntimeDirectory."
            }
        }
    }
    preBuildDependencies += packageAdrenotools

    // VirGL
    val virglRuntimeDirectory = androidDist("virgl-host", spec)
    val packageVirglAssets = tasks.register<Sync>("packageVirglAssets$sfx") {
        group = "build"
        description = "Packages the Trierarch VirGL host $abi runtime assets."
        notCompatibleWithConfigurationCache("VirGL artifacts are copied from an external package workspace")
        from(virglRuntimeDirectory) {
            include(
                "virgl_test_server_android",
                "virgl_render_server",
                "libvirglrenderer.so",
                "libepoxy.so",
            )
        }
        from(virglRuntimeDirectory.resolve("angle/vulkan")) {
            include("*.so")
            into("angle/vulkan")
        }
        into(virglAssetsDirectory.map { it.dir("virgl/$abi") })
        doFirst {
            listOf("virgl_test_server_android", "libvirglrenderer.so", "libepoxy.so").forEach { name ->
                check(virglRuntimeDirectory.resolve(name).isFile) {
                    "Missing VirGL runtime file '$name' at ${virglRuntimeDirectory.resolve(name)}. " +
                        "Build trierarch-packages/virgl-host for $abi first."
                }
            }
            check(virglRuntimeDirectory.resolve("angle/vulkan/libEGL_angle.so").isFile) {
                "Missing VirGL ANGLE Vulkan runtime at ${virglRuntimeDirectory.resolve("angle/vulkan")}. " +
                    "Build trierarch-packages/virgl-host for $abi first."
            }
        }
    }
    preBuildDependencies += packageVirglAssets

    // PipeWire
    val pipewireRuntimeDirectory = androidDist("pipewire-host", spec)
    val packagePipeWireAssets = tasks.register<Sync>("packagePipeWireAssets$sfx") {
        group = "build"
        description = "Packages the Android PipeWire playback host $abi runtime assets."
        notCompatibleWithConfigurationCache("PipeWire artifacts are copied from an external package workspace")
        from(pipewireRuntimeDirectory)
        into(pipewireAssetsDirectory.map { it.dir("pipewire/$abi") })
    }
    preBuildDependencies += packagePipeWireAssets

    // Linux guest compatibility library
    val buildGuestCompatibility = tasks.register<Exec>("buildGuestCompatibility$sfx") {
        group = "build"
        description = "Builds Trierarch's Linux guest compatibility library for ${spec.guestArch}."
        workingDir(guestCompatibilityProjectDirectory)
        guestEnvironment()
        commandLine("bash", "scripts/build-linux.sh")
        inputs.dir(guestCompatibilityProjectDirectory.resolve("src"))
        inputs.file(guestCompatibilityProjectDirectory.resolve("scripts/build-linux.sh"))
        outputs.file(
            guestCompatibilityProjectDirectory.resolve("dist/linux/${spec.guestArch}/libtrierarch-udev-compat.so"),
        )
    }

    val packageGuestCompatibilityAssets = tasks.register<Sync>("packageGuestCompatibilityAssets$sfx") {
        group = "build"
        description = "Packages the ${spec.guestArch} Linux guest compatibility library as an APK asset."
        dependsOn(buildGuestCompatibility)
        val library = guestCompatibilityProjectDirectory
            .resolve("dist/linux/${spec.guestArch}/libtrierarch-udev-compat.so")
        from(library)
        into(guestCompatibilityAssetsDirectory.map { it.dir("compat/$abi") })
        doFirst {
            check(library.isFile) { "Missing guest compatibility library at $library." }
        }
    }
    preBuildDependencies += packageGuestCompatibilityAssets

    // GBM shim
    // arm64 uses the prebuilt shim; armhf builds it against the Debian sysroot.
    val gbmShimLibrary = gbmShimProjectDirectory.resolve("dist/android/$abi/libgbm-shim.so")
    val buildGbmShim = if (spec.abi == "armeabi-v7a") {
        tasks.register<Exec>("buildGbmShim$sfx") {
            group = "build"
            description = "Builds the guest GBM token shim for ${spec.guestArch}."
            workingDir(gbmShimProjectDirectory)
            guestEnvironment()
            commandLine("bash", "scripts/build-android.sh")
            inputs.file(gbmShimProjectDirectory.resolve("gbm_shim.c"))
            inputs.file(gbmShimProjectDirectory.resolve("scripts/build-android.sh"))
            outputs.file(gbmShimLibrary)
        }
    } else {
        null
    }

    val packageGbmShimAssets = tasks.register<Sync>("packageGbmShimAssets$sfx") {
        group = "build"
        description = "Packages the guest GBM token shim ($abi) used by the virgl dmabuf POC."
        notCompatibleWithConfigurationCache("GBM shim artifacts are copied from an external package workspace")
        buildGbmShim?.let { dependsOn(it) }
        val library = gbmShimLibrary
        from(library)
        into(gbmShimAssetsDirectory.map { it.dir("gbm-shim/$abi") })
        doFirst {
            check(library.isFile) {
                "Missing GBM shim at $library. Build trierarch-packages/gbm-shim/scripts/build-android.sh first."
            }
        }
    }
    preBuildDependencies += packageGbmShimAssets

    // Wayland IME bridge
    val buildWaylandImeBridge = tasks.register<Exec>("buildWaylandImeBridge$sfx") {
        group = "build"
        description = "Builds Trierarch's Linux guest Wayland IME bridge for ${spec.guestArch}."
        workingDir(waylandImeBridgeProjectDirectory)
        guestEnvironment()
        if (spec.abi == "arm64-v8a") {
            guestSysrootOverride?.let { environment("TRIERARCH_WAYLAND_IME_SYSROOT", it) }
        }
        commandLine("bash", "scripts/build-linux.sh")
        inputs.dir(waylandImeBridgeProjectDirectory.resolve("src"))
        inputs.file(waylandImeBridgeProjectDirectory.resolve("scripts/build-linux.sh"))
        inputs.file(waylandImeBridgeProjectDirectory.resolve("input-method-unstable-v2.xml"))
        outputs.file(guestBinary(waylandImeBridgeProjectDirectory, "trierarch-wayland-ime-bridge", spec))
        prepareWaylandImeBridgeSysroot?.let { dependsOn(it) }
    }

    val packageWaylandImeBridgeAssets = tasks.register<Sync>("packageWaylandImeBridgeAssets$sfx") {
        group = "build"
        description = "Packages the ${spec.guestArch} Linux guest Wayland IME bridge as an APK asset."
        dependsOn(buildWaylandImeBridge)
        val binary = guestBinary(waylandImeBridgeProjectDirectory, "trierarch-wayland-ime-bridge", spec)
        from(binary)
        into(waylandImeBridgeAssetsDirectory.map { it.dir("wayland-ime/$abi") })
        doFirst {
            check(binary.isFile) { "Missing guest Wayland IME bridge at $binary." }
        }
    }
    preBuildDependencies += packageWaylandImeBridgeAssets

    // Session supervisors
    val buildSessionSupervisor = tasks.register<Exec>("buildSessionSupervisor$sfx") {
        group = "build"
        description = "Builds Trierarch's Linux guest Wayland session supervisor for ${spec.guestArch}."
        workingDir(sessionSupervisorProjectDirectory)
        guestEnvironment()
        commandLine("bash", "scripts/build-linux.sh")
        inputs.dir(sessionSupervisorProjectDirectory.resolve("src"))
        inputs.file(sessionSupervisorProjectDirectory.resolve("scripts/build-linux.sh"))
        outputs.file(guestBinary(sessionSupervisorProjectDirectory, "trierarch-session-supervisor", spec))
    }

    val packageSessionSupervisorAssets = tasks.register<Sync>("packageSessionSupervisorAssets$sfx") {
        group = "build"
        description = "Packages the ${spec.guestArch} Linux guest session supervisor as an APK asset."
        dependsOn(buildSessionSupervisor)
        val binary = guestBinary(sessionSupervisorProjectDirectory, "trierarch-session-supervisor", spec)
        from(binary)
        into(sessionSupervisorAssetsDirectory.map { it.dir("wayland-session/$abi") })
        doFirst {
            check(binary.isFile) { "Missing guest session supervisor at $binary." }
        }
    }
    preBuildDependencies += packageSessionSupervisorAssets

    val buildDroidspacesSupervisor = tasks.register<Exec>("buildDroidspacesSupervisor$sfx") {
        group = "build"
        description = "Builds the Android-native DroidSpaces owner supervisor for $abi."
        workingDir(sessionSupervisorProjectDirectory)
        abiEnvironment()
        commandLine("bash", "scripts/build-android.sh", abi)
        inputs.dir(sessionSupervisorProjectDirectory.resolve("src"))
        inputs.file(sessionSupervisorProjectDirectory.resolve("scripts/build-android.sh"))
        outputs.file(androidBinary(sessionSupervisorProjectDirectory, "trierarch-droidspaces-supervisor", spec))
    }

    val packageDroidspacesSupervisorAssets = tasks.register<Sync>("packageDroidspacesSupervisorAssets$sfx") {
        group = "build"
        description = "Packages the DroidSpaces owner supervisor ($abi) as an APK asset."
        dependsOn(buildDroidspacesSupervisor)
        val binary = androidBinary(sessionSupervisorProjectDirectory, "trierarch-droidspaces-supervisor", spec)
        from(binary)
        into(droidspacesSupervisorAssetsDirectory.map { it.dir("droidspaces-session/$abi") })
        doFirst {
            check(binary.isFile) { "Missing DroidSpaces owner supervisor at $binary." }
        }
    }
    preBuildDependencies += packageDroidspacesSupervisorAssets

    // Root input reader
    val inputReaderBinary = inputReaderProjectDirectory.resolve("dist/android/$abi/trierarch-input-reader")
    val buildInputReader = tasks.register<Exec>("buildInputReader$sfx") {
        group = "build"
        description = "Builds Trierarch's root physical keyboard reader for $abi."
        workingDir(inputReaderProjectDirectory)
        abiEnvironment()
        commandLine("bash", "scripts/build-android.sh", abi)
        inputs.dir(inputReaderProjectDirectory.resolve("src"))
        inputs.file(inputReaderProjectDirectory.resolve("scripts/build-android.sh"))
        outputs.file(inputReaderBinary)
    }

    val packageInputReaderAssets = tasks.register<Sync>("packageInputReaderAssets$sfx") {
        group = "build"
        description = "Packages the root physical keyboard reader ($abi) as an APK asset."
        dependsOn(buildInputReader)
        from(inputReaderBinary)
        into(inputReaderAssetsDirectory.map { it.dir("input-reader/$abi") })
        doFirst {
            check(inputReaderBinary.isFile) { "Missing root physical keyboard reader at $inputReaderBinary." }
        }
    }
    preBuildDependencies += packageInputReaderAssets

    // dma-buf device reporter
    val buildDmabufDeviceReport = tasks.register<Exec>("buildDmabufDeviceReport$sfx") {
        group = "build"
        description = "Builds Trierarch's Linux guest dma-buf device reporter for ${spec.guestArch}."
        workingDir(dmabufDeviceReportProjectDirectory)
        guestEnvironment()
        commandLine("bash", "scripts/build-linux.sh")
        inputs.dir(dmabufDeviceReportProjectDirectory.resolve("include"))
        inputs.dir(dmabufDeviceReportProjectDirectory.resolve("src"))
        inputs.file(dmabufDeviceReportProjectDirectory.resolve("scripts/build-linux.sh"))
        outputs.file(guestBinary(dmabufDeviceReportProjectDirectory, "trierarch-dmabuf-device-report", spec))
    }

    val packageDmabufDeviceReportAssets = tasks.register<Sync>("packageDmabufDeviceReportAssets$sfx") {
        group = "build"
        description = "Packages the ${spec.guestArch} Linux guest dma-buf device reporter as an APK asset."
        dependsOn(buildDmabufDeviceReport)
        val binary = guestBinary(dmabufDeviceReportProjectDirectory, "trierarch-dmabuf-device-report", spec)
        from(binary)
        into(dmabufDeviceReportAssetsDirectory.map { it.dir("wayland-dmabuf/$abi") })
        doFirst {
            check(binary.isFile) { "Missing guest dma-buf device reporter at $binary." }
        }
    }
    preBuildDependencies += packageDmabufDeviceReportAssets
}

android {
    namespace = "app.trierarch"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "app.trierarch"
        providers.gradleProperty("trierarch.appIdSuffix").orNull?.let { applicationIdSuffix = it }
        minSdk = 24
        targetSdk = 28
        versionCode = 12
        versionName = "0.6.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += selectedAbis.map { it.abi }
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        release {
            val releaseSigning = signingConfigs.findByName("release")
                ?: error("release signing requires trierarch-app/keystore.properties")
            signingConfig = releaseSigning
            optimization {
                enable = false
            }
        }
    }
    lint {
        // 0.6.0 is a direct APK release for rooted devices, not a Play upload.
        disable += "ExpiredTargetSdkVersion"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        aidl = true
    }

    sourceSets {
        getByName("main").jniLibs.srcDirs(
            nativeJniLibsDirectory.get().asFile,
            cliCommandJniLibsDirectory.get().asFile,
            prootJniLibsDirectory.get().asFile,
            x11JniLibsDirectory.get().asFile,
            waylandJniLibsDirectory.get().asFile,
            adrenotoolsJniLibsDirectory.get().asFile,
        )
        // SourceSet accepts a concrete directory, not Gradle's Provider wrapper.
        // `preBuild` explicitly depends on the asset packaging tasks below.
        getByName("main").assets.srcDirs(
            file("src/main/assets"),
            x11AssetsDirectory.get().asFile,
            virglAssetsDirectory.get().asFile,
            pipewireAssetsDirectory.get().asFile,
            guestCompatibilityAssetsDirectory.get().asFile,
            gbmShimAssetsDirectory.get().asFile,
            waylandImeBridgeAssetsDirectory.get().asFile,
            sessionSupervisorAssetsDirectory.get().asFile,
            droidspacesSupervisorAssetsDirectory.get().asFile,
            dmabufDeviceReportAssetsDirectory.get().asFile,
            inputReaderAssetsDirectory.get().asFile,
        )
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(preBuildDependencies)
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation("androidx.annotation:annotation:1.9.0")
    implementation(libs.tomlj)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
