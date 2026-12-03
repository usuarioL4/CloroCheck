package com.example.myapplication.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetroFitInstance {
    private val retrofit = Retrofit.Builder()
        .baseUrl("http://10.0.2.2:8080/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    val medicionApi: MedicionApiService =
        retrofit.create(MedicionApiService::class.java)
    val alertaApi: AlertaApiService =
        retrofit.create(AlertaApiService::class.java)
}