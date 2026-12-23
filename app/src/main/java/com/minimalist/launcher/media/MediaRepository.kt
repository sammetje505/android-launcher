package com.minimalist.launcher.media

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.minimalist.launcher.data.MediaState

interface MediaRepository {
    fun getMediaState(): LiveData<MediaState?>
    fun updateMediaState(state: MediaState)
    fun sendMediaCommand(packageName: String, action: com.minimalist.launcher.data.MediaAction)
}

class MediaRepositoryImpl : MediaRepository {

    private val _mediaState = MutableLiveData<MediaState?>()
    override fun getMediaState(): LiveData<MediaState?> = _mediaState

    override fun updateMediaState(state: MediaState) {
        _mediaState.postValue(state)
    }

    override fun sendMediaCommand(packageName: String, action: com.minimalist.launcher.data.MediaAction) {
        // Implementation would use MediaController.sendMediaButton or TransportControls
    }
}