package com.example.izinmu.repositori

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import com.example.izinmu.BuildConfig
import com.example.izinmu.R
import com.example.izinmu.model.CourseSection
import com.example.izinmu.model.LeaveCategory
import com.example.izinmu.model.LeaveRequest
import com.example.izinmu.model.LeaveStatus
import com.example.izinmu.model.MAX_EVIDENCE_BYTES
import com.example.izinmu.model.Mapping
import com.example.izinmu.model.MappingKind
import com.example.izinmu.model.RegistrationResult
import com.example.izinmu.model.Role
import com.example.izinmu.model.User
import com.example.izinmu.util.formatTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class InputPengguna(
    val name: String,
    val identityNo: String,
    val email: String,
    val password: String,
    val role: Role,
)

class KesalahanApi(
    override val message: String,
    val code: String? = null,
) : Exception(message)

interface RepositoriIzinMu {
    suspend fun register(
        identityNo: String,
        email: String,
        password: String,
    ): RegistrationResult

    suspend fun login(email: String, password: String): User
    suspend fun sesiTersimpan(): User?
    suspend fun logout()

    suspend fun courses(query: String = ""): List<CourseSection>
    suspend fun requests(query: String = ""): List<LeaveRequest>
    suspend fun requestDetail(id: String): LeaveRequest
    suspend fun evidence(id: String): ByteArray

    suspend fun simpanPengajuan(
        id: String?,
        courseSectionId: String?,
        classDate: String?,
        category: LeaveCategory?,
        evidenceUri: String?,
    ): LeaveRequest

    suspend fun deleteRequest(id: String)
    suspend fun decideRequest(id: String, status: LeaveStatus, note: String): LeaveRequest

    suspend fun users(query: String = ""): List<User>
    suspend fun createUser(input: InputPengguna): User
    suspend fun updateUser(
        id: String,
        name: String?,
        identityNo: String?,
        email: String?,
        role: Role?,
        active: Boolean?,
    ): User

    suspend fun deleteUser(id: String): Boolean

    suspend fun importCsv(kind: String, uri: String)

    suspend fun mappings(kind: MappingKind, query: String = ""): List<Mapping>
    suspend fun createMapping(kind: MappingKind, courseSectionId: String, userId: String): Mapping
    suspend fun deleteMapping(kind: MappingKind, mappingId: String)
    suspend fun todayKey(): String
}

