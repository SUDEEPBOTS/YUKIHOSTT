package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class YukiRepository(private val context: Context) {
    private val db = Room.databaseBuilder(
        context.applicationContext,
        YukiDatabase::class.java,
        "yuki_host_database.db"
    ).build()

    val dao = db.yukiDao()

    // Exposed Reactive Streams
    val allServers: Flow<List<ServerInstance>> = dao.getAllServers()
    val allTeams: Flow<List<Team>> = dao.getAllTeams()
    val allUserProfiles: Flow<List<UserProfile>> = dao.getAllUserProfiles()
    val allInviteLinks: Flow<List<InviteLink>> = dao.getAllInviteLinks()
    val allTeamMembers: Flow<List<TeamMember>> = dao.getAllTeamMembers()

    init {
        // Prepopulate data asynchronously on first run
        CoroutineScope(Dispatchers.IO).launch {
            prepopulateIfNeeded()
        }
    }

    private suspend fun prepopulateIfNeeded() {
        val users = dao.getAllUserProfilesList()
        if (users.isEmpty()) {
            // 1. Terms & conditions accepted state
            dao.insertSetting(AppSetting("terms_accepted", "false"))

            // 2. Prepopulate active users
            // 0xFF22C55E is Green, 0xFF3B82F6 is Blue, 0xFF818CF8 is Indigo, 0xFFEC4899 is Pink, 0xFF94A3B8 is Slate Grey, 0xFFF59E0B is Orange
            val sudeepId = dao.insertUserProfile(UserProfile(name = "Sudeep (Root Owner)", role = "ROOT", avatarColorArg = 0xFF22C55E.toInt())).toInt()
            val aviId = dao.insertUserProfile(UserProfile(name = "Avi (Admin Alpha)", role = "ADMIN", avatarColorArg = 0xFF3B82F6.toInt())).toInt()
            val ronitId = dao.insertUserProfile(UserProfile(name = "Ronit (Member Alpha)", role = "MEMBER", avatarColorArg = 0xFF818CF8.toInt())).toInt()
            val amanId = dao.insertUserProfile(UserProfile(name = "Aman (Member Alpha)", role = "MEMBER", avatarColorArg = 0xFFF59E0B.toInt())).toInt()
            val preetiId = dao.insertUserProfile(UserProfile(name = "Preeti (Member Beta)", role = "MEMBER", avatarColorArg = 0xFFEC4899.toInt())).toInt()
            val guestId = dao.insertUserProfile(UserProfile(name = "Guest User (Visitor)", role = "VISITOR", avatarColorArg = 0xFF94A3B8.toInt())).toInt()

            // 3. Prepopulate teams
            val alphaTeamId = dao.insertTeam(Team(name = "Team Alpha (Main)", ownerId = sudeepId)).toInt()
            val betaTeamId = dao.insertTeam(Team(name = "Team Beta (Gold)", ownerId = sudeepId)).toInt()

            // 4. Enroll team members
            dao.insertTeamMember(TeamMember(teamId = alphaTeamId, userId = aviId))
            dao.insertTeamMember(TeamMember(teamId = alphaTeamId, userId = ronitId))
            dao.insertTeamMember(TeamMember(teamId = alphaTeamId, userId = amanId))
            dao.insertTeamMember(TeamMember(teamId = betaTeamId, userId = preetiId))

            // 5. Prepopulate sample server instances
            // Ronit owns this server + bot
            dao.insertServer(ServerInstance(
                name = "Yuki Singapore Core VPS",
                ipAddress = "139.162.23.4",
                assignedTeamId = alphaTeamId,
                cpuCount = 4,
                ramGb = 8,
                status = "ONLINE",
                botName = "Ronit Bot Pro",
                botStatus = "RUNNING",
                ownerUserId = ronitId
            ))

            // Aman owns this server + bot on the SAME team
            dao.insertServer(ServerInstance(
                name = "Tokyo Neon Anime Node",
                ipAddress = "139.144.11.8",
                assignedTeamId = alphaTeamId,
                cpuCount = 2,
                ramGb = 4,
                status = "ONLINE",
                botName = "Aman Anime Bot",
                botStatus = "RUNNING",
                ownerUserId = amanId
            ))

            // Sudeep owns this global beta server
            dao.insertServer(ServerInstance(
                name = "Yuki Mumbai Scale VPS",
                ipAddress = "172.104.112.55",
                assignedTeamId = betaTeamId,
                cpuCount = 8,
                ramGb = 16,
                status = "ONLINE",
                botName = "Preeti Telegram Guard",
                botStatus = "RUNNING",
                ownerUserId = preetiId
            ))

            // Global Master server
            dao.insertServer(ServerInstance(
                name = "Yuki Premium Master Node",
                ipAddress = "104.21.32.99",
                assignedTeamId = null, // Root only
                cpuCount = 16,
                ramGb = 32,
                status = "ONLINE",
                botName = "System Main API Router",
                botStatus = "RUNNING",
                ownerUserId = sudeepId
            ))

            // 6. Prepopulate invite links
            val now = System.currentTimeMillis()
            dao.insertInviteLink(InviteLink(
                code = "YUKI-ALP-9182",
                maxUses = 5,
                usedCount = 2,
                expiryTimestamp = now + (2 * 3600 * 1000), // Expiress in 2 hours
                createdTimestamp = now,
                teamId = alphaTeamId
            ))
            dao.insertInviteLink(InviteLink(
                code = "YUKI-BETA-7712",
                maxUses = 2,
                usedCount = 2, // Already fully used / expired
                expiryTimestamp = now - (1000 * 600), // Expired 10 min ago
                createdTimestamp = now - (3600 * 1000),
                teamId = betaTeamId
            ))
        }
    }

    // Terms settings
    suspend fun getTermsAccepted(): Boolean {
        return dao.getSetting("terms_accepted")?.value == "true"
    }

    suspend fun setTermsAccepted(value: Boolean) {
        dao.insertSetting(AppSetting("terms_accepted", value.toString()))
    }

    // Role-based editing restriction check with interference prevention
    suspend fun canUserEditServer(userProfile: UserProfile, server: ServerInstance): Boolean {
        if (userProfile.role == "ROOT") return true
        if (userProfile.role == "VISITOR") return false
        
        // Admin can edit any server assigned to their team
        if (userProfile.role == "ADMIN") {
            val serverTeamId = server.assignedTeamId ?: return false
            val members = dao.getMembersForTeam(serverTeamId)
            return members.any { it.userId == userProfile.id }
        }

        // Standard MEMBER: Can edit ONLY if they belong to this team AND they are the direct owner of the server
        if (userProfile.role == "MEMBER") {
            val serverTeamId = server.assignedTeamId ?: return false
            val isMemberOfTeam = dao.getMembersForTeam(serverTeamId).any { it.userId == userProfile.id }
            return isMemberOfTeam && (server.ownerUserId == userProfile.id)
        }

        return false
    }

    // Servers CRUD
    suspend fun insertServer(server: ServerInstance) {
        dao.insertServer(server)
    }

    suspend fun updateServer(server: ServerInstance) {
        dao.updateServer(server)
    }

    suspend fun deleteServer(server: ServerInstance) {
        dao.deleteServer(server)
    }

    // Teams CRUD
    suspend fun insertTeam(team: Team): Long {
        return dao.insertTeam(team)
    }

    suspend fun deleteTeam(teamId: Int) {
        dao.deleteTeam(teamId)
    }

    // Invite links operations
    suspend fun createInviteLink(teamId: Int, maxUses: Int, durationMillis: Long): InviteLink {
        val now = System.currentTimeMillis()
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val code = "YUKI-" + (1..6).map { chars.random() }.joinToString("")
        val expiry = if (durationMillis > 0) now + durationMillis else Long.MAX_VALUE
        
        val newLink = InviteLink(
            code = code,
            maxUses = maxUses,
            usedCount = 0,
            expiryTimestamp = expiry,
            createdTimestamp = now,
            teamId = teamId
        )
        val id = dao.insertInviteLink(newLink)
        return newLink.copy(id = id.toInt())
    }

    suspend fun useInviteLink(link: InviteLink): Boolean {
        if (link.usedCount >= link.maxUses || System.currentTimeMillis() > link.expiryTimestamp) {
            return false // Already expired or max runs completed
        }
        val updated = link.copy(usedCount = link.usedCount + 1)
        dao.updateInviteLink(updated)
        return true
    }

    suspend fun deleteInviteLink(id: Int) {
        dao.deleteInviteLink(id)
    }

    suspend fun createTeam(name: String, ownerId: Int): Long {
        return dao.insertTeam(Team(name = name, ownerId = ownerId))
    }

    suspend fun addMemberToTeam(teamId: Int, userId: Int) {
        dao.insertTeamMember(TeamMember(teamId = teamId, userId = userId))
    }
}
