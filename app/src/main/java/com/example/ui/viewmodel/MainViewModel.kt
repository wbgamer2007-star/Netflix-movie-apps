package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CineDatabase
import com.example.data.remote.RetrofitClient
import com.example.data.repository.MovieRepository
import com.example.model.Movie
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    object Loading : UiState<Nothing>
    data class Success<out T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = CineDatabase.getDatabase(application)
    private val repository = MovieRepository(RetrofitClient.apiService, database.movieDao())

    private val _uiState = MutableStateFlow<UiState<List<Movie>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Movie>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val heroBanner: StateFlow<Movie?> = repository.allMoviesFlow
        .map { list ->
            list.find { it.isHeroBanner } ?: list.firstOrNull()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val trendingMovies: StateFlow<List<Movie>> = repository.allMoviesFlow
        .map { list -> list.filter { it.category.equals("Trending Now", ignoreCase = true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentReleases: StateFlow<List<Movie>> = repository.allMoviesFlow
        .map { list -> list.filter { it.category.equals("Recent Releases", ignoreCase = true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSeries: StateFlow<List<Movie>> = repository.allMoviesFlow
        .map { list -> list.filter { it.category.equals("Top Series", ignoreCase = true) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMovies: StateFlow<List<Movie>> = repository.allMoviesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.allMoviesFlow.collect { movies ->
                if (movies.isNotEmpty() && _uiState.value is UiState.Loading) {
                    _uiState.value = UiState.Success(movies)
                } else if (_uiState.value is UiState.Success) {
                    _uiState.value = UiState.Success(movies)
                }
            }
        }
        fetchMovies(forceRefresh = false)
        startRealTimeSync()
    }

    private fun startRealTimeSync() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(3000)
                try {
                    repository.refreshMovies()
                } catch (e: Exception) {
                    // Ignore errors during background polling
                }
            }
        }
    }

    fun fetchMovies(forceRefresh: Boolean) {
        viewModelScope.launch {
            if (forceRefresh) {
                _isRefreshing.value = true
            } else {
                _uiState.value = UiState.Loading
            }

            try {
                repository.refreshMovies()
            } catch (e: Exception) {
                e.printStackTrace()
                // Recover from cache if available
                val cachedMovies = repository.allMoviesFlow.first()
                if (cachedMovies.isEmpty()) {
                    _uiState.value = UiState.Error(e.localizedMessage ?: "Failed to connect to network")
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
