package com.example.musicstreamapp

data class Track(
    val id: Int,
    val title: String,
    val artist: String,
    val genre: String,
    val url: String
)

data class LogRequest(
    val trackId: Int,
    val userId: Int,
    val action: String
)

data class ReviewRequest(
    val trackId: Int,
    val userId: Int,
    val text: String
)

data class Review(
    val id: Int,
    val trackId: Int,
    val userId: Int,
    val username: String,
    val text: String,
    val date: String
)

data class AnalyticsLog(
    val trackId: Int,
    val userId: Int,
    val action: String,
    val timestamp: String,
    val username: String,
    val trackTitle: String
)