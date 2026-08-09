package com.fomo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.fomo.app.databinding.ActivityEmailLoginBinding
import com.fomo.app.ui.emaillogin.EmailLoginError
import com.fomo.app.ui.emaillogin.EmailLoginUiState
import com.fomo.app.ui.emaillogin.EmailLoginViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class EmailLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEmailLoginBinding
    private val viewModel: EmailLoginViewModel by viewModels()
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityEmailLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.emailLoginRoot) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom,
            )
            insets
        }

        binding.emailLoginBack.setOnClickListener { finish() }
        binding.emailLoginCreateAccount.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.emailLoginButton.setOnClickListener {
            clearFieldErrors()
            viewModel.signIn(
                email = binding.emailLoginEmail.text?.toString().orEmpty(),
                password = binding.emailLoginPassword.text?.toString().orEmpty(),
            )
        }
        binding.emailLoginEmail.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) viewModel.clearError()
        }
        binding.emailLoginPassword.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) viewModel.clearError()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: EmailLoginUiState) {
        val isSubmitting = state == EmailLoginUiState.Submitting
        binding.emailLoginButton.isEnabled = !isSubmitting
        binding.emailLoginButton.text = getString(
            if (isSubmitting) R.string.email_login_submitting else R.string.email_login_submit,
        )
        binding.emailLoginProgress.isVisible = isSubmitting
        binding.emailLoginError.isVisible = state is EmailLoginUiState.Error

        when (state) {
            EmailLoginUiState.Idle,
            EmailLoginUiState.Submitting -> Unit
            EmailLoginUiState.Success -> navigateToMain()
            is EmailLoginUiState.Error -> showError(state.reason)
        }
    }

    private fun showError(reason: EmailLoginError) {
        val messageRes = when (reason) {
            EmailLoginError.CONFIGURATION -> R.string.auth_configuration_missing
            EmailLoginError.INVALID_EMAIL -> R.string.register_email_error
            EmailLoginError.EMPTY_PASSWORD -> R.string.email_login_password_required
            EmailLoginError.INVALID_CREDENTIALS -> R.string.email_login_invalid_credentials
            EmailLoginError.NETWORK -> R.string.auth_network_required
            EmailLoginError.UNKNOWN -> R.string.email_login_unknown_error
        }
        when (reason) {
            EmailLoginError.INVALID_EMAIL -> binding.emailLoginEmailLayout.error = getString(messageRes)
            EmailLoginError.EMPTY_PASSWORD -> {
                binding.emailLoginPasswordLayout.error = getString(messageRes)
            }
            else -> Unit
        }
        binding.emailLoginError.setText(messageRes)
        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_LONG).show()
    }

    private fun clearFieldErrors() {
        binding.emailLoginEmailLayout.error = null
        binding.emailLoginPasswordLayout.error = null
    }

    private fun navigateToMain() {
        if (hasNavigated || isFinishing || isDestroyed) return
        hasNavigated = true
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
        )
        finish()
    }
}
