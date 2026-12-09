package nz.eloque.foss_wallet.api

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import dagger.Lazy
import nz.eloque.foss_wallet.model.Pass
import nz.eloque.foss_wallet.persistence.SettingsStore
import nz.eloque.foss_wallet.persistence.pass.PassRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateSchedulerTest {
    private val settingsStore =
        SettingsStore(ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("test", Context.MODE_PRIVATE))
    private val workManager = mock(WorkManager::class.java)
    private val scheduler = UpdateScheduler(mock(PassRepository::class.java), settingsStore, Lazy { workManager })

    @Test
    fun `schedules updates that keep the existing period and wait for a network`() {
        settingsStore.enableSync(true)

        scheduler.scheduleUpdate(Pass.placeholder().copy(id = "synthetic"))

        val arguments = mockingDetails(workManager).invocations.single { it.method.name == "enqueueUniquePeriodicWork" }.arguments
        assertEquals("synthetic", arguments[0])
        assertEquals(ExistingPeriodicWorkPolicy.UPDATE, arguments[1])
        assertEquals(NetworkType.CONNECTED, (arguments[2] as PeriodicWorkRequest).workSpec.constraints.requiredNetworkType)
    }
}
