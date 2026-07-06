package com.example.bugtracker.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /*
     * For Android Emulator with a local backend, use:
     * http://10.0.2.2:8080/api/
     *
     * For a real remote backend, replace this with your API URL:
     * https://your-domain.com/api/
     */
    private const val BASE_URL = "http://10.0.2.2:8080/api/"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val issueApiService: IssueApiService by lazy {
        retrofit.create(IssueApiService::class.java)
    }
}