package com.example.pc2calderon24100471

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class RatesResponse(
    val result: String,
    val base_code: String,
    val conversion_rates: Map<String, Double>
)

interface RatesApiService {
    @GET("v6/{apiKey}/latest/{baseCode}")
    suspend fun getRates(
        @Path("apiKey") apiKey: String,
        @Path("baseCode") baseCode: String
    ): RatesResponse
}

object RatesApi {
    private const val API_KEY = "0d09c2859c94141975dad009"
    private const val BASE_URL = "https://v6.exchangerate-api.com/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val service = retrofit.create(RatesApiService::class.java)

    suspend fun obtenerTasas(monedaBase: String = "USD"): Map<String, Double> {
        val response = service.getRates(API_KEY, monedaBase)
        return response.conversion_rates
    }
}