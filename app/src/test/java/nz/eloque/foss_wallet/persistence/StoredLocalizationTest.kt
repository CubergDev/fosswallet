package nz.eloque.foss_wallet.persistence

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nz.eloque.foss_wallet.api.PassbookApi
import nz.eloque.foss_wallet.api.UpdateScheduler
import nz.eloque.foss_wallet.notifications.NotificationService
import nz.eloque.foss_wallet.persistence.localization.PassLocalizationRepository
import nz.eloque.foss_wallet.persistence.pass.PassRepository
import nz.eloque.foss_wallet.shortcut.ShortcutService
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoredLocalizationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val defaultLocale = Locale.getDefault()

    private lateinit var db: WalletDb
    private lateinit var passStore: PassStore

    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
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
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `search finds a pass by its localized text`() =
        runTest {
            passStore.import(pkpass(mapOf("label1" to "Gate")))

            assertEquals(1, passStore.filtered("Gate").first().size)
            assertEquals(0, passStore.filtered("label1").first().size)
        }

    @Test
    fun `a new version replaces the stored localizations`() =
        runTest {
            passStore.import(pkpass(mapOf("label1" to "Gate", "label2" to "Old note")))
            passStore.import(pkpass(mapOf("label1" to "Gate")))

            val localizations = db.localizationDao().all().first()
            assertEquals(listOf("label1"), localizations.map { it.label })
        }

    private fun pkpass(strings: Map<String, String>): ByteArray {
        val field =
            JSONObject()
                .put("key", "gate")
                .put("label", "label1")
                .put("value", "B12")
        val passJson =
            JSONObject()
                .put("formatVersion", 1)
                .put("description", "Example ticket")
                .put("organizationName", "Example venue")
                .put("serialNumber", "serial-1")
                .put("passTypeIdentifier", "pass.org.example.test")
                .put("eventTicket", JSONObject().put("primaryFields", JSONArray().put(field)))
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("pass.json"))
            zip.write(passJson.toString().toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("en.lproj/pass.strings"))
            zip.write(strings.entries.joinToString("\n") { (key, text) -> "\"$key\" = \"$text\";" }.toByteArray())
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }
}
