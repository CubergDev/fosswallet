package nz.eloque.foss_wallet.model

import android.content.Context
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.io.File
import java.io.FileOutputStream

@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Pass::class,
            parentColumns = arrayOf("id"),
            childColumns = arrayOf("passId"),
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["passId"]),
    ],
)
data class Attachment(
    @PrimaryKey
    val fileName: String,
    val passId: String,
) {
    fun delete(context: Context) {
        if (!isInAttachmentsDirectory(context)) return
        val file = File(context.filesDir, "$passId/attachments/$fileName")
        file.delete()
    }

    fun getFile(context: Context): File = File(context.filesDir, "$passId/attachments/$fileName")

    /** Whether the file stays directly in this pass's attachments directory, so the name cannot reach other files. */
    fun isInAttachmentsDirectory(context: Context): Boolean =
        getFile(context).canonicalFile.parentFile == File(context.filesDir, "$passId/attachments").canonicalFile

    fun save(
        context: Context,
        bytes: ByteArray,
    ) {
        val file =
            File(context.filesDir, "$passId/attachments/$fileName").apply {
                parentFile?.mkdirs()
                createNewFile()
            }
        FileOutputStream(file).use {
            it.write(bytes)
        }
    }
}

/**
 * The file name to store an attachment under: the last segment of [name], which comes from a document provider
 * and may hold a path, or null when nothing usable is left.
 */
fun attachmentFileName(name: String): String? = File(name).name.takeUnless { it.isBlank() || it == "." || it == ".." }
