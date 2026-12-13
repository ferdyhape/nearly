package com.ferdyhape.nearly.ui.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.data.PhotoEncoder
import com.ferdyhape.nearly.data.ProfileException
import com.ferdyhape.nearly.data.ProfileRepository
import com.ferdyhape.nearly.ui.components.Toaster
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** What the profile form shows when a change fails; the screen maps each to a translated message. */
enum class ProfileError { Name, Photo, Server, Network }

data class ProfileUiState(
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val savedName: String = "",
    val photo: Bitmap? = null,
    val photoBusy: Boolean = false,
    val saving: Boolean = false,
    val error: ProfileError? = null,
)

@HiltViewModel
class ProfileViewModel
    @Inject
    constructor(
        private val repository: ProfileRepository,
        private val encoder: PhotoEncoder,
        private val toaster: Toaster,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ProfileUiState())
        val state: StateFlow<ProfileUiState> = _state.asStateFlow()

        fun load() {
            _state.update { it.copy(loading = true, loadFailed = false, error = null) }
            viewModelScope.launch {
                runCatching {
                    val profile = repository.mine()
                    val photo = if (profile.photoVersion > 0) fetchPhoto() else null
                    profile.name to photo
                }.onSuccess { (name, photo) ->
                    _state.update { it.copy(loading = false, savedName = name, photo = photo) }
                }.onFailure {
                    _state.update { it.copy(loading = false, loadFailed = true) }
                }
            }
        }

        fun saveName(
            name: String,
            onDone: () -> Unit,
        ) {
            if (_state.value.saving) return
            _state.update { it.copy(saving = true, error = null) }
            viewModelScope.launch {
                runCatching { repository.saveName(name.trim()) }
                    .onSuccess {
                        _state.update { it.copy(saving = false, savedName = name.trim()) }
                        toaster.show(R.string.toast_saved)
                        onDone()
                    }.onFailure { e -> _state.update { it.copy(saving = false, error = errorOf(e)) } }
            }
        }

        fun pickPhoto(uri: Uri) {
            if (_state.value.photoBusy) return
            _state.update { it.copy(photoBusy = true, error = null) }
            viewModelScope.launch {
                runCatching {
                    val jpeg =
                        withContext(Dispatchers.IO) { encoder.encode(uri) }
                            ?: throw ProfileException.InvalidPhoto
                    repository.savePhoto(jpeg)
                    decode(jpeg)
                }.onSuccess { bitmap ->
                    _state.update { it.copy(photoBusy = false, photo = bitmap) }
                    toaster.show(R.string.toast_photo_updated)
                }.onFailure { e -> _state.update { it.copy(photoBusy = false, error = errorOf(e)) } }
            }
        }

        fun removePhoto() {
            if (_state.value.photoBusy) return
            _state.update { it.copy(photoBusy = true, error = null) }
            viewModelScope.launch {
                runCatching { repository.removePhoto() }
                    .onSuccess {
                        _state.update { it.copy(photoBusy = false, photo = null) }
                        toaster.show(R.string.toast_photo_removed)
                    }.onFailure { e -> _state.update { it.copy(photoBusy = false, error = errorOf(e)) } }
            }
        }

        fun dismissError() = _state.update { it.copy(error = null) }

        private suspend fun fetchPhoto(): Bitmap? = repository.myPhoto()?.let { decode(it) }

        private suspend fun decode(jpeg: ByteArray): Bitmap? =
            withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }

        private fun errorOf(e: Throwable): ProfileError =
            when (e) {
                ProfileException.InvalidName -> ProfileError.Name
                ProfileException.InvalidPhoto -> ProfileError.Photo
                is ProfileException -> ProfileError.Server
                else -> ProfileError.Network
            }
    }

/** One or two capital letters from the first words of [name]; empty for a blank name. */
fun initialsOf(name: String): String =
    name
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
