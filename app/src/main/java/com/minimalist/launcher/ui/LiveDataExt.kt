package com.minimalist.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer

/**
 * Lightweight Compose bridge for LiveData without pulling in the
 * runtime-livedata artifact. Observations are tied to composition lifetime.
 */
@Composable
fun <T> observeLiveData(liveData: LiveData<T>, initial: T): State<T> {
    val state = remember(liveData) {
        mutableStateOf(liveData.value ?: initial)
    }
    DisposableEffect(liveData) {
        val observer = Observer<T> { value -> state.value = value }
        liveData.observeForever(observer)
        onDispose { liveData.removeObserver(observer) }
    }
    return state
}
