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
import com.fomo.app.databinding.ActivityRegisterBinding
import com.fomo.app.ui.register.RegisterError
import com.fomo.app.ui.register.RegisterUiState
import com.fomo.app.ui.register.RegisterViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: RegisterViewModel by viewModels()
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.registerRoot) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom,
            )
            insets
        }

        binding.registerBack.setOnClickListener { finish() }
        binding.registerSignIn.setOnClickListener { finish() }
        binding.registerButton.setOnClickListener {
            clearFieldErrors()
            viewModel.register(
                fullName = binding.registerFullName.text?.toString().orEmpty(),
                email = binding.registerEmail.text?.toString().orEmpty(),
                password = binding.registerPassword.text?.toString().orEmpty(),
                confirmPassword = binding.registerConfirmPassword.text?.toString().orEmpty(),
            )
        }

        listOf(
            binding.registerFullName,
            binding.registerEmail,
            binding.registerPassword,
            binding.registerConfirmPassword,
        ).forEach { input ->
            input.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) viewModel.clearError()
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: RegisterUiState) {
        val isSubmitting = state == RegisterUiState.Submitting
        binding.registerButton.isEnabled = !isSubmitting
        binding.registerButton.text = getString(
            if (isSubmitting) R.string.register_submitting else R.string.register_submit,
        )
        binding.registerProgress.isVisible = isSubmitting
        binding.registerInlineError.isVisible = state is RegisterUiState.Error

        when (state) {
            RegisterUiState.Idle,
            RegisterUiState.Submitting -> Unit
            RegisterUiState.Success -> navigateToMain()
            is RegisterUiState.Error -> showError(state.reason)
        }
    }

    private fun showError(reason: RegisterError) {
        val messageRes = when (reason) {
            RegisterError.CONFIGURATION -> R.string.auth_configuration_missing
            RegisterError.INVALID_NAME -> R.string.register_name_error
            RegisterError.INVALID_EMAIL -> R.string.register_email_error
            RegisterError.WEAK_PASSWORD -> R.string.register_password_error
            RegisterError.PASSWORD_MISMATCH -> R.string.register_password_mismatch
            RegisterError.EMAIL_IN_USE -> R.string.register_email_in_use
            RegisterError.NETWORK -> R.string.auth_network_required
            RegisterError.UNKNOWN -> R.string.register_unknown_error
        }
        when (reason) {
            RegisterError.INVALID_NAME -> binding.registerFullNameLayout.error = getString(messageRes)
            RegisterError.INVALID_EMAIL -> binding.registerEmailLayout.error = getString(messageRes)
            RegisterError.WEAK_PASSWORD -> binding.registerPasswordLayout.error = getString(messageRes)
            RegisterError.PASSWORD_MISMATCH -> {
                binding.registerConfirmPasswordLayout.error = getString(messageRes)
            }
            else -> Unit
        }
        binding.registerInlineError.setText(messageRes)
        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_LONG).show()
    }

    private fun clearFieldErrors() {
        binding.registerFullNameLayout.error = null
        binding.registerEmailLayout.error = null
        binding.registerPasswordLayout.error = null
        binding.registerConfirmPasswordLayout.error = null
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
