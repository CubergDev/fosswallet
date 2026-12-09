package nz.eloque.foss_wallet.persistence.localization

import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow
import nz.eloque.foss_wallet.model.PassLocalization

class PassLocalizationRepository
    @Inject
    constructor(
        private val localizationDao: PassLocalizationDao,
    ) {
        fun all(): Flow<List<PassLocalization>> = localizationDao.all()

        suspend fun deleteByPassId(passId: String) = localizationDao.deleteByPassId(passId)

        suspend fun insert(localization: PassLocalization): Long = localizationDao.insert(localization)
    }
