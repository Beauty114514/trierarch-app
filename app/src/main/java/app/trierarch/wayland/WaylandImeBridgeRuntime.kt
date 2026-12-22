package app.trierarch.wayland

import android.content.Context
import app.trierarch.platform.DeviceAbi
import java.io.File

/** Installs the guest-only IME bridge next to the app-owned Wayland runtime. */
object WaylandImeBridgeRuntime {
    private const val assetRoot = "wayland-ime"
    private const val fileName = "trierarch-wayland-ime-bridge"
    private const val supervisorAssetRoot = "wayland-session"
    private const val supervisorFileName = "trierarch-session-supervisor"
    private const val droidspacesSupervisorAssetRoot = "droidspaces-session"
    private const val droidspacesSupervisorFileName = "trierarch-droidspaces-supervisor"
    private const val dmabufDeviceReportAssetRoot = "wayland-dmabuf"
    private const val dmabufDeviceReportFileName = "trierarch-dmabuf-device-report"

    fun executable(context: Context): File {
        val directory = File(context.filesDir, "wayland/runtime/ime")
        prepareDirectory(directory)
        val destination = install(context, directory, assetRoot, fileName)
        install(context, directory, supervisorAssetRoot, supervisorFileName)
        install(context, directory, dmabufDeviceReportAssetRoot, dmabufDeviceReportFileName)
        return destination
    }

    /** Installs the Android-native owner watcher for DroidSpaces sessions. */
    fun droidspacesSupervisor(context: Context): File {
        val directory = File(context.filesDir, "wayland/runtime/ime")
        prepareDirectory(directory)
        return install(
            context,
            directory,
            droidspacesSupervisorAssetRoot,
            droidspacesSupervisorFileName,
        )
    }

    /** Installs only the lifecycle supervisor for chroot sessions. */
    fun supervisor(context: Context): File {
        val directory = File(context.filesDir, "wayland/runtime/ime")
        prepareDirectory(directory)
        return install(context, directory, supervisorAssetRoot, supervisorFileName)
    }

    private fun prepareDirectory(directory: File) {
        check(directory.isDirectory || directory.mkdirs()) {
            "Unable to create Wayland IME runtime directory"
        }
        // DroidSpaces binds this app-private directory into the guest without
        // changing its Android UID. The guest bridge must both traverse it and
        // create its control socket here.
        check(directory.setReadable(true, false)) { "Unable to make Wayland IME runtime readable" }
        check(directory.setWritable(true, false)) { "Unable to make Wayland IME runtime writable" }
        check(directory.setExecutable(true, false)) { "Unable to make Wayland IME runtime traversable" }
    }

    private fun install(context: Context, directory: File, assetRoot: String, fileName: String): File {
        val assetPath = DeviceAbi.assetPath(context, assetRoot, fileName)
        val destination = File(directory, fileName)
        // This guest executable changes independently of the Android app's
        // Kotlin classes. Always replace a previous APK asset atomically so an
        // app upgrade cannot retain an obsolete bridge binary.
        val temporary = File(directory, ".${fileName}.${System.nanoTime()}.tmp")
        context.assets.open(assetPath).use { input ->
            temporary.outputStream().use(input::copyTo)
        }
        check(temporary.renameTo(destination)) { "Unable to install Wayland IME bridge" }
        check(destination.setReadable(true, false)) { "Unable to make Wayland IME bridge readable" }
        check(destination.setExecutable(true, false)) { "Unable to mark Wayland IME bridge executable" }
        return destination
    }

    fun socket(context: Context): File = File(context.filesDir, "wayland/runtime/ime/trierarch-ime.sock")

    /** Clipboard socket served by the bridge's `--clipboard` mode. */
    fun clipboardSocket(context: Context): File =
        File(context.filesDir, "wayland/runtime/ime/trierarch-clipboard.sock")

    /** Text-input focus file written by the bridge next to its socket. */
    fun state(context: Context): File = File(context.filesDir, "wayland/runtime/ime/trierarch-ime-state")
}
