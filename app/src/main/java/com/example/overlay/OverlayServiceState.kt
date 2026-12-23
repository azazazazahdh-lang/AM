package com.example.overlay

import com.example.data.BubbleDisplayState
import com.example.data.OverlayRuntimeState
import com.example.data.SiteChannelLinks
import com.example.data.SnapEdge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-process reactive state bus connecting FloatingBubbleService with the Compose UI.
 */
object OverlayServiceState {

    private val _state = MutableStateFlow(OverlayRuntimeState())
    val state: StateFlow<OverlayRuntimeState> = _state.asStateFlow()

    fun setDisplayState(displayState: BubbleDisplayState) {
        _state.update { it.copy(displayState = displayState) }
    }

    fun updateBubblePosition(x: Int, y: Int, edge: SnapEdge) {
        _state.update { it.copy(bubbleX = x, bubbleY = y, snappedEdge = edge) }
    }

    fun updateWebStatus(
        url: String? = null,
        isLoading: Boolean? = null,
        progress: Int? = null,
        error: String? = null,
        clearError: Boolean = false,
    ) {
        _state.update { current ->
            current.copy(
                currentUrl = url ?: current.currentUrl,
                isLoading = isLoading ?: current.isLoading,
                progress = progress ?: current.progress,
                lastError = if (clearError) null else (error ?: current.lastError),
            )
        }
    }

    fun mergeDetectedLinks(links: SiteChannelLinks) {
        _state.update { current ->
            current.copy(
                detectedLinks = SiteChannelLinks(
                    telegramUrl = links.telegramUrl ?: current.detectedLinks.telegramUrl,
                    resellersUrl = links.resellersUrl ?: current.detectedLinks.resellersUrl,
                    supportUrl = links.supportUrl ?: current.detectedLinks.supportUrl,
                ),
            )
        }
    }

    fun reset() {
        _state.value = OverlayRuntimeState()
    }
}
