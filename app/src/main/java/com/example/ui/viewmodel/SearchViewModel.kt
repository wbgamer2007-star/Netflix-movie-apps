package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CineDatabase
import com.example.data.remote.RetrofitClient
import com.example.data.repository.MovieRepository
import com.example.model.Movie
import kotlinx.coroutines.flow.*

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val database = CineDatabase.getDatabase(application)
    private val repository = MovieRepository(RetrofitClient.apiService, database.movieDao())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory = _selectedCategory.asStateFlow()

    val categories: StateFlow<List<String>> = repository.allMoviesFlow
        .map { movies ->
            val distinctCats = movies.map { it.category }.distinct().filter { it.isNotBlank() }
            listOf("All") + distinctCats
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    val searchResults: StateFlow<List<Movie>> = combine(
        repository.allMoviesFlow,
        _searchQuery,
        _selectedCategory
    ) { movies, query, category ->
        movies.filter { movie ->
            val matchesQuery = movie.title.contains(query, ignoreCase = true) ||
                    movie.description.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || movie.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }
}
