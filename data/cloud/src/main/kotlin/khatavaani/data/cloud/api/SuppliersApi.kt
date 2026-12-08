package khatavaani.data.cloud.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SuppliersApi {
  @GET("suppliers")
  suspend fun listSuppliers(): List<PartyDto>

  @GET("suppliers/search")
  suspend fun searchSuppliers(@Query("query") query: String): List<PartyDto>

  @POST("suppliers")
  suspend fun createSupplier(@Body payload: PartyCreateDto): PartyDto

  @PATCH("suppliers/{supplierId}")
  suspend fun updateSupplier(
    @Path("supplierId") supplierId: String,
    @Body payload: PartyUpdateDto,
  ): PartyDto

  @POST("suppliers/{supplierId}/aliases")
  suspend fun addSupplierAlias(
    @Path("supplierId") supplierId: String,
    @Body payload: PartyAliasCreateDto,
  ): PartyDto
}
