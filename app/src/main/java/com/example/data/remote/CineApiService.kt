package com.example.data.remote

import com.example.model.Movie
import retrofit2.http.GET

interface CineApiService {
    @GET("movies.json")
    suspend fun getMovies(): Map<String, Movie>?
}
