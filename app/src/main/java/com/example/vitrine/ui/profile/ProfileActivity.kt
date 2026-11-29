package com.example.vitrine.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.vitrine.R
import com.example.vitrine.databinding.ActivityProfileBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager

class ProfileActivity : AppCompatActivity() {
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
        binding.profileEmailValue.text = session.email.orEmpty().ifBlank {
            getString(R.string.profile_email_unavailable)
        }
        binding.logout.setOnClickListener {
            if (sessionManager.clearSession()) {
                openLogin()
            } else {
                Toast.makeText(this, R.string.profile_logout_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
