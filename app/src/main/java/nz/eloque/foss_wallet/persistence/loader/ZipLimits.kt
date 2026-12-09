package nz.eloque.foss_wallet.persistence.loader

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** Thrown when a zip entry inflates past its size limit, as a zip bomb does. */
class EntryTooLargeException(
    message: String,
) : IOException(message)

/** Reads the rest of the stream, failing as soon as more than [limit] bytes come out instead of filling the memory. */
internal fun InputStream.readAtMost(limit: Long): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
        if (total > limit) throw EntryTooLargeException("Entry exceeds $limit bytes")
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
