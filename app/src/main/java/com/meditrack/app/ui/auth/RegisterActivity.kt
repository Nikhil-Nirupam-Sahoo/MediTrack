package com.meditrack.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.databinding.ActivityRegisterBinding
import com.meditrack.app.ui.MainActivity
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val app: MediTrackApp by lazy { application as MediTrackApp }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvGoLogin.setOnClickListener { finish() }
        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.etConfirmPassword.setOnEditorActionListener { _, _, _ ->
            attemptRegister()
            true
        }
    }

    private fun attemptRegister() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirmPassword.text?.toString().orEmpty()

        binding.tilName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        var valid = true
        if (name.isEmpty()) {
            binding.tilName.error = getString(R.string.error_required)
            valid = false
        }
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_required)
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email)
            valid = false
        }
        if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.error_password)
            valid = false
        }
        if (confirm != password) {
            binding.tilConfirmPassword.error = getString(R.string.error_password_match)
            valid = false
        }
        if (!valid) return

        setLoading(true)
        lifecycleScope.launch {
            val result = app.repository.register(name, email, password)
            setLoading(false)
            result.onSuccess { user ->
                app.session.login(user)
                Toast.makeText(
                    this@RegisterActivity,
                    getString(R.string.welcome_user, user.name),
                    Toast.LENGTH_SHORT
                ).show()
                startActivity(
                    Intent(this@RegisterActivity, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }.onFailure {
                binding.tilEmail.error = getString(R.string.error_email_taken)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !loading
        binding.btnRegister.text = if (loading) "" else getString(R.string.register)
    }
}
