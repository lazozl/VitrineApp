package com.example.vitrine.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.model.EditableProfile
import com.example.vitrine.data.model.UpdateProfileRequest
import com.example.vitrine.utils.SessionManager
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val sessions = SessionManager(application)
    private val _state = MutableLiveData(SaveState.IDLE)
    val state: LiveData<SaveState> = _state

    fun save(fullName: String, phone: String) {
        if (_state.value == SaveState.SAVING) return
        _state.value = SaveState.SAVING
        viewModelScope.launch {
            _state.value = try {
                withContext(Dispatchers.IO) {
                    val userId = sessions.getSession()?.userId ?: return@withContext SaveState.SIGNED_OUT
                    sessions.refreshSession()
                    val session = sessions.getSession() ?: return@withContext SaveState.SIGNED_OUT
                    if (session.userId != userId) return@withContext SaveState.FAILED
                    val token = sessions.getAccessToken() ?: return@withContext SaveState.FAILED
                    val response = ApiClient.service.updateProfile(
                        "Bearer $token",
                        UpdateProfileRequest(EditableProfile(fullName, phone)),
                    )
                    val updatedUser = response.body()
                    if (response.isSuccessful && updatedUser != null && sessions.updateProfile(updatedUser)) {
                        SaveState.SAVED
                    } else {
                        SaveState.FAILED
                    }
                }
            } catch (exception: IOException) {
                SaveState.OFFLINE
            }
        }
    }

    fun clearFeedback() {
        if (_state.value != SaveState.SAVING && _state.value != SaveState.SIGNED_OUT) {
            _state.value = SaveState.IDLE
        }
    }

    enum class SaveState { IDLE, SAVING, SAVED, FAILED, OFFLINE, SIGNED_OUT }
}
