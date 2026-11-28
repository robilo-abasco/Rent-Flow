package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Renter
import kotlinx.coroutines.flow.Flow

@Dao
interface RenterDao {
    @Query("SELECT * FROM renters ORDER BY isActive DESC, unit ASC")
    fun getAllRenters(): Flow<List<Renter>>

    @Query("SELECT * FROM renters WHERE isActive = 1 ORDER BY unit ASC")
    fun getActiveRenters(): Flow<List<Renter>>

    @Query("SELECT * FROM renters WHERE id = :id")
    suspend fun getRenterById(id: Long): Renter?

    @Query("SELECT * FROM renters WHERE id = :id")
    fun getRenterFlowById(id: Long): Flow<Renter?>

    @Query("SELECT * FROM renters")
    suspend fun getAllRentersList(): List<Renter>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRenter(renter: Renter): Long

    @Update
    suspend fun updateRenter(renter: Renter)

    @Delete
    suspend fun deleteRenter(renter: Renter)

    @Query("SELECT COUNT(*) FROM renters")
    suspend fun getRenterCount(): Int
}
