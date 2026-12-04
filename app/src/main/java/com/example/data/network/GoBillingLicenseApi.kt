package com.example.data.network

import com.example.data.model.CreateLicenseRequest
import com.example.data.model.CreateLicenseResponse
import com.example.data.model.DeleteLicenseRequest
import com.example.data.model.ExtendLicenseRequest
import com.example.data.model.ListLicensesResponse
import com.example.data.model.PingResponse
import com.example.data.model.SimpleMutationResponse
import com.example.data.model.ToggleStatusRequest
import com.example.data.model.UpdateHwidRequest
import com.example.data.model.VerifyRequest
import com.example.data.model.VerifyResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url

interface GoBillingLicenseApi {

    @GET
    suspend fun ping(@Url url: String): Response<PingResponse>

    @POST
    suspend fun create(
        @Url url: String,
        @Body request: CreateLicenseRequest,
    ): Response<CreateLicenseResponse>

    @POST
    suspend fun verify(
        @Url url: String,
        @Body request: VerifyRequest,
    ): Response<VerifyResponse>

    @GET
    suspend fun list(@Url url: String): Response<ListLicensesResponse>

    @POST
    suspend fun toggle(
        @Url url: String,
        @Body request: ToggleStatusRequest,
    ): Response<SimpleMutationResponse>

    @POST
    suspend fun extend(
        @Url url: String,
        @Body request: ExtendLicenseRequest,
    ): Response<SimpleMutationResponse>

    @POST
    suspend fun updateHwid(
        @Url url: String,
        @Body request: UpdateHwidRequest,
    ): Response<SimpleMutationResponse>

    @POST
    suspend fun delete(
        @Url url: String,
        @Body request: DeleteLicenseRequest,
    ): Response<SimpleMutationResponse>
}
