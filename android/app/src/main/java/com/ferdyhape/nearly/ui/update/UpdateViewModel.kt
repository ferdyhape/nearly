package com.ferdyhape.nearly.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferdyhape.nearly.data.network.AppReleaseDto
import com.ferdyhape.nearly.data.update.AppUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel
    @Inject
    constructor(
        private val updater: AppUpdater,
    ) : ViewModel() {
        val state = updater.state
        val dialog = updater.dialog

        fun checkOnOpen() {
            viewModelScope.launch { updater.checkOnOpen() }
        }

        fun check() {
            viewModelScope.launch { updater.check() }
        }

        fun download(release: AppReleaseDto) {
            viewModelScope.launch { updater.download(release) }
        }

        fun show() = updater.showDialog()

        fun dismiss() = updater.dismissDialog()

        fun installIntent(apk: File) = updater.installIntent(apk)
    }
