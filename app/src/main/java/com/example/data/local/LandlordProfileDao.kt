package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.LandlordProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface LandlordProfileDao {
    @Query("SELECT * FROM landlord_profile WHERE id = 1 LIMIT 1")
    fun getProfileFlow(): Flow<LandlordProfile?>

    @Query("SELECT * FROM landlord_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfile(): LandlordProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: LandlordProfile)

    @Update
    suspend fun updateProfile(profile: LandlordProfile)
}
