package com.example.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MusicRepository
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.PlaybackUiState
import com.example.domain.model.PlaylistWithSongs
import com.example.domain.model.Song
import com.example.focus.PermissionHelper
import com.example.music.MusicController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MusicViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val musicController: MusicController
) : ViewModel() {

    private val _hasAudioPermission = MutableStateFlow(PermissionHelper.hasAudioPermission(context))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = musicController.state

    val songs: StateFlow<List<Song>> = combine(
        musicRepository.songs,
        _searchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<Album>> = combine(
        musicRepository.albums,
        _searchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artists: StateFlow<List<Artist>> = combine(
        musicRepository.artists,
        _searchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter { it.name.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistWithSongs>> = combine(
        musicRepository.playlists,
        _searchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter { it.name.contains(query, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshLibrary()
    }

    fun refreshLibrary() {
        _hasAudioPermission.value = PermissionHelper.hasAudioPermission(context)
        if (_hasAudioPermission.value) {
            viewModelScope.launch {
                musicRepository.scanLocalAudio()
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playSongList(list: List<Song>, startIndex: Int = 0) {
        musicController.playSongs(list, startIndex)
    }

    fun addToQueue(song: Song) {
        musicController.addToQueue(song)
    }

    fun playFromQueue(index: Int) {
        musicController.playFromQueue(index)
    }

    fun removeFromQueue(index: Int) {
        musicController.removeFromQueue(index)
    }

    fun togglePlayPause() = musicController.togglePlayPause()

    fun seekTo(ms: Long) = musicController.seekTo(ms)

    fun skipNext() = musicController.skipNext()

    fun skipPrevious() = musicController.skipPrevious()

    fun toggleShuffle() = musicController.toggleShuffle()

    fun cycleRepeatMode() = musicController.cycleRepeatMode()

    fun createPlaylist(name: String, initialSong: Song? = null) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val playlistId = musicRepository.createPlaylist(name)
            if (initialSong != null) {
                musicRepository.addSongToPlaylist(playlistId, initialSong.id)
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            musicRepository.deletePlaylist(playlistId)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            musicRepository.addSongToPlaylist(playlistId, songId)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            musicRepository.removeSongFromPlaylist(playlistId, songId)
        }
    }
}
