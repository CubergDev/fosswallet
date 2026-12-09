package nz.eloque.foss_wallet.persistence.loader

import android.util.Log
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class PassesLoader(
    val passLoader: PassLoader,
) {
    fun load(bytes: ByteArray): Set<PassLoadResult> =
        try {
            val results = mutableSetOf<PassLoadResult>()
            var totalBytes = 0L

            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".pkpass", ignoreCase = true)) {
                        val passBytes = zip.readAtMost(MAX_PASS_BYTES)
                        totalBytes += passBytes.size
                        if (totalBytes > MAX_TOTAL_BYTES) throw EntryTooLargeException("Bundle exceeds $MAX_TOTAL_BYTES bytes")
                        try {
                            results.add(passLoader.load(passBytes))
                        } catch (e: InvalidPassException) {
                            Log.w(TAG, "Skipping invalid pass ${entry.name} in bundle: $e")
                        }
                    }
                    entry = zip.nextEntry
                }
            }

            results
        } catch (e: Exception) {
            throw InvalidPassesException(e)
        }

    companion object {
        private const val TAG = "PassesLoader"

        /** Caps against zip bombs; every loaded pass also keeps its original bytes in memory until it is stored. */
        private const val MAX_PASS_BYTES = 32L * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 128L * 1024 * 1024
    }
}
