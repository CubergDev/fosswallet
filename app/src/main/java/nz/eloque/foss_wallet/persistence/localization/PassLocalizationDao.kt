package nz.eloque.foss_wallet.persistence.localization

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import nz.eloque.foss_wallet.model.PassLocalization

@Dao
interface PassLocalizationDao {
    @Query("SELECT * FROM localization")
    fun all(): Flow<List<PassLocalization>>

    @Query("DELETE FROM localization WHERE passId=:passId")
    suspend fun deleteByPassId(passId: String)

    @Upsert
    suspend fun insert(localization: PassLocalization): Long
}
