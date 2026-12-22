package com.mobilecampus.weather

import android.app.Activity
import android.os.Bundle
import android.util.Patterns
import android.util.Log
import android.view.View
import android.view.inputmethod.InputMethodManager
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.mobilecampus.weather.databinding.ActivityAccountBinding

class AccountActivity : Activity() {
    private lateinit var binding: ActivityAccountBinding
    private var busy = false
    private val auth: FirebaseAuth? by lazy {
        if (FirebaseApp.getApps(this).isEmpty()) null else FirebaseAuth.getInstance()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountBinding.inflate(layoutInflater)
        setContentView(binding.root)
        Analytics.event("profile_open")
        binding.backButton.setOnClickListener { finish() }
        binding.signInButton.setOnClickListener { authenticate(register = false) }
        binding.registerButton.setOnClickListener { authenticate(register = true) }
        binding.logoutButton.setOnClickListener {
            auth?.signOut()
            Log.i("QuietSkyAuth", "Firebase sign out completed")
            Analytics.event("logout")
            renderAccount()
        }
        binding.testEventButton.isEnabled = Analytics.active
        binding.testEventButton.alpha = if (Analytics.active) 1f else 0.55f
        binding.analyticsState.text = if (Analytics.active) {
            "SDK активирован. Можно отправить тестовое событие."
        } else {
            "Для подключения добавьте API-ключ AppMetrica в local.properties."
        }
        binding.testEventButton.setOnClickListener {
            binding.analyticsState.text = if (Analytics.sendTestEvent()) {
                "Событие demo_event передано SDK. Проверьте отчёт «События» в AppMetrica."
            } else "Не удалось передать событие SDK."
        }
        renderAccount()
    }

    private fun renderAccount() {
        val firebase = auth
        val user = firebase?.currentUser
        binding.authForm.visibility = if (user == null) View.VISIBLE else View.GONE
        binding.emailInput.isEnabled = firebase != null
        binding.passwordInput.isEnabled = firebase != null
        binding.signInButton.isEnabled = firebase != null && !busy
        binding.registerButton.isEnabled = firebase != null && !busy
        binding.authForm.alpha = if (firebase != null) 1f else 0.55f
        binding.logoutButton.visibility = if (user != null) View.VISIBLE else View.GONE
        binding.authState.text = when {
            firebase == null -> "Firebase не настроен. Добавьте google-services.json и включите вход по Email/Password."
            user != null -> "Вы вошли как\n${user.email}"
            else -> "Вход через Firebase Authentication"
        }
    }

    private fun authenticate(register: Boolean) {
        val firebase = auth ?: return
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.emailInput.error = "Введите корректную почту"
            return
        }
        if (password.length < 6) {
            binding.passwordInput.error = "Минимум 6 символов"
            return
        }
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(binding.passwordInput.windowToken, 0)
        setBusy(true)
        val task = if (register) {
            firebase.createUserWithEmailAndPassword(email, password)
        } else {
            firebase.signInWithEmailAndPassword(email, password)
        }
        task.addOnCompleteListener { result ->
            if (isFinishing || isDestroyed) return@addOnCompleteListener
            setBusy(false)
            if (result.isSuccessful) {
                Log.i("QuietSkyAuth", if (register) "Firebase registration successful" else "Firebase login successful")
                Analytics.event(if (register) "registration_success" else "login_success")
                binding.passwordInput.text.clear()
                renderAccount()
            } else {
                Log.w("QuietSkyAuth", "Firebase authentication failed: ${result.exception?.javaClass?.simpleName}")
                Analytics.event("auth_error")
                binding.authState.text = when (result.exception) {
                    is FirebaseAuthWeakPasswordException -> "Пароль слишком простой."
                    is FirebaseAuthUserCollisionException -> "Аккаунт с такой почтой уже существует."
                    is FirebaseAuthInvalidCredentialsException -> "Проверьте почту и пароль."
                    else -> "Не удалось выполнить вход. Проверьте подключение и настройки Firebase."
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        renderAccount()
    }

    private fun setBusy(busy: Boolean) {
        this.busy = busy
        binding.authProgress.visibility = if (busy) View.VISIBLE else View.GONE
        binding.signInButton.isEnabled = !busy
        binding.registerButton.isEnabled = !busy
    }
}
