package com.example.vitrine.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.vitrine.R
import com.example.vitrine.databinding.ActivityProfileBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.ui.profile.ProfileViewModel.SaveState
import com.example.vitrine.utils.SessionManager

class ProfileActivity : AppCompatActivity() {
    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)
        val session = sessionManager.getSession()
        if (session == null) {
            openLogin()
            return
        }

        val binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.profileToolbar.setNavigationOnClickListener { finish() }
        binding.profileEmailValue.text = session.email.ifBlank {
            getString(R.string.profile_email_unavailable)
        }
        binding.profileName.setText(session.fullName)
        binding.profilePhone.setText(session.phone.orEmpty())

        binding.profileName.doAfterTextChanged {
            binding.profileNameLayout.error = null
            viewModel.clearFeedback()
        }
        binding.profilePhone.doAfterTextChanged {
            binding.profilePhoneLayout.error = null
            viewModel.clearFeedback()
        }
        binding.profileSave.setOnClickListener {
            val fullName = binding.profileName.text.toString().trim()
            val phone = binding.profilePhone.text.toString().trim()
            when {
                fullName.isBlank() -> {
                    binding.profileNameLayout.error = getString(R.string.profile_name_required)
                    binding.profileName.requestFocus()
                }
                phone.isNotEmpty() && !phone.matches(Regex("^\\+?[0-9]{8,15}$")) -> {
                    binding.profilePhoneLayout.error = getString(R.string.profile_phone_invalid)
                    binding.profilePhone.requestFocus()
                }
                else -> viewModel.save(fullName, phone)
            }
        }
        binding.logout.setOnClickListener {
            if (sessionManager.clearSession()) {
                openLogin()
            } else {
                Toast.makeText(this, R.string.profile_logout_failed, Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.state.observe(this) { state ->
            val saving = state == SaveState.SAVING
            binding.profileNameLayout.isEnabled = !saving
            binding.profilePhoneLayout.isEnabled = !saving
            binding.profileSave.isEnabled = !saving
            binding.logout.isEnabled = !saving

            val message = when (state) {
                SaveState.IDLE, SaveState.SIGNED_OUT -> null
                SaveState.SAVING -> R.string.profile_saving
                SaveState.SAVED -> R.string.profile_saved
                SaveState.FAILED -> R.string.profile_save_failed
                SaveState.OFFLINE -> R.string.profile_network_error
            }
            binding.profileStatus.isVisible = message != null
            message?.let(binding.profileStatus::setText)
            if (state == SaveState.SIGNED_OUT) openLogin()
        }
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
