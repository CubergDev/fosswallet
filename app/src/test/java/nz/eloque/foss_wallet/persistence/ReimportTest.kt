package nz.eloque.foss_wallet.persistence

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import nz.eloque.foss_wallet.api.ImportOutcome
import nz.eloque.foss_wallet.api.ImportResult
import nz.eloque.foss_wallet.api.PassbookApi
import nz.eloque.foss_wallet.api.UpdateScheduler
import nz.eloque.foss_wallet.notifications.NotificationService
import nz.eloque.foss_wallet.persistence.localization.PassLocalizationRepository
import nz.eloque.foss_wallet.persistence.pass.PassRepository
import nz.eloque.foss_wallet.shortcut.ShortcutService
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReimportTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private lateinit var db: WalletDb
    private lateinit var passStore: PassStore

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(context, WalletDb::class.java)
                .setDriver(AndroidSQLiteDriver())
                .build()
        passStore =
            PassStore(
                context,
                object : TransactionalExecutor {
                    override suspend fun <T> runTransactionally(callable: suspend () -> T): T = callable()
                },
                mock(NotificationService::class.java),
                PassRepository(context, db.passDao()),
                PassLocalizationRepository(db.localizationDao()),
                mock(UpdateScheduler::class.java),
                mock(ShortcutService::class.java),
                mock(PassbookApi::class.java),
            )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `a newer version of a pass replaces it and keeps its identity`() =
        runTest {
            val first = passStore.import(pkpass("Gate 1")) as ImportOutcome.Single
            val stored = db.passDao().findById(first.passId)!!.pass

            val second = passStore.import(pkpass("Gate 2")) as ImportOutcome.Single

            assertEquals(first.passId, second.passId)
            assertEquals(ImportResult.Replaced, second.result)
            val replaced = db.passDao().allPasses().single()
            assertEquals("Gate 2", replaced.description)
            assertEquals(stored.addedAt, replaced.addedAt)
            assertEquals(stored.deviceId, replaced.deviceId)
        }

    @Test
    fun `importing the same file again keeps addedAt and deviceId`() =
        runTest {
            val first = passStore.import(pkpass("Gate 1")) as ImportOutcome.Single
            val stored = db.passDao().findById(first.passId)!!.pass

            passStore.import(pkpass("Gate 1"))

            val replaced = db.passDao().allPasses().single()
            assertEquals(stored.addedAt, replaced.addedAt)
            assertEquals(stored.deviceId, replaced.deviceId)
        }

    @Test
    fun `passes with another serial number stay separate`() =
        runTest {
            val first = passStore.import(pkpass("Gate 1", serialNumber = "serial-1")) as ImportOutcome.Single
            val second = passStore.import(pkpass("Gate 1", serialNumber = "serial-2")) as ImportOutcome.Single

            assertNotEquals(first.passId, second.passId)
            assertEquals(2, db.passDao().allPasses().size)
        }

    @Test
    fun `passes without a pass type identifier are not matched by serial number`() =
        runTest {
            passStore.import(pkpass("Gate 1", passTypeIdentifier = null))
            passStore.import(pkpass("Gate 2", passTypeIdentifier = null))

            assertEquals(2, db.passDao().allPasses().size)
        }

    private fun pkpass(
        description: String,
        serialNumber: String = "serial-1",
        passTypeIdentifier: String? = "pass.org.example.test",
    ): ByteArray {
        val passJson =
            JSONObject()
                .put("formatVersion", 1)
                .put("description", description)
                .put("organizationName", "Example venue")
                .put("serialNumber", serialNumber)
                .put("eventTicket", JSONObject())
        passTypeIdentifier?.let { passJson.put("passTypeIdentifier", it) }
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("pass.json"))
            zip.write(passJson.toString().toByteArray())
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }
}
