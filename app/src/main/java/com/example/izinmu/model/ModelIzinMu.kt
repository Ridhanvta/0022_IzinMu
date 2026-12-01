package com.example.izinmu.model

import androidx.annotation.StringRes
import com.example.izinmu.R

const val MAX_EVIDENCE_BYTES = 5_242_880L

enum class Role(@StringRes val labelRes: Int) {
    MAHASISWA(R.string.role_mahasiswa),
    INSTRUKTUR(R.string.role_instruktur),
    ADMIN(R.string.role_admin),
}

enum class LeaveStatus(@StringRes val labelRes: Int) {
    DIAJUKAN(R.string.status_diajukan),
    DISETUJUI(R.string.status_disetujui),
    DITOLAK(R.string.status_ditolak),
}

enum class LeaveCategory(@StringRes val labelRes: Int) {
    SAKIT(R.string.kategori_sakit),
    AKADEMIK(R.string.kategori_akademik),
    MENDADAK(R.string.kategori_mendadak),
    KEPERLUAN_KELUARGA(R.string.kategori_keluarga),
}

enum class MappingKind(@StringRes val labelRes: Int) {
    INSTRUKTUR(R.string.mapping_instructor),
    MAHASISWA(R.string.mapping_student),
}

data class User(
    val id: String,
    val name: String,
    val identifier: String,
    val role: Role,
    val email: String = "",
    val isActive: Boolean = true,
    val isRegistered: Boolean = true,
)

data class CourseSection(
    val id: String,
    val code: String,
    val name: String,
    val classDay: String,
    val sectionCode: String = "",
) {
    val displayName: String get() = "$name • Kelas $sectionCode"
}

data class LeaveRequest(
    val id: String,
    val studentId: String,
    val studentName: String,
    val studentIdentifier: String,
    val course: CourseSection,
    val classDate: String,
    val category: LeaveCategory,
    val status: LeaveStatus,
    val submittedAt: String,
    val note: String? = null,
    val hasEvidence: Boolean = false,
    val decidedBy: String? = null,
    val decidedAt: String? = null,
)

data class Mapping(
    val id: String,
    val kind: MappingKind,
    val course: CourseSection,
    val user: User,
)

data class RegistrationResult(
    val name: String,
    val email: String,
)
