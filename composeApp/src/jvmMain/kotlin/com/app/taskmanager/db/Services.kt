package com.app.taskmanager.db

import com.app.taskmanager.db.Database.getConnection
import java.sql.SQLException
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDateTime

data class Project(
    val id: Long,
    val name: String,
    val description: String?,
    val status: String,
    val color: String,
    val role: String? = null, // μόνο για get_user_projects
    val member_count : Int,
    val task_count :Int
){
    val roleEnum: TeamRole
        get() = TeamRole.fromString(role)
}

data class InvitationResult(
    val invitationId: Long?,
    val token: String?,
    val message: String
)

data class AcceptInvitationResult(
    val success: Boolean,
    val message: String,
    val projectId: Long?
)

data class DeclineInvitationResult(
    val success: Boolean,
    val message: String
)

data class ProjectInvitation(
    val invitationId: Long,
    val email: String,
    val sentAt: LocalDateTime,
    val status: String
)

data class UserInvitation(
    val invitationId: Long,
    val projectId: Long,
    val projectName: String,
    val token: String,
    val sentAt: LocalDateTime,
    val status: String
)

enum class TeamRole(val label: String) {
    OWNER("Owner"),
    ADMIN("Admin"),
    MEMBER("Member"),
    REVIEWER("Reviewer");

    companion object {
        fun fromString(role: String?): TeamRole {
            return when (role?.lowercase()) {
                "owner" -> OWNER
                "admin" -> ADMIN
                "member" -> MEMBER
                "reviewer" -> REVIEWER
                else -> MEMBER // default
            }
        }
    }
}
data class ProjectMember(
    val memberId: Long,
    val userId: Long,
    val userName: String,
    val userEmail: String,
    val role: String,
    val addedAt: Instant
)

data class Task(
    val id: Long,
    val projectId: Long,
    val title: String,
    val description: String?,
    val status: TaskStatusOption,
    val dueDate: Long?,
    val assignedTo: Long?,        // Το ID ως String
    val assignedToName: String?,    // Το όνομα του assigned user
    val priority: PriorityLevel,
    val createdAt: Long,
    val updatedAt: Long,
    val created_by: Int,
    val createdByName: String?,     // Το όνομα του creator
    val labels: List<String>
)



data class LogEntry(
    val id: Long,
    val tableName: String,
    val operation: String,
    val recordId: Long,
    val oldData: String?,
    val newData: String?,
    val changedAt: Timestamp,
    val changedBy: Long?
)

enum class PriorityLevel(val label: String) {
    low("Low"),
    medium("Medium"),
    high("High")
}

enum class TaskStatusOption(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    IN_REVIEW("In Review"),
    DONE("Done")
}

class Services {


    fun changeUsername(userId: Long, newUsername: String): Pair<Boolean, String?> {
        val query = "SELECT * FROM change_username(?, ?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setString(2, newUsername)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }

        return Pair(false, "Unknown error")
    }


    fun changePassword(userId: Long, newPassword: String): Pair<Boolean, String?> {
        val query = "SELECT * FROM change_password(?, ?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setString(2, newPassword)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }
        return Pair(false, "Unknown error")
    }


    fun changeEmail(userId: Long, newEmail: String): Pair<Boolean, String?> {
        val query = "SELECT * FROM change_email(?, ?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setString(2, newEmail)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }
        return Pair(false, "Unknown error")
    }

