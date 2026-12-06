package com.example.quizarena.ui.screens.host

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quizarena.QuizArenaApplication
import com.example.quizarena.model.ParticipantSubmission
import com.example.quizarena.model.QuizRoom
import com.example.quizarena.model.QuizRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HostRoomUiState(
    val roomId: String = "",
    val room: QuizRoom? = null,
    val isClosed: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class HostRoomViewModel(application: Application) : AndroidViewModel(application) {

    private val roomRepo = (application as QuizArenaApplication).quizRoomRepository

    private val _uiState = MutableStateFlow(HostRoomUiState())
    val uiState: StateFlow<HostRoomUiState> = _uiState.asStateFlow()

    private val _submissions = MutableStateFlow<List<ParticipantSubmission>>(emptyList())
    val submissions: StateFlow<List<ParticipantSubmission>> = _submissions.asStateFlow()

    fun observeRoom(roomId: String) {
        viewModelScope.launch {
            _uiState.value = HostRoomUiState(roomId = roomId, isLoading = true)
            val roomResult = roomRepo.getRoom(roomId)
            _uiState.value = HostRoomUiState(
                roomId = roomId,
                room = roomResult.getOrNull(),
                isLoading = false
            )
            roomRepo.observeRoomSubmissions(roomId).collect { list ->
                _submissions.value = list
            }
        }
    }

    fun closeRoom() {
        viewModelScope.launch {
            val currentRoomId = _uiState.value.roomId
            if (currentRoomId.isNotBlank()) {
                roomRepo.closeRoom(currentRoomId)
                _uiState.value = _uiState.value.copy(isClosed = true)
            }
        }
    }
}