class RestRepositoriIzinMu(
    private val context: Context,
    private val sesi: SesiIzinMu = SesiIzinMu(context),
    private val api: ApiIzinMu = PembuatApi.buat(BuildConfig.API_BASE_URL, sesi),
) : RepositoriIzinMu {

    private fun teksRes(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    override suspend fun register(
        identityNo: String,
        email: String,
        password: String,
    ): RegistrationResult = panggil {
        if (identityNo.isBlank() || email.isBlank() || password.isBlank()) {
            throw KesalahanApi(teksRes(R.string.register_incomplete))
        }
        if (!identityNo.trim().matches(Regex("^[0-9]{11}$"))) {
            throw KesalahanApi(teksRes(R.string.register_nim_length))
        }
        if (password.length < 8) {
            throw KesalahanApi(teksRes(R.string.error_password_length))
        }
        if (!email.trim().matches(Regex("^[^@\\s]+@mail\\.umy\\.ac\\.id$", RegexOption.IGNORE_CASE))) {
            throw KesalahanApi("Gunakan email @mail.umy.ac.id.")
        }
        val hasil = api.register(
            RegisterBody(
                identityNo = identityNo.trim(),
                email = email.trim(),
                password = password,
            ),
        ).data ?: throw KesalahanApi(teksRes(R.string.error_register))
        RegistrationResult(
            name = hasil.fullName,
            email = hasil.email ?: email.trim(),
        )
    }

    override suspend fun login(email: String, password: String): User = panggil {
        val auth = api.login(LoginBody(email.trim(), password)).data
            ?: throw KesalahanApi(teksRes(R.string.error_login_data))
        sesi.simpan(auth)
        auth.user.toUser()
    }

    override suspend fun sesiTersimpan(): User? {
        if (sesi.accessToken().isNullOrBlank()) return null
        return panggil {
            val data = api.me().data
            if (data == null) {
                sesi.hapus()
                null
            } else {
                data.toUser()
            }
        }
    }

    override suspend fun logout() {
        val response = panggil { api.logout() }
        if (!response.isSuccessful && response.code() != 401) throw KesalahanApi(teksRes(R.string.error_network))
        sesi.hapus()
    }

    override suspend fun courses(query: String): List<CourseSection> = panggil {
        semuaHalaman { page -> api.courses(page = page, limit = 100, query = query.ifBlank { null }) }
            .map { it.toSection(context) }
            .distinctBy { it.id }
    }

    override suspend fun requests(query: String): List<LeaveRequest> = panggil {
        semuaHalaman { page ->
            api.leaveRequests(page = page, limit = 100, query = query.ifBlank { null })
        }.map { it.toRequest(context) }
    }

    override suspend fun requestDetail(id: String): LeaveRequest = panggil {
        api.leaveRequest(id).data?.toRequest(context)
            ?: throw KesalahanApi(teksRes(R.string.error_request_missing))
    }

    override suspend fun evidence(id: String): ByteArray = panggil {
        val body = api.evidence(id)
        try {
            body.bytes()
        } finally {
            body.close()
        }
    }

    override suspend fun simpanPengajuan(
        id: String?,
        courseSectionId: String?,
        classDate: String?,
        category: LeaveCategory?,
        evidenceUri: String?,
    ): LeaveRequest = panggil {
        if (courseSectionId.isNullOrBlank()) throw KesalahanApi(teksRes(R.string.error_course_required))
        if (classDate.isNullOrBlank()) throw KesalahanApi(teksRes(R.string.error_date_required))
        val kategori = category ?: LeaveCategory.SAKIT
        val bukti = evidenceUri?.takeIf { it.isNotBlank() }?.let { partBukti(it) }

        val hasil = if (id == null) {
            if (bukti == null) throw KesalahanApi(teksRes(R.string.error_evidence_required))
            api.createLeaveRequest(
                courseSectionId = teks(courseSectionId),
                category = teks(kategori.toApi()),
                classDate = teks(classDate),
                evidence = bukti,
            ).data
        } else {
            api.updateLeaveRequest(
                id = id,
                courseSectionId = teks(courseSectionId),
                category = teks(kategori.toApi()),
                classDate = teks(classDate),
                evidence = bukti,
            ).data
        }
        hasil?.toRequest(context) ?: throw KesalahanApi(teksRes(R.string.error_save_request))
    }

    override suspend fun deleteRequest(id: String) {
        panggil {
            val respons = api.deleteLeaveRequest(id)
            if (!respons.isSuccessful) {
                throw KesalahanApi(
                    bacaPesanError(retrofit2.HttpException(respons)),
                    respons.code().toString(),
                )
            }
        }
    }

    override suspend fun decideRequest(
        id: String,
        status: LeaveStatus,
        note: String,
    ): LeaveRequest = panggil {
        val keputusan = when (status) {
            LeaveStatus.DISETUJUI -> "APPROVED"
            LeaveStatus.DITOLAK -> "REJECTED"
            LeaveStatus.DIAJUKAN -> throw KesalahanApi(teksRes(R.string.error_decision_status))
        }
        api.decide(id, DecisionBody(keputusan, note.ifBlank { null })).data?.toRequest(context)
            ?: throw KesalahanApi(teksRes(R.string.error_decision))
    }

    override suspend fun users(query: String): List<User> = panggil {
        semuaHalaman { page -> api.adminUsers(page = page, limit = 100, query = query.ifBlank { null }) }
            .map { it.toUser() }
    }

    override suspend fun createUser(input: InputPengguna): User = panggil {
        if (input.email.isBlank()) throw KesalahanApi(teksRes(R.string.error_email_required))
        if (input.password.length < 8) throw KesalahanApi(teksRes(R.string.error_password_length))
        if (input.role != Role.INSTRUKTUR) {
            throw KesalahanApi(teksRes(R.string.admin_users_role_student))
        }
        api.createUser(
            CreateUserBody(
                identityNo = input.identityNo.trim(),
                fullName = input.name.trim(),
                email = input.email.trim(),
                password = input.password,
                role = input.role.toApi(),
            ),
        ).data?.toUser() ?: throw KesalahanApi(teksRes(R.string.error_create_user))
    }

    override suspend fun updateUser(
        id: String,
        name: String?,
        identityNo: String?,
        email: String?,
        role: Role?,
        active: Boolean?,
    ): User = panggil {
        api.updateUser(
            id,
            UpdateUserBody(
                identityNo = null,
                fullName = name?.trim()?.ifBlank { null },
                email = email?.trim()?.ifBlank { null },
                role = null,
                isActive = active,
            ),
        ).data?.toUser() ?: throw KesalahanApi(teksRes(R.string.error_update_user))
    }

    override suspend fun deleteUser(id: String): Boolean = panggil {
        val hasil = api.deleteUser(id).data ?: throw KesalahanApi(teksRes(R.string.error_delete_user))
        hasil.deleted
    }

    override suspend fun importCsv(kind: String, uri: String) {
        panggil {
            val resolver = context.contentResolver
            val source = Uri.parse(uri)
            val name = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: "data.csv"
            if (!name.endsWith(".csv", ignoreCase = true)) throw KesalahanApi("Pilih file CSV.")
            val bytes = resolver.openInputStream(source)?.use { it.readNBytesLimited() }
                ?: throw KesalahanApi("File CSV tidak dapat dibaca.")
            api.importCsv(kind, MultipartBody.Part.createFormData("file", name,
                bytes.toRequestBody("text/csv".toMediaType())))
        }
    }

    override suspend fun mappings(kind: MappingKind, query: String): List<Mapping> = panggil {
        semuaHalaman { page ->
            api.mappings(
                kind = kind.toApi(),
                page = page,
                limit = 100,
                query = query.ifBlank { null },
            )
        }.map { it.toMapping(kind, context) }
    }

    override suspend fun createMapping(
        kind: MappingKind,
        courseSectionId: String,
        userId: String,
    ): Mapping = panggil {
        if (kind != MappingKind.INSTRUKTUR) throw KesalahanApi("Pemetaan mahasiswa dilakukan melalui CSV KRS.")
        val userIdNumber = userId.toLongOrNull() ?: throw KesalahanApi("Pilih Instruktur.")
        val section = api.assignInstructor(courseSectionId, AssignmentBody(userIdNumber)).data
            ?: throw KesalahanApi("Penugasan tidak dapat disimpan.")
        Mapping(courseSectionId, kind, section.toSection(context), User(userId, "", "", Role.INSTRUKTUR))
    }

    override suspend fun deleteMapping(kind: MappingKind, mappingId: String) {
        panggil {
            if (kind != MappingKind.INSTRUKTUR) throw KesalahanApi("Pemetaan mahasiswa dikelola melalui CSV KRS.")
            val response = api.deleteAssignment(mappingId)
            if (!response.isSuccessful) throw KesalahanApi("Penugasan tidak dapat dihapus.")
        }
    }

    override suspend fun todayKey(): String {
        val dariServer = runCatching { api.serverTime().data?.serverDate }.getOrNull()
        if (!dariServer.isNullOrBlank()) return dariServer
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        return formatter.format(Date())
    }

    private suspend fun <T> semuaHalaman(
        ambil: suspend (Int) -> ApiDaftar<T>,
    ): List<T> = withContext(Dispatchers.IO) {
        val hasil = mutableListOf<T>()
        var halaman = 1
        var totalHalaman = 1
        do {
            val jawaban = ambil(halaman)
            hasil += jawaban.data
            totalHalaman = jawaban.meta?.totalPages ?: 1
            halaman++
        } while (halaman <= totalHalaman)
        hasil
    }

    private suspend fun <T> panggil(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: KesalahanApi) {
            throw e
        } catch (e: HttpException) {
            val pesan = bacaPesanError(e)
            if (e.code() == 401) sesi.hapus()
            throw KesalahanApi(pesan, e.code().toString())
        } catch (e: IOException) {
            throw KesalahanApi(teksRes(R.string.error_network))
        } catch (e: IllegalStateException) {
            throw KesalahanApi(e.message ?: teksRes(R.string.error_generic, 0))
        }
    }

    private fun bacaPesanError(e: HttpException): String {
        val mentah = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val isi = runCatching {
            com.google.gson.Gson().fromJson(mentah, ApiErrorEnvelope::class.java)
        }.getOrNull()
        val pesan = isi?.error?.message
        if (!pesan.isNullOrBlank()) return pesan + rincianKesalahan(isi?.error?.details)
        return when (e.code()) {
            400 -> teksRes(R.string.error_validation)
            401 -> teksRes(R.string.error_unauthorized)
            403 -> teksRes(R.string.error_forbidden)
            404 -> teksRes(R.string.error_not_found)
            409 -> teksRes(R.string.error_conflict)
            else -> teksRes(R.string.error_generic, e.code())
        }
    }

    
    private fun rincianKesalahan(details: List<ApiErrorDetail>?): String {
        val baris = details.orEmpty().take(5).mapNotNull { detail ->
            val lokasi = listOfNotNull(
                detail.row?.let { "Baris $it" },
                detail.field?.takeIf { it.isNotBlank() && it != "body" },
            ).joinToString(", ")
            val keterangan = detail.message?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (lokasi.isBlank()) keterangan else "$lokasi: $keterangan"
        }
        return if (baris.isEmpty()) "" else baris.joinToString(separator = "\n", prefix = "\n")
    }

    private fun teks(nilai: String): RequestBody =
        nilai.toRequestBody("text/plain; charset=utf-8".toMediaType())

    private fun partBukti(uriString: String): MultipartBody.Part {
        val uri = Uri.parse(uriString)
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        if (mime != "image/jpeg" && mime != "image/jpg" && mime != "image/png") {
            throw KesalahanApi(teksRes(R.string.error_evidence_type))
        }
        val nama = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
            ?: teksRes(R.string.evidence_file_name, System.currentTimeMillis())
        val bytes = resolver.openInputStream(uri)?.use { it.readNBytesLimited() }
            ?: throw KesalahanApi(teksRes(R.string.error_evidence_read))
        if (bytes.size > MAX_EVIDENCE_BYTES) {
            throw KesalahanApi(teksRes(R.string.error_evidence_size))
        }
        val body = bytes.toRequestBody(mime.toMediaType())
        return MultipartBody.Part.createFormData("evidence", nama, body)
    }
}

