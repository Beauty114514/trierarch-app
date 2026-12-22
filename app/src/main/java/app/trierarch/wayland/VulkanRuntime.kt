package app.trierarch.wayland

import android.content.Context
import android.util.Log
import app.trierarch.platform.DeviceAbi
import java.io.File
import java.io.FileOutputStream

/**
 * Production entry point for the host Vulkan renderer.
 *
 * The driver is still supplied outside the APK during bring-up.  Once the
 * pinned Turnip asset is added, the same code extracts it from assets and then
 * configures the native presenter before the first Wayland surface is attached.
 */
object VulkanRuntime {
    private const val TAG = "TrierarchVulkan"
    /*
     * One mainline Turnip build covers the Adreno 6xx, 7xx and 8xx KGSL
     * families.  Keeping it bundled removes the previous requirement for a
     * user to install a matching library by hand.
     */
    private const val DRIVER_ASSET = "turnip/mainline-v32/libvulkan_freedreno.so"
    private const val DRIVER_FILE = "libvulkan_freedreno.so"

    private val lock = Any()
    private var attempted = false
    private var enabled = false

    fun ensureConfigured(context: Context): Boolean {
        synchronized(lock) {
            if (attempted) return enabled
            attempted = true
            // AdrenoTools and Turnip are arm64-only.
            if (DeviceAbi.android(context) != DeviceAbi.ARM64) {
                Log.i(TAG, "Vulkan runtime not supported on ${DeviceAbi.android(context)}")
                return false
            }
            val nativeDir = File(context.applicationInfo.nativeLibraryDir)
            val adrenotools = File(nativeDir, "libadrenotools.so")
            val driverDir = File(context.filesDir, "vulkan/driver")
            val driver = File(driverDir, DRIVER_FILE)
            driverDir.mkdirs()
            extractDriver(context, driver)
            if (!adrenotools.isFile || !driver.isFile) {
                Log.w(TAG, "Vulkan runtime unavailable: adrenotools=${adrenotools.isFile} driver=${driver.isFile}")
                return false
            }
            val tmpDir = File(context.cacheDir, "vulkan").apply { mkdirs() }
            WaylandBridge.configureVulkan(
                adrenotoolsLibrary = adrenotools.absolutePath,
                driverDir = driverDir.absolutePath + "/",
                hookDir = nativeDir.absolutePath + "/",
                tmpDir = tmpDir.absolutePath + "/",
            )
            enabled = true
            Log.i(TAG, "Vulkan runtime configured driver=${driver.absolutePath}")
            return true
        }
    }

    private fun extractDriver(context: Context, target: File) {
        runCatching {
            context.assets.open(DRIVER_ASSET).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            }
        }.onFailure { Log.w(TAG, "Turnip asset not available", it) }
    }
}
