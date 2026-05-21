package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Database Entities ---

@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "teams")
data class Team(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val ownerId: Int
)

@Entity(tableName = "user_profiles")
data class UserProfile(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val role: String, // "ROOT", "ADMIN", "MEMBER", "VISITOR"
    val avatarColorArg: Int // Int reference to compose color
)

@Entity(
    tableName = "team_members",
    primaryKeys = ["teamId", "userId"]
)
data class TeamMember(
    val teamId: Int,
    val userId: Int
)

@Entity(tableName = "servers")
data class ServerInstance(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val ipAddress: String,
    val assignedTeamId: Int?, // Safe grouping: if null, owned globally or root-only
    val cpuCount: Int,
    val ramGb: Int,
    val status: String, // "ONLINE", "OFFLINE", "RESTARTING"
    val botName: String,
    val botStatus: String, // "RUNNING", "STOPPED"
    val ownerUserId: Int
)

@Entity(tableName = "invite_links")
data class InviteLink(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val code: String,
    val maxUses: Int,
    val usedCount: Int,
    val expiryTimestamp: Long,
    val createdTimestamp: Long,
    val teamId: Int
)

// --- Room DAO ---

@Dao
interface YukiDao {
    // AppSettings
    @Query("SELECT * FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): AppSetting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetting(setting: AppSetting)

    // Teams
    @Query("SELECT * FROM teams")
    fun getAllTeams(): Flow<List<Team>>

    @Query("SELECT * FROM teams")
    suspend fun getAllTeamsList(): List<Team>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: Team): Long

    @Query("DELETE FROM teams WHERE id = :id")
    suspend fun deleteTeam(id: Int)

    // UserProfiles
    @Query("SELECT * FROM user_profiles")
    fun getAllUserProfiles(): Flow<List<UserProfile>>

    @Query("SELECT * FROM user_profiles")
    suspend fun getAllUserProfilesList(): List<UserProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(userProfile: UserProfile): Long

    // TeamMembers
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeamMember(teamMember: TeamMember)

    @Query("SELECT * FROM team_members WHERE teamId = :teamId")
    suspend fun getMembersForTeam(teamId: Int): List<TeamMember>

    @Query("SELECT * FROM team_members")
    suspend fun getAllTeamMembersList(): List<TeamMember>

    @Query("SELECT * FROM team_members")
    fun getAllTeamMembers(): Flow<List<TeamMember>>

    // Servers
    @Query("SELECT * FROM servers")
    fun getAllServers(): Flow<List<ServerInstance>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: ServerInstance): Long

    @Update
    suspend fun updateServer(server: ServerInstance)

    @Delete
    suspend fun deleteServer(server: ServerInstance)

    // InviteLinks
    @Query("SELECT * FROM invite_links ORDER BY createdTimestamp DESC")
    fun getAllInviteLinks(): Flow<List<InviteLink>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInviteLink(inviteLink: InviteLink): Long

    @Update
    suspend fun updateInviteLink(inviteLink: InviteLink)

    @Query("DELETE FROM invite_links WHERE id = :id")
    suspend fun deleteInviteLink(id: Int)
}

// --- AppDatabase Room Holder ---

@Database(
    entities = [
        AppSetting::class,
        Team::class,
        UserProfile::class,
        TeamMember::class,
        ServerInstance::class,
        InviteLink::class
    ],
    version = 1,
    exportSchema = false
)
abstract class YukiDatabase : RoomDatabase() {
    abstract fun yukiDao(): YukiDao
}
