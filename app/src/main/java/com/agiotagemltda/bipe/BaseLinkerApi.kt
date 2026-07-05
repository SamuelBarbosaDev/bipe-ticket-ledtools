package com.agiotagemltda.bipe // Ajuste o pacote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Header
import retrofit2.http.POST

interface BaseLinkerApi {

    @FormUrlEncoded
    @POST("connector.php") // Endpoint base do BaseLinker [cite: 305]
    suspend fun getOrders(
        @Header("X-BLToken") token: String, // O seu token de segurança
        @Field("method") method: String = "getOrders", // O método que estamos chamando [cite: 303]
        @Field("parameters") parameters: String // Os filtros (ex: data) convertidos em JSON [cite: 304]
    ): BaseLinkerResponse

    // Padrão Singleton para instanciar o Retrofit de forma limpa
    companion object {
        private const val BASE_URL = "https://api.baselinker.com/"

        fun create(): BaseLinkerApi {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(BaseLinkerApi::class.java)
        }
    }
}