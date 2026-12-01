package com.example.izinmu.repositori

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.PUT
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiIzinMu {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterBody): ApiEnvelope<UserDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginBody): ApiEnvelope<AuthDto>

    @GET("auth/me")
    suspend fun me(): ApiEnvelope<UserDto>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("sections")
    suspend fun courses(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("q") query: String? = null,
    ): ApiDaftar<SectionDto>

    @GET("leave-requests")
    suspend fun leaveRequests(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("q") query: String? = null,
    ): ApiDaftar<LeaveRequestDto>

    @GET("leave-requests/{id}")
    suspend fun leaveRequest(@Path("id") id: String): ApiEnvelope<LeaveRequestDto>

    @Streaming
    @GET("leave-requests/{id}/evidence")
    suspend fun evidence(@Path("id") id: String): ResponseBody

    @Multipart
    @POST("leave-requests")
    suspend fun createLeaveRequest(
        @Part("courseSectionId") courseSectionId: RequestBody,
        @Part("category") category: RequestBody,
        @Part("classDate") classDate: RequestBody,
        @Part evidence: MultipartBody.Part,
    ): ApiEnvelope<LeaveRequestDto>

    @Multipart
    @PATCH("leave-requests/{id}")
    suspend fun updateLeaveRequest(
        @Path("id") id: String,
        @Part("courseSectionId") courseSectionId: RequestBody?,
        @Part("category") category: RequestBody,
        @Part("classDate") classDate: RequestBody,
        @Part evidence: MultipartBody.Part?,
    ): ApiEnvelope<LeaveRequestDto>

    @DELETE("leave-requests/{id}")
    suspend fun deleteLeaveRequest(@Path("id") id: String): Response<Unit>

    @POST("leave-requests/{id}/decision")
    suspend fun decide(
        @Path("id") id: String,
        @Body body: DecisionBody,
    ): ApiEnvelope<LeaveRequestDto>

    @GET("admin/users")
    suspend fun adminUsers(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("q") query: String? = null,
    ): ApiDaftar<UserDto>

    @POST("admin/users")
    suspend fun createUser(@Body body: CreateUserBody): ApiEnvelope<UserDto>

    @PATCH("admin/users/{id}")
    suspend fun updateUser(
        @Path("id") id: String,
        @Body body: UpdateUserBody,
    ): ApiEnvelope<UserDto>

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: String): ApiEnvelope<DeleteUserDto>

    @Multipart
    @POST("admin/imports/{kind}")
    suspend fun importCsv(
        @Path("kind") kind: String,
        @Part file: MultipartBody.Part,
    ): ApiEnvelope<ImportDto>

    @GET("admin/mappings")
    suspend fun mappings(
        @Query("kind") kind: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("q") query: String? = null,
    ): ApiDaftar<MappingDto>

    @PUT("admin/mappings/instructor/{sectionId}")
    suspend fun assignInstructor(
        @Path("sectionId") sectionId: String,
        @Body body: AssignmentBody,
    ): ApiEnvelope<SectionDto>

    @DELETE("admin/mappings/instructor/{sectionId}")
    suspend fun deleteAssignment(@Path("sectionId") sectionId: String): Response<Unit>

    @GET("meta/time")
    suspend fun serverTime(): ApiEnvelope<TimeDto>
}