private fun Role.toApi(): String = when (this) {
    Role.MAHASISWA -> "STUDENT"
    Role.INSTRUKTUR -> "INSTRUCTOR"
    Role.ADMIN -> "ADMIN"
}

private fun MappingKind.toApi(): String = when (this) {
    MappingKind.INSTRUKTUR -> "instructor"
    MappingKind.MAHASISWA -> "student"
}

private fun LeaveCategory.toApi(): String = when (this) {
    LeaveCategory.SAKIT -> "SICK"
    LeaveCategory.AKADEMIK -> "ACADEMIC"
    LeaveCategory.MENDADAK -> "EMERGENCY"
    LeaveCategory.KEPERLUAN_KELUARGA -> "FAMILY"
}

private fun UserDto.toUser(): User {
    val peran = when (role.uppercase()) {
        "ADMIN", "ADMIN_TU", "ADMIN_TU_PRODI" -> Role.ADMIN
        "INSTRUCTOR", "LECTURER", "DOSEN" -> Role.INSTRUKTUR
        else -> Role.MAHASISWA
    }
    return User(
        id = userId?.toString() ?: identityNo,
        name = fullName.ifBlank { email ?: identityNo },
        identifier = identityNo,
        role = peran,
        email = email.orEmpty(),
        isActive = isActive,
        isRegistered = isRegistered,
    )
}

