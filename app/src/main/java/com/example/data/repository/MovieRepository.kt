package com.example.data.repository

import com.example.data.local.MovieDao
import com.example.data.local.MovieEntity
import com.example.data.remote.CineApiService
import com.example.model.Movie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MovieRepository(
    private val apiService: CineApiService,
    private val movieDao: MovieDao
) {
    val allMoviesFlow: Flow<List<Movie>> = movieDao.getAllMoviesFlow().map { entities ->
        entities.map { it.toMovie() }
    }

    suspend fun refreshMovies() {
        try {
            val responseMap = apiService.getMovies()
            val moviesList = responseMap?.map { (key, movie) ->
                movie.copy(id = key)
            } ?: emptyList()

            if (moviesList.isNotEmpty()) {
                movieDao.clearMovies()
                movieDao.insertMovies(moviesList.map { MovieEntity.fromMovie(it) })
            } else {
                // If remote database is empty, check if we need to load fallbacks
                val cached = movieDao.getAllMovies()
                if (cached.isEmpty()) {
                    movieDao.insertMovies(getFallbackMovies().map { MovieEntity.fromMovie(it) })
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // If we are completely empty locally, load fallbacks so the app has content
            val cached = movieDao.getAllMovies()
            if (cached.isEmpty()) {
                movieDao.insertMovies(getFallbackMovies().map { MovieEntity.fromMovie(it) })
            }
            throw e
        }
    }

    suspend fun getMovieById(id: String): Movie? {
        return movieDao.getMovieById(id)?.toMovie() ?: getFallbackMovies().find { it.id == id }
    }

    private fun getFallbackMovies(): List<Movie> {
        return listOf(
            Movie(
                id = "fallback_1",
                title = "Tears of Steel",
                description = "In an obsidian sci-fi dystopian city, a group of scientists try to save the world by reconstructing a giant cybernetic mechanical weapon. A breathtaking visual exploration of liquid CGI art, neon glass reflections, and organic robotics.",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                category = "Trending Now",
                releaseYear = 2026,
                rating = "8.8",
                duration = "12m 14s",
                posterUrl = "https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?q=80&w=600&auto=format&fit=crop",
                isHeroBanner = true
            ),
            Movie(
                id = "fallback_2",
                title = "Sintel",
                description = "A lone female warrior named Sintel searches for her companion baby dragon in a desolate yet beautiful fantasy land. A timeless, emotionally gripping story of companionship, trust, and ultimate sacrifice.",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                category = "Recent Releases",
                releaseYear = 2025,
                rating = "8.2",
                duration = "14m 48s",
                posterUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?q=80&w=600&auto=format&fit=crop",
                isHeroBanner = false
            ),
            Movie(
                id = "fallback_3",
                title = "Big Buck Bunny",
                description = "A giant, friendly forest rabbit takes sweet revenge on three mischievous woodland rodents who bullied him and destroyed his favorite flowers in a hilarious series of slapstick traps.",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                category = "Top Series",
                releaseYear = 2024,
                rating = "7.9",
                duration = "9m 56s",
                posterUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?q=80&w=600&auto=format&fit=crop",
                isHeroBanner = false
            ),
            Movie(
                id = "fallback_4",
                title = "Subaru Adventure",
                description = "An immersive visual driving odyssey traversing heavy dirt trails, glowing sunset landscapes, and wet highway turns. Experience pure sensory flow and engineering in motion.",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
                category = "Trending Now",
                releaseYear = 2025,
                rating = "8.5",
                duration = "3m 15s",
                posterUrl = "https://images.unsplash.com/photo-1511512578047-dfb367046420?q=80&w=600&auto=format&fit=crop",
                isHeroBanner = false
            ),
            Movie(
                id = "fallback_5",
                title = "Elephant's Dream",
                description = "An experimental, surrealist steampunk odyssey where two characters traverse the bizarre, mechanically organic inner workings of an endless machine world.",
                videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                category = "Top Series",
                releaseYear = 2023,
                rating = "7.6",
                duration = "10m 53s",
                posterUrl = "https://images.unsplash.com/photo-1518709268805-4e9042af9f23?q=80&w=600&auto=format&fit=crop",
                isHeroBanner = false
            )
        )
    }
}
