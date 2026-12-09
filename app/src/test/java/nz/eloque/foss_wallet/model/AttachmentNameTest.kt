package nz.eloque.foss_wallet.model

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AttachmentNameTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `keeps a plain file name`() {
        assertEquals("ticket.pdf", attachmentFileName("ticket.pdf"))
    }

    @Test
    fun `keeps only the last segment of a path`() {
        assertEquals("x.xml", attachmentFileName("../../shared_prefs/x.xml"))
        assertEquals("a.pdf", attachmentFileName("/data/a.pdf"))
    }

    @Test
    fun `rejects names that are no file`() {
        assertNull(attachmentFileName(""))
        assertNull(attachmentFileName(" "))
        assertNull(attachmentFileName("."))
        assertNull(attachmentFileName(".."))
        assertNull(attachmentFileName("dir/.."))
    }

    @Test
    fun `a sanitized name stays in the attachments directory`() {
        assertTrue(Attachment(fileName = "ticket.pdf", passId = "pass-1").isInAttachmentsDirectory(context))
    }

    @Test
    fun `a stored name with a path is not in the attachments directory`() {
        assertFalse(Attachment(fileName = "../../shared_prefs/x.xml", passId = "pass-1").isInAttachmentsDirectory(context))
        assertFalse(Attachment(fileName = "sub/ticket.pdf", passId = "pass-1").isInAttachmentsDirectory(context))
    }
}
