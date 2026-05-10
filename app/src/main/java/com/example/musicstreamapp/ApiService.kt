package com.example.musicstreamapp

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface ApiService {
    @GET("/api/tracks")
    suspend fun getTracks(): List<Track>

    @POST("/api/log")
    suspend fun logAction(@Body request: LogRequest)

    @GET("/api/reviews/{id}")
    suspend fun getReviews(@Path("id") trackId: Int): List<Review>

    @POST("/api/reviews")
    suspend fun submitReview(@Body request: ReviewRequest)

    @GET("/api/admin/analytics")
    suspend fun getAnalytics(): List<AnalyticsLog>

    @Multipart
    @POST("/api/upload")
    suspend fun uploadTrack(
        @Part("title") title: RequestBody,
        @Part("artist") artist: RequestBody,
        @Part("genre") genre: RequestBody,
        @Part("userId") userId: RequestBody,
        @Part file: MultipartBody.Part
    )
}