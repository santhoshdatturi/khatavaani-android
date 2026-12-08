package khatavaani.data.cloud.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface CustomersApi {
  @GET("customers")
  suspend fun listCustomers(): List<PartyDto>

  @GET("customers/search")
  suspend fun searchCustomers(@Query("query") query: String): List<PartyDto>

  @POST("customers")
  suspend fun createCustomer(@Body payload: PartyCreateDto): PartyDto

  @PATCH("customers/{customerId}")
  suspend fun updateCustomer(
    @Path("customerId") customerId: String,
    @Body payload: PartyUpdateDto,
  ): PartyDto

  @POST("customers/{customerId}/aliases")
  suspend fun addCustomerAlias(
    @Path("customerId") customerId: String,
    @Body payload: PartyAliasCreateDto,
  ): PartyDto
}
