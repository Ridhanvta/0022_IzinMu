package com.example.izinmu.repositori

data class ApiEnvelope<T>(
    val data: T? = null,
    val message: String? = null,
)

data class ApiDaftar<T>(
    val data: List<T> = emptyList(),
    val meta: ApiMeta? = null,
)

data class ApiMeta(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val totalPages: Int = 1,
)

data class ApiErrorEnvelope(val error: ApiErrorBody? = null)

data class ApiErrorBody(
    val code: String? = null,
    val message: String? = null,
    val details: List<ApiErrorDetail>? = null,
)

data class ApiErrorDetail(
    val row: Int? = null,
    val field: String? = null,
    val message: String? = null,
)

data class LoginBody(val email: String, val password: String)

data class RegisterBody(
    val identityNo: String,
    val email: String,
    val password: String,
)

data class AuthDto(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String? = null,
    val expiresIn: Long? = null,
    val user: UserDto,
)

data class RefreshBody(val refreshToken: String)

data class UserDto(
    val userId: Long? = null,
    val identityNo: String = "",
    val fullName: String = "",
    val email: String? = null,
    val role: String = "STUDENT",
    val isActive: Boolean = true,
    val isRegistered: Boolean = true,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

data class CourseDto(
    val courseId: Long? = null,
    val courseCode: String = "",
    val courseName: String = "",
)

data class SectionDto(
    val courseSectionId: Long? = null,
    val courseId: Long? = null,
    val courseCode: String = "",
    val courseName: String = "",
    val sectionCode: String = "",
    val classDay: String = "",
)

data class ImportDto(val processed: Int = 0, val kind: String = "")
data class AssignmentBody(val instructorUserId: Long)

data class LeaveRequestDto(
    val leaveRequestId: Long? = null,
    val student: UserDto? = null,
    val course: CourseDto? = null,
    val courseSection: SectionDto? = null,
    val category: String = "SICK",
    val classDate: String = "",
    val status: String = "SUBMITTED",
    val submittedAt: String? = null,
    val reviewedAt: String? = null,
    val reviewedBy: UserDto? = null,
    val instructorNote: String? = null,
    val hasEvidence: Boolean = false,
    val evidencePath: String? = null,
    val updatedAt: String? = null,
)

data class DecisionBody(val decision: String, val note: String?)

data class CreateUserBody(
    val identityNo: String,
    val fullName: String,
    val email: String,
    val password: String,
    val role: String,
)

data class UpdateUserBody(
    val identityNo: String? = null,
    val fullName: String? = null,
    val email: String? = null,
    val role: String? = null,
    val isActive: Boolean? = null,
)

data class DeleteUserDto(
    val userId: Long? = null,
    val deleted: Boolean = false,
    val isActive: Boolean = false,
)

data class MappingDto(
    val mappingId: Long? = null,
    val kind: String? = null,
    val course: CourseDto? = null,
    val courseSection: SectionDto? = null,
    val user: UserDto? = null,
    val createdAt: String? = null,
)

data class TimeDto(
    val serverTime: String? = null,
    val serverDate: String? = null,
    val timezone: String? = null,
)
