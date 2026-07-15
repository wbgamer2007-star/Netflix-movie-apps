package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Movie(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val videoUrl: String = "",
    val category: String = "Trending Now",
    val releaseYear: Int = 2026,
    val rating: String = "8.5",
    val duration: String = "2h 10m",
    val posterUrl: String = "",
    val isHeroBanner: Boolean = false
)