    fun deleteAccount(userId: Long): Boolean {
        return try {
            val sql = "SELECT delete_user(?)"
            getConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeQuery().use { rs ->
                        val result = if (rs.next()) rs.getBoolean(1) else false
                        println("deleteAccount: userId=$userId, success=$result") // debug
                        result
                    }
                }
            }
        } catch (e: java.sql.SQLException) {
            // Αν είναι SQLException, τυπώνουμε και SQLState
            println("deleteAccount: SQLException deleting user $userId")
            println("Message: ${e.message}")
            println("SQLState: ${e.sqlState}")
            println("ErrorCode: ${e.errorCode}")
            e.printStackTrace()
            false
        } catch (e: Exception) {
            // Για οποιοδήποτε άλλο Exception
            println("deleteAccount: Exception deleting user $userId: ${e.message}")
            e.printStackTrace()
            false
        }
    }


    fun createProject(
        userId: Long,
        name: String,
        description: String?,
        status: String,
        color: String
    ): Pair<Boolean, Long?> {
        val query = "SELECT create_project(?, ?, ?, ?, ?) AS project_id"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setString(2, name)
                stmt.setString(3, description)
                stmt.setString(4, status)
                stmt.setString(5, color)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val projectId = rs.getLong("project_id")
                        return Pair(true, projectId)
                    }
                }
            }
        }
        return Pair(false, null)
    }

    fun getUserProjects(userId: Long): List<Project> {
        val projects = mutableListOf<Project>()
        val query = "SELECT * FROM get_user_projects(?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        projects.add(
                            Project(
                                id = rs.getLong("project_id"),
                                name = rs.getString("project_name"),
                                description = rs.getString("project_description"),
                                status = rs.getString("project_status"),
                                color = rs.getString("project_color"),
                                role = rs.getString("role"),
                                member_count = rs.getInt("member_count"),
                                task_count = rs.getInt("task_count")
                            )
                        )
                    }
                }
            }
        }
        return projects
    }


    fun getProjectMembers(projectId: Long): List<ProjectMember> {
        val members = mutableListOf<ProjectMember>()
        val query = "SELECT * FROM get_project_members(?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, projectId)
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        members.add(
                            ProjectMember(
                                memberId = rs.getLong("member_id"),
                                userId = rs.getLong("user_id"),
                                userName = rs.getString("user_name"),
                                userEmail = rs.getString("user_email"),
                                role = rs.getString("role"),
                                addedAt = rs.getTimestamp("added_at").toInstant()
                            )
                        )
                    }
                }
            }
        }

        return members
    }

    // Updated getProjectTasks
    fun getProjectTasks(projectId: Long): List<Task> {
        val query = "SELECT * FROM get_project_tasks(?)"
        val tasks = mutableListOf<Task>()

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, projectId)

                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val labels = rs.getString("label")?.split(",")?.map { it.trim() } ?: emptyList()

                        tasks.add(
                            Task(
                                id = rs.getLong("id"),
                                projectId = rs.getLong("project_id"),
                                title = rs.getString("title"),
                                description = rs.getString("description"),
                                status = TaskStatusOption.valueOf(rs.getString("status")),
                                dueDate = rs.getDate("due_date")?.time,
                                assignedTo = rs.getLong("assigned_to_id"),
                                assignedToName = rs.getString("assigned_to_name"),
                                priority = PriorityLevel.valueOf(rs.getString("priority")),
                                createdAt = rs.getTimestamp("created_at").time,
                                updatedAt = rs.getTimestamp("updated_at").time,
                                created_by = rs.getInt("created_by_id"),
                                createdByName = rs.getString("created_by_name"),
                                labels = labels
                            )
                        )
                    }
                }
            }
        }

        return tasks
    }

    // Updated createTask
    fun createTask(
        projectId: Long,
        title: String,
        description: String,
        status: TaskStatusOption,
        priority: PriorityLevel,
        createdById: Long,
        assignedToId: Long? = null,
        dueDate: Long? = null,
        label: String? = null
    ): Task {
        val query = "SELECT * FROM create_task(?, ?, ?, ?::VARCHAR, ?::VARCHAR, ?, ?, ?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, projectId)
                stmt.setString(2, title)
                stmt.setString(3, description)
                stmt.setString(4, status.name)
                stmt.setString(5, priority.name)
                stmt.setLong(6, createdById)

                if (assignedToId != null) {
                    stmt.setLong(7, assignedToId)
                } else {
                    stmt.setNull(7, java.sql.Types.BIGINT)
                }

                if (dueDate != null) {
                    stmt.setDate(8, java.sql.Date(dueDate))
                } else {
                    stmt.setNull(8, java.sql.Types.DATE)
                }

                stmt.setString(9, label)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val labels = rs.getString("label")?.split(",")?.map { it.trim() } ?: emptyList()

                        return Task(
                            id = rs.getLong("id"),
                            projectId = rs.getLong("project_id"),
                            title = rs.getString("title"),
                            description = rs.getString("description"),
                            status = TaskStatusOption.valueOf(rs.getString("status")),
                            dueDate = rs.getDate("due_date")?.time,
                            assignedTo = rs.getLong("assigned_to_id"),
                            assignedToName = rs.getString("assigned_to_name"),
                            priority = PriorityLevel.valueOf(rs.getString("priority")),
                            createdAt = rs.getTimestamp("created_at").time,
                            updatedAt = rs.getTimestamp("updated_at").time,
                            created_by = rs.getInt("created_by_id"),
                            createdByName = rs.getString("created_by_name"),
                            labels = labels
                        )
                    } else {
                        throw SQLException("Failed to create task")
                    }
                }
            }
        }
    }

    fun updateTaskStatus(
        taskId: Long,
        newStatus: TaskStatusOption,
        updatedById: Long
    ): Task {
        val query = "SELECT * FROM update_task_status(?, ?::VARCHAR, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, taskId)
                stmt.setString(2, newStatus.name)
                stmt.setLong(3, updatedById)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val labels = rs.getString("label")?.split(",")?.map { it.trim() } ?: emptyList()

                        return Task(
                            id = rs.getLong("id"),
                            projectId = rs.getLong("project_id"),
                            title = rs.getString("title"),
                            description = rs.getString("description"),
                            status = TaskStatusOption.valueOf(rs.getString("status")),
                            dueDate = rs.getDate("due_date")?.time,
                            assignedTo = rs.getLong("assigned_to_id"),
                            assignedToName = rs.getString("assigned_to_name"),
                            priority = PriorityLevel.valueOf(rs.getString("priority")),
                            createdAt = rs.getTimestamp("created_at").time,
                            updatedAt = rs.getTimestamp("updated_at").time,
                            created_by = rs.getInt("created_by_id"),
                            createdByName = rs.getString("created_by_name"),
                            labels = labels
                        )
                    } else {
                        throw SQLException("Failed to update task status")
                    }
                }
            }
        }
    }

    fun createInvitation(
        projectId: Long,
        email: String,
        invitedBy: Long
    ): InvitationResult {
        return getConnection().use { conn ->
            val sql = "SELECT * FROM create_invitation(?, ?, ?)"

            conn.prepareStatement(sql).use { stmt ->
                stmt.setLong(1, projectId)
                stmt.setString(2, email)
                stmt.setLong(3, invitedBy)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        InvitationResult(
                            invitationId = rs.getObject("invitation_id") as? Long,
                            token = rs.getString("token"),
                            message = rs.getString("message")
                        )
                    } else {
                        InvitationResult(null, null, "Failed to create invitation")
                    }
                }
            }
        }
    }

    /**
     * Αποδοχή πρόσκλησης
     */
    fun acceptInvitation(
        token: String,
        userId: Long
    ): AcceptInvitationResult {
        return getConnection().use { conn ->
            val sql = "SELECT * FROM accept_invitation(?, ?)"

            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, token)
                stmt.setLong(2, userId)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        AcceptInvitationResult(
                            success = rs.getBoolean("success"),
                            message = rs.getString("message"),
                            projectId = rs.getObject("project_id") as? Long
                        )
                    } else {
                        AcceptInvitationResult(
                            success = false,
                            message = "Failed to accept invitation",
                            projectId = null
                        )
                    }
                }
            }
        }
    }

    /**
     * Απόρριψη πρόσκλησης
     */
    fun declineInvitation(
        token: String,
        userId: Long? = null
    ): DeclineInvitationResult {
        return getConnection().use { conn ->
            val sql = "SELECT * FROM decline_invitation(?, ?)"

            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, token)
                if (userId != null) {
                    stmt.setLong(2, userId)
                } else {
                    stmt.setNull(2, java.sql.Types.BIGINT)
                }

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        DeclineInvitationResult(
                            success = rs.getBoolean("success"),
                            message = rs.getString("message")
                        )
                    } else {
                        DeclineInvitationResult(
                            success = false,
                            message = "Failed to decline invitation"
                        )
                    }
                }
            }
        }
    }

    /**
     * Λήψη όλων των invitations ενός project
     */
    fun getProjectInvitations(projectId: Long): List<ProjectInvitation> {
        return getConnection().use { conn ->
            val sql = "SELECT * FROM get_project_invitations(?)"
            val invitations = mutableListOf<ProjectInvitation>()

            conn.prepareStatement(sql).use { stmt ->
                stmt.setLong(1, projectId)

                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        invitations.add(
                            ProjectInvitation(
                                invitationId = rs.getLong("invitation_id"),
                                email = rs.getString("email"),
                                sentAt = rs.getTimestamp("sent_at").toLocalDateTime(),
                                status = rs.getString("status")
                            )
                        )
                    }
                }
            }

            invitations
        }
    }

    /**
     * Λήψη των invitations ενός χρήστη
     */
    fun getUserInvitations(email: String): List<UserInvitation> {
        return getConnection().use { conn ->
            val sql = "SELECT * FROM get_user_invitations(?)"
            val invitations = mutableListOf<UserInvitation>()

            conn.prepareStatement(sql).use { stmt ->
                stmt.setString(1, email)

                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        val status = rs.getString("status")
                        // Φιλτράρουμε μόνο τα pending
                        if (status == "pending") {
                            invitations.add(
                                UserInvitation(
                                    invitationId = rs.getLong("invitation_id"),
                                    projectId = rs.getLong("project_id"),
                                    projectName = rs.getString("project_name"),
                                    token = rs.getString("token"),
                                    sentAt = rs.getTimestamp("sent_at").toLocalDateTime(),
                                    status = status
                                )
                            )
                        }
                    }
                }
            }

            invitations
        }
    }

    fun changeMemberRole(
        actingUserId: Long,
        targetUserId: Long,
        projectId: Long,
        newRole: String
    ): Pair<Boolean, String?> {
        val query = "SELECT * FROM change_member_role(?, ?, ?, ?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, actingUserId)
                stmt.setLong(2, targetUserId)
                stmt.setLong(3, projectId)
                stmt.setString(4, newRole)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success") // θα πρέπει να τροποποιήσεις το PostgreSQL function να επιστρέφει boolean και text
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }
        return Pair(false, "Unknown error")
    }


    fun kickMember(
        actingUserId: Long,
        targetUserId: Long,
        projectId: Long
    ): Pair<Boolean, String?> {
        val query = "SELECT * FROM kick_member(?, ?, ?)"
        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, actingUserId)
                stmt.setLong(2, targetUserId)
                stmt.setLong(3, projectId)
                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                    println(rs)
                }
            }
        }
        return Pair(false, "Unknown error")
    }

    fun changeProjectName(userId: Long, projectId: Long, newName: String): Pair<Boolean, String?> {
        val query = "SELECT * FROM change_project_name(?, ?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setLong(2, projectId)
                stmt.setString(3, newName)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }

        return Pair(false, "Unknown error")
    }

    fun deleteProject(userId: Long, projectId: Long): Pair<Boolean, String?> {
        val query = "SELECT * FROM delete_project(?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setLong(2, projectId)

                stmt.executeQuery().use { rs ->
                    if (rs.next()) {
                        val success = rs.getBoolean("p_success")
                        val error = rs.getString("p_error_message")
                        return Pair(success, error)
                    }
                }
            }
        }

        return Pair(false, "Unknown error")
    }



    fun deleteTask(taskId: Long, userId: Long) {
        getConnection().use { conn ->
            conn.prepareCall("SELECT delete_task_if_member(?, ?)").use { stmt ->
                stmt.setLong(1, taskId)
                stmt.setLong(2, userId)
                stmt.execute()
            }
        }
    }




    fun leaveTeam(userId: Long, projectId: Long): Boolean {
        val query = "SELECT leave_team(?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(query).use { stmt ->
                stmt.setLong(1, userId)
                stmt.setLong(2, projectId)

                val rs = stmt.executeQuery()
                return if (rs.next()) {
                    true
                } else {
                    false
                }
            }
        }
    }


    fun archiveProject(userId: Long, projectId: Long): Boolean {
        val sql = "SELECT archive_project(?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { stmt ->
                stmt.setLong(1, projectId)
                stmt.setLong(2, userId)

                stmt.executeQuery().use { rs ->
                    return if (rs.next()) {
                        rs.getBoolean(1)
                    } else {
                        false
                    }
                }
            }
        }
    }

    fun unarchiveProject(userId: Long, projectId: Long): Boolean {
        val sql = "SELECT unarchive_project(?, ?)"

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { stmt ->
                stmt.setLong(1, projectId)
                stmt.setLong(2, userId)

                stmt.executeQuery().use { rs ->
                    return if (rs.next()) {
                        rs.getBoolean(1)
                    } else {
                        false
                    }
                }
            }
        }
    }


    fun getLogs(): List<LogEntry> {
        val sql = "SELECT * FROM get_logs()"
        val logs = mutableListOf<LogEntry>()

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { stmt ->
                stmt.executeQuery().use { rs ->
                    while (rs.next()) {
                        logs.add(
                            LogEntry(
                                id = rs.getLong("id"),
                                tableName = rs.getString("table_name"),
                                operation = rs.getString("operation"),
                                recordId = rs.getLong("record_id"),
                                oldData = rs.getString("old_data"),
                                newData = rs.getString("new_data"),
                                changedAt = rs.getTimestamp("changed_at"),
                                changedBy = rs.getLong("changed_by").takeIf { !rs.wasNull() }
                            )
                        )
                    }
                }
            }
        }
        return logs
    }


}

