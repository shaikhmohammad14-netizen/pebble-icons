package com.pebble.icons.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface IconStyleDao {
    @Query("SELECT * FROM icon_styles ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<IconStyle>>

    @Query("SELECT * FROM icon_styles ORDER BY updatedAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 6): Flow<List<IconStyle>>

    @Query("SELECT * FROM icon_styles")
    suspend fun getAll(): List<IconStyle>

    @Query("SELECT * FROM icon_styles WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): IconStyle?

    @Query("SELECT COUNT(*) FROM icon_styles")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(style: IconStyle)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(styles: List<IconStyle>)

    @Query("UPDATE icon_styles SET isFavorite = :favorite WHERE packageName = :packageName")
    suspend fun setFavorite(packageName: String, favorite: Boolean)

    @Query("UPDATE icon_styles SET isFavorite = :favorite WHERE packageName IN (:packages)")
    suspend fun setFavorites(packages: List<String>, favorite: Boolean)

    @Query("UPDATE icon_styles SET appLabel = :newLabel, updatedAtMs = :ts WHERE packageName = :packageName")
    suspend fun rename(packageName: String, newLabel: String, ts: Long = System.currentTimeMillis())

    @Query("UPDATE icon_styles SET category = :category, updatedAtMs = :ts WHERE packageName = :packageName")
    suspend fun setCategory(packageName: String, category: String, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM icon_styles WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)

    @Query("DELETE FROM icon_styles WHERE packageName IN (:packages)")
    suspend fun deleteByPackages(packages: List<String>)

    @Query("DELETE FROM icon_styles")
    suspend fun deleteAll()
}

@Dao
interface LayerDao {
    @Query("SELECT * FROM layers WHERE ownerPackage = :packageName ORDER BY sortOrder ASC")
    suspend fun getLayersForApp(packageName: String): List<LayerEntity>

    @Query("SELECT * FROM layers ORDER BY ownerPackage ASC, sortOrder ASC")
    suspend fun getAllLayers(): List<LayerEntity>

    @Query("DELETE FROM layers WHERE ownerPackage = :packageName")
    suspend fun deleteForApp(packageName: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(layers: List<LayerEntity>)

    @Transaction
    suspend fun replaceForApp(packageName: String, layers: List<LayerEntity>) {
        deleteForApp(packageName)
        if (layers.isNotEmpty()) {
            insertAll(layers.mapIndexed { idx, l -> l.copy(id = 0, ownerPackage = packageName, sortOrder = idx) })
        }
    }
}

@Dao
interface PackDao {
    @Query("SELECT * FROM packs ORDER BY priorityOrder ASC, name ASC")
    fun observeAll(): Flow<List<PackEntity>>

    @Query("SELECT * FROM packs ORDER BY priorityOrder ASC, name ASC")
    suspend fun getAll(): List<PackEntity>

    @Query("SELECT * FROM packs WHERE packId = :packId LIMIT 1")
    suspend fun getById(packId: String): PackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: PackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(packs: List<PackEntity>)

    @Query("DELETE FROM packs WHERE packId = :packId")
    suspend fun deleteById(packId: String)

    @Query("DELETE FROM packs WHERE isZipImport = 0 AND packId NOT IN (:keepIds)")
    suspend fun pruneMissingInstalled(keepIds: List<String>)

    @Query("DELETE FROM packs WHERE isZipImport = 0")
    suspend fun deleteAllInstalled()

    @Query("UPDATE packs SET priorityOrder = :order WHERE packId = :packId")
    suspend fun updatePriority(packId: String, order: Int)
}

@Dao
interface AppliedStateDao {
    @Query("SELECT * FROM applied_state WHERE id = 1 LIMIT 1")
    fun observe(): Flow<AppliedState?>

    @Query("SELECT * FROM applied_state WHERE id = 1 LIMIT 1")
    suspend fun get(): AppliedState?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: AppliedState)
}
