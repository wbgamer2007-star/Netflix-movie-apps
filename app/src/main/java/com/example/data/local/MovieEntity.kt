package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Movie

@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val videoUrl: String,
    val category: String,
    val releaseYear: Int,
    val rating: String,
    val duration: String,
    val posterUrl: String,
    val isHeroBanner: Boolean
) {
    fun toMovie() = Movie(
        id = id,
        title = title,
        description = description,
        videoUrl = videoUrl,
        category = category,
        releaseYear = releaseYear,
        rating = rating,
        duration = duration,
        posterUrl = posterUrl,
        isHeroBanner = isHeroBanner
    )

    companion object {
        fun fromMovie(movie: Movie) = MovieEntity(
            id = movie.id,
            title = movie.title,
            description = movie.description,
            videoUrl = movie.videoUrl,
            category = movie.category,
            releaseYear = movie.releaseYear,
            rating = movie.rating,
            duration = movie.duration,
            posterUrl = movie.posterUrl,
            isHeroBanner = movie.isHeroBanner
        )
    }
}