internal fun SectionDto.toSection(context: Context): CourseSection = CourseSection(
    id = courseSectionId?.toString().orEmpty(),
    code = courseCode,
    name = courseName,
    classDay = hariIndonesia(context, classDay),
    sectionCode = sectionCode,
)

private fun LeaveRequestDto.toRequest(context: Context): LeaveRequest {
    val mahasiswa = student?.toUser() ?: User(
        id = "",
        name = context.getString(R.string.role_mahasiswa),
        identifier = "-",
        role = Role.MAHASISWA,
    )
    val mataKuliah = courseSection?.copy(
        courseCode = course?.courseCode.orEmpty(),
        courseName = course?.courseName.orEmpty(),
    )?.toSection(context) ?: CourseSection(
        id = "",
        code = "-",
        name = context.getString(R.string.fallback_course_missing),
        classDay = "-",
    )
    return LeaveRequest(
        id = leaveRequestId?.toString().orEmpty(),
        studentId = mahasiswa.id,
        studentName = mahasiswa.name,
        studentIdentifier = mahasiswa.identifier,
        course = mataKuliah,
        classDate = classDate,
        category = when (category.uppercase()) {
            "ACADEMIC", "AKADEMIK" -> LeaveCategory.AKADEMIK
            "EMERGENCY", "URGENT", "MENDADAK" -> LeaveCategory.MENDADAK
            "FAMILY", "KEPERLUAN_KELUARGA" -> LeaveCategory.KEPERLUAN_KELUARGA
            else -> LeaveCategory.SAKIT
        },
        status = when (status.uppercase()) {
            "APPROVED", "DISETUJUI" -> LeaveStatus.DISETUJUI
            "REJECTED", "DITOLAK" -> LeaveStatus.DITOLAK
            else -> LeaveStatus.DIAJUKAN
        },
        submittedAt = formatTimestamp(submittedAt),
        note = instructorNote,
        hasEvidence = hasEvidence,
        decidedBy = reviewedBy?.fullName,
        decidedAt = reviewedAt?.let(::formatTimestamp),
    )
}

private fun MappingDto.toMapping(kind: MappingKind, context: Context): Mapping = Mapping(
    id = mappingId?.toString().orEmpty(),
    kind = kind,
    course = courseSection?.toSection(context) ?: CourseSection("", "-", "-", "-"),
    user = user?.toUser() ?: User("", "-", "-", Role.MAHASISWA),
)

private fun hariIndonesia(context: Context, hari: String?): String {
    val daftar = context.resources.getStringArray(R.array.hari_indonesia)
    val urutan = listOf(
        "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY",
    )
    val indeks = urutan.indexOf(hari?.uppercase())
    return if (indeks >= 0) daftar[indeks] else hari.orEmpty()
}

private fun java.io.InputStream.readNBytesLimited(): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val size = read(buffer)
        if (size < 0) break
        if (output.size().toLong() + size > MAX_EVIDENCE_BYTES) {
            throw KesalahanApi("Ukuran file maksimal 5 MB.")
        }
        output.write(buffer, 0, size)
    }
    return output.toByteArray()
}
