package nz.eloque.foss_wallet.api

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UpdateWorkerTest {
    private fun failed(reason: FailureReason) = UpdateResult.Failed(reason)

    @Test
    fun `retries timeouts, connection errors and server errors`() {
        assertTrue(UpdateWorker.isTransient(failed(FailureReason.Timeout)))
        assertTrue(UpdateWorker.isTransient(failed(FailureReason.Exception(IOException("reset")))))
        assertTrue(UpdateWorker.isTransient(failed(FailureReason.Status(503))))
        assertTrue(UpdateWorker.isTransient(failed(FailureReason.Status(429))))
    }

    @Test
    fun `does not retry permanent failures`() {
        assertFalse(UpdateWorker.isTransient(failed(FailureReason.Forbidden)))
        assertFalse(UpdateWorker.isTransient(failed(FailureReason.Status(404))))
        assertFalse(UpdateWorker.isTransient(failed(FailureReason.Status(410))))
        assertFalse(UpdateWorker.isTransient(failed(FailureReason.Exception(IllegalStateException("unparsable pass")))))
    }

    @Test
    fun `does not retry a finished update`() {
        assertFalse(UpdateWorker.isTransient(UpdateResult.NotUpdated))
    }
}
