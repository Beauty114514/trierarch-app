package app.trierarch.platform

import android.content.Context
import android.os.Build
import android.os.Process

object DeviceAbi {
    const val ARM64 = "arm64-v8a"
    const val ARMV7 = "armeabi-v7a"

    /** Asset directory present for every packaged ABI. */
    private const val MARKER_ASSET_ROOT = "input-reader"

    @Volatile
    private var cached: String? = null

    /** Android ABI name used for asset subdirectories, ex. arm64-v8a. */
    fun android(context: Context): String =
        cached ?: resolve(context).also { cached = it }

    /** Returns "<root>/<abi>/<rest>" for the active ABI. */
    fun assetPath(context: Context, root: String, vararg rest: String): String =
        (listOf(root, android(context)) + rest).joinToString("/")

    private fun resolve(context: Context): String {
        val bitness = if (Process.is64Bit()) Build.SUPPORTED_64_BIT_ABIS else Build.SUPPORTED_32_BIT_ABIS
        val candidates = Build.SUPPORTED_ABIS.filter { abi ->
            abi in bitness && (abi == ARM64 || abi == ARMV7)
        }
        return candidates.firstOrNull { abi ->
            context.assets.list("$MARKER_ASSET_ROOT/$abi").orEmpty().isNotEmpty()
        } ?: error("APK has no runtime assets for ${candidates.joinToString()}")
    }
}
