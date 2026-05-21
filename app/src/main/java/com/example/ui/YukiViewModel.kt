package com.example.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class YukiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = YukiRepository(application)

    // DB backed flows
    val servers: StateFlow<List<ServerInstance>> = repository.allServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teams: StateFlow<List<Team>> = repository.allTeams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userProfiles: StateFlow<List<UserProfile>> = repository.allUserProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inviteLinks: StateFlow<List<InviteLink>> = repository.allInviteLinks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teamMembers: StateFlow<List<TeamMember>> = repository.allTeamMembers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI state
    var selectedProfile by mutableStateOf<UserProfile?>(null)
        private set

    var isTermsAccepted by mutableStateOf(false)
        private set

    var showTermsDialog by mutableStateOf(false)
        private set

    var notificationPermissionGranted by mutableStateOf(false)
        private set

    var snackbarMessage by mutableStateOf<String?>(null)
        private set

    var showSuccessMessage by mutableStateOf<String?>(null)
        private set

    var isOnline by mutableStateOf(true)
        private set

    fun toggleOnlineState() {
        isOnline = !isOnline
        if (isOnline) {
            triggerSuccess("🚀 Live Sync Engaged: Connected to YukiHost Central Cloud Console.")
        } else {
            triggerError("🔌 Local Mode Auto-Enabled: Disconnected from sync loop. SQLite local snapshot isolated.")
        }
    }

    init {
        checkTermsState()
        observeProfiles()
    }

    private fun checkTermsState() {
        viewModelScope.launch {
            val accepted = repository.getTermsAccepted()
            isTermsAccepted = accepted
            showTermsDialog = !accepted
        }
    }

    private fun observeProfiles() {
        // Automatically default our logged-in identity to Sudeep (Root Owner)
        viewModelScope.launch {
            repository.allUserProfiles.collect { profiles ->
                if (profiles.isNotEmpty() && selectedProfile == null) {
                    selectedProfile = profiles.firstOrNull { it.role == "ROOT" } ?: profiles.first()
                }
            }
        }
    }

    fun acceptTerms(dontShowAgain: Boolean) {
        viewModelScope.launch {
            if (dontShowAgain) {
                repository.setTermsAccepted(true)
                isTermsAccepted = true
            }
            showTermsDialog = false
            triggerSuccess("Terms & Conditions accepted. Welcome Sudeep Owner!")
        }
    }

    fun setNotificationPermission(granted: Boolean) {
        notificationPermissionGranted = granted
    }

    fun selectUserProfile(profile: UserProfile) {
        selectedProfile = profile
        triggerSuccess("Switched perspective to: ${profile.name} (${profile.role})")
    }

    // Server power states
    fun toggleServerPower(server: ServerInstance) {
        val user = selectedProfile ?: return
        viewModelScope.launch {
            if (repository.canUserEditServer(user, server)) {
                val nextStatus = when (server.status) {
                    "ONLINE" -> "OFFLINE"
                    "OFFLINE" -> "RESTARTING"
                    else -> "ONLINE"
                }
                repository.updateServer(server.copy(status = nextStatus))
                triggerSuccess("${server.name} power state switched to $nextStatus")
            } else {
                if (user.role == "MEMBER" && server.ownerUserId != user.id) {
                    val ownerName = userProfiles.value.firstOrNull { it.id == server.ownerUserId }?.name ?: "another member"
                    triggerError("🛡️ Interference Blocked: '${user.name}' cannot alter VPS '${server.name}' owned by '$ownerName'!")
                } else {
                    triggerError("Permission Denied: ${user.name} has no authorized access to edit ${server.name}!")
                }
            }
        }
    }

    // Bot tamper-proof check
    fun toggleServerBot(server: ServerInstance) {
        val user = selectedProfile ?: return
        viewModelScope.launch {
            if (repository.canUserEditServer(user, server)) {
                val nextStatus = if (server.botStatus == "RUNNING") "STOPPED" else "RUNNING"
                repository.updateServer(server.copy(botStatus = nextStatus))
                triggerSuccess("Bot '${server.botName}' is now $nextStatus")
            } else {
                if (user.role == "MEMBER" && server.ownerUserId != user.id) {
                    val ownerName = userProfiles.value.firstOrNull { it.id == server.ownerUserId }?.name ?: "another member"
                    triggerError("🛡️ Tamper Alert! Bot '${server.botName}' is locked. Member '${user.name}' cannot touch '$ownerName''s bots!")
                } else {
                    triggerError("Permission Denied! Member '${user.name}' has no permission to edit '${server.botName}' on Team ${getTeamName(server.assignedTeamId)}.")
                }
            }
        }
    }

    // Edit server details
    fun updateServerDetails(server: ServerInstance, name: String, ip: String, cpu: Int, ram: Int, teamId: Int?, botName: String) {
        val user = selectedProfile ?: return
        viewModelScope.launch {
            if (repository.canUserEditServer(user, server)) {
                repository.updateServer(server.copy(
                    name = name,
                    ipAddress = ip,
                    cpuCount = cpu,
                    ramGb = ram,
                    assignedTeamId = teamId,
                    botName = botName
                ))
                triggerSuccess("Server '${name}' edited successfully.")
            } else {
                if (user.role == "MEMBER" && server.ownerUserId != user.id) {
                    triggerError("🛡️ Configuration Locked: Standard members are forbidden from editing other members' server credentials.")
                } else {
                    triggerError("Permission Denied! You are unable to edit server details for security reasons.")
                }
            }
        }
    }

    // Create server instance
    fun createServer(name: String, ipAddress: String, cpu: Int, ram: Int, teamId: Int?, botName: String) {
        val user = selectedProfile ?: return
        if (user.role != "ROOT" && user.role != "ADMIN") {
            triggerError("Only Roots/Admins may add server VPS instances!")
            return
        }
        viewModelScope.launch {
            repository.insertServer(ServerInstance(
                name = name,
                ipAddress = ipAddress,
                assignedTeamId = teamId,
                cpuCount = cpu,
                ramGb = ram,
                status = "ONLINE",
                botName = botName,
                botStatus = "STOPPED",
                ownerUserId = user.id
            ))
            triggerSuccess("VPS node '$name' registered successfully.")
        }
    }

    // Delete server instance
    fun deleteServer(server: ServerInstance) {
        val user = selectedProfile ?: return
        if (user.role != "ROOT") {
            triggerError("Permission Denied! Only Sudeep Root can decommission a host server.")
            return
        }
        viewModelScope.launch {
            repository.deleteServer(server)
            triggerSuccess("Host server ${server.name} successfully decommissioned.")
        }
    }

    // Invite Links Create
    fun generateInviteLink(teamId: Int, maxUses: Int, expiryMinutes: Int) {
        val user = selectedProfile ?: return
        if (user.role != "ROOT" && user.role != "ADMIN") {
            triggerError("Permission Denied! Standard members cannot create team invite tokens.")
            return
        }
        val durationMillis = expiryMinutes.toLong() * 60 * 1000
        viewModelScope.launch {
            val link = repository.createInviteLink(teamId, maxUses, durationMillis)
            triggerSuccess("New Invite Link '${link.code}' generated specifically for team.")
        }
    }

    // Simulates someone using/clicking the generated invite link
    fun simulateRedeemInvite(link: InviteLink) {
        viewModelScope.launch {
            val success = repository.useInviteLink(link)
            if (success) {
                // If it belongs to a team, let's enroll our guest user to that team to show it works!
                val profiles = userProfiles.value
                val guest = profiles.firstOrNull { it.role == "VISITOR" }
                if (guest != null && link.teamId > 0) {
                    repository.addMemberToTeam(link.teamId, guest.id)
                    // Temporarily upgrade Guest to MEMBER to show real reactive permission integration in UI!
                    repository.dao.insertUserProfile(guest.copy(role = "MEMBER", name = guest.name.replace("Visitor", "Enrolled Member")))
                }
                triggerSuccess("Link Reedemed! Expired check completed, team membership updated.")
            } else {
                triggerError("Invite check failed: Link has exceeded its max usage or has expired!")
            }
        }
    }

    fun deleteInviteLink(id: Int) {
        viewModelScope.launch {
            repository.deleteInviteLink(id)
            triggerSuccess("Invite code revoked.")
        }
    }

    // Team generation
    fun createTeam(name: String) {
        val user = selectedProfile ?: return
        if (user.role != "ROOT") {
            triggerError("Permission Denied! Only Sudeep Root can register virtual team networks.")
            return
        }
        viewModelScope.launch {
            repository.createTeam(name, user.id)
            triggerSuccess("Team Network '$name' established.")
        }
    }

    fun deleteTeam(teamId: Int) {
        val user = selectedProfile ?: return
        if (user.role != "ROOT") {
            triggerError("Permission Denied! Root access required to delete teams.")
            return
        }
        viewModelScope.launch {
            repository.deleteTeam(teamId)
            triggerSuccess("Team network deleted.")
        }
    }

    // Error and Success Toast triggers
    fun dismissSnackbar() {
        snackbarMessage = null
    }

    fun dismissSuccess() {
        showSuccessMessage = null
    }

    private fun triggerError(msg: String) {
        snackbarMessage = msg
    }

    private fun triggerSuccess(msg: String) {
        showSuccessMessage = msg
    }

    // Helper functions
    fun getTeamName(teamId: Int?): String {
        if (teamId == null) return "Root (Global Network)"
        val matchingTeam = teams.value.firstOrNull { it.id == teamId }
        return matchingTeam?.name ?: "Team Network Alpha"
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(YukiViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return YukiViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
