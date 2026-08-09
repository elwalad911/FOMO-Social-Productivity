package com.fomo.app

import android.content.Intent
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.fomo.app.databinding.ActivityLoginBinding
import com.fomo.app.util.NetworkUtils
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var credentialManager: CredentialManager

    private var firebaseAuth: FirebaseAuth? = null
    private var isSigningIn = false
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom,
            )
            insets
        }

        firebaseAuth = FomoApplication.firebaseAuthOrNull()
        credentialManager = CredentialManager.create(this)

        binding.googleSignInButton.setOnClickListener {
            beginGoogleSignIn()
        }
        binding.emailSignInButton.setOnClickListener {
            startActivity(Intent(this, EmailLoginActivity::class.java))
        }
        binding.loginNewAccountNote.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        if (firebaseAuth?.currentUser != null) {
            navigateToMain()
        }
    }

    private fun beginGoogleSignIn() {
        if (isSigningIn || hasNavigated) return

        val auth = firebaseAuth
        if (auth == null) {
            showError(getString(R.string.auth_configuration_missing))
            return
        }

        if (!NetworkUtils.isOnline(this)) {
            showError(getString(R.string.auth_network_required))
            return
        }

        val clientId = getString(R.string.default_web_client_id).trim()
        if (clientId.isEmpty()) {
            showError(getString(R.string.auth_configuration_missing))
            return
        }

        lifecycleScope.launch {
            setLoading(true)
            try {
                val credential = requestGoogleCredential(clientId)
                authenticateWithFirebase(auth, credential)
            } catch (_: GetCredentialCancellationException) {
                Log.d(TAG, "Google sign-in was cancelled by the user.")
            } catch (exception: GoogleIdTokenParsingException) {
                Log.e(TAG, "Google returned a malformed ID-token credential.", exception)
                showError(getString(R.string.auth_invalid_credential))
            } catch (exception: UnsupportedCredentialException) {
                Log.e(TAG, "Credential Manager returned an unsupported credential.", exception)
                showError(getString(R.string.auth_invalid_credential))
            } catch (exception: GetCredentialException) {
                Log.e(TAG, "Credential Manager sign-in failed.", exception)
                showError(getString(R.string.auth_sign_in_failed))
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "Firebase authentication failed.", exception)
                showError(getString(R.string.auth_sign_in_failed))
            } finally {
                if (!hasNavigated) {
                    setLoading(false)
                }
            }
        }
    }

    private suspend fun requestGoogleCredential(clientId: String): Credential {
        return try {
            requestCredential(clientId = clientId, authorizedAccountsOnly = true)
        } catch (_: NoCredentialException) {
            requestCredential(clientId = clientId, authorizedAccountsOnly = false)
        }
    }

    private suspend fun requestCredential(
        clientId: String,
        authorizedAccountsOnly: Boolean,
    ): Credential {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(clientId)
            .setFilterByAuthorizedAccounts(authorizedAccountsOnly)
            .setAutoSelectEnabled(authorizedAccountsOnly)
            .setNonce(generateNonce())
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return credentialManager.getCredential(
            context = this,
            request = request,
        ).credential
    }

    private suspend fun authenticateWithFirebase(
        auth: FirebaseAuth,
        credential: Credential,
    ) {
        if (
            credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw UnsupportedCredentialException()
        }

        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleCredential.idToken, null)
        val authResult = auth.signInWithCredential(firebaseCredential).await()

        if (authResult.user == null) {
            throw IllegalStateException("Firebase authentication completed without a user.")
        }

        navigateToMain()
    }

    private fun navigateToMain() {
        if (hasNavigated || isFinishing || isDestroyed) return
        hasNavigated = true

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun setLoading(isLoading: Boolean) {
        isSigningIn = isLoading
        if (isLoading) {
            binding.authInlineError.visibility = View.GONE
        }
        binding.googleSignInButton.isEnabled = !isLoading
        binding.googleSignInButton.alpha = if (isLoading) 0.64f else 1f
        binding.authProgress.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.googleSignInButton.contentDescription = getString(
            if (isLoading) R.string.auth_loading_description
            else R.string.google_sign_in_content_description,
        )
    }

    private fun showError(message: String) {
        binding.authInlineError.text = message
        binding.authInlineError.visibility = View.VISIBLE
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun generateNonce(byteLength: Int = 32): String {
        val randomBytes = ByteArray(byteLength)
        SecureRandom().nextBytes(randomBytes)
        return Base64.encodeToString(
            randomBytes,
            Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING,
        )
    }

    private class UnsupportedCredentialException : Exception()

    companion object {
        private const val TAG = "LoginActivity"
    }
}
