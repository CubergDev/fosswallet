package nz.eloque.foss_wallet.api

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import nz.eloque.foss_wallet.persistence.PassStore
import java.io.IOException

@HiltWorker
class UpdateWorker
    @AssistedInject
    constructor(
        @Assisted appContext: Context,
        @Assisted workerParams: WorkerParameters,
        private val passStore: PassStore,
    ) : CoroutineWorker(appContext, workerParams) {
        override suspend fun doWork(): Result {
            // A pass deleted after scheduling has nothing to update, retrying would not change that
            val pass = passStore.passById(inputData.getString("id")!!) ?: return Result.success()
            val result = passStore.update(pass.pass)
            return if (isTransient(result)) Result.retry() else Result.success()
        }

        companion object {
            /**
             * Whether [result] is a failure worth retrying with backoff. Permanent failures (rejected credentials,
             * a pass the issuer no longer serves, an unparsable pass) wait for the next period instead.
             */
            fun isTransient(result: UpdateResult): Boolean {
                if (result !is UpdateResult.Failed) return false
                return when (val reason = result.reason) {
                    FailureReason.Timeout -> true
                    is FailureReason.Exception -> reason.exception is IOException
                    is FailureReason.Status -> reason.status >= 500 || reason.status == 408 || reason.status == 429
                    FailureReason.Forbidden -> false
                }
            }
        }
    }
