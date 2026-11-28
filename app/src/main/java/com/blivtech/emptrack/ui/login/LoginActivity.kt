package com.blivtech.emptrack.ui.login

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.TextView
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.ForgotPasswordActivity
import com.blivtech.emptrack.OtpActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.model.LoginRequest
import com.blivtech.emptrack.databinding.ActivityLoginBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.ui.home.HomeActivity
import com.blivtech.emptrack.ui.signup.SignUpActivity
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class LoginActivity : BaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()
    private lateinit var auth: FirebaseAuth

    private var passwordVisible = false
    private var mode = MODE_PASSWORD   // PASSWORD | OTP

    companion object {
        private const val MODE_PASSWORD = "PASSWORD"
        private const val MODE_OTP = "OTP"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupTabs()
        setupClickListeners()
        observeViewModel()
        setupPasswordToggle()
        setupFieldFocus()
        applyMode()   // default = password
    }

    // ── Tabs ──
    private fun setupTabs() {
        binding.tabPassword.setOnClickListener { mode = MODE_PASSWORD; applyMode() }
        binding.tabOtp.setOnClickListener { mode = MODE_OTP; applyMode() }
    }

    private fun applyMode() {
        val onPassword = mode == MODE_PASSWORD
        // tab styling
        binding.tabPassword.setBackgroundResource(if (onPassword) R.drawable.bg_tab_sel else 0)
        binding.tabPassword.setTextColor(getColor(if (onPassword) R.color.blue_dark else android.R.color.darker_gray))
        binding.tabOtp.setBackgroundResource(if (!onPassword) R.drawable.bg_tab_sel else 0)
        binding.tabOtp.setTextColor(getColor(if (!onPassword) R.color.blue_dark else android.R.color.darker_gray))
        // sections
        binding.groupPassword.visibility = if (onPassword) View.VISIBLE else View.GONE
        binding.tvOtpHint.visibility = if (onPassword) View.GONE else View.VISIBLE
        binding.btnLogin.text = if (onPassword) "SIGN IN" else "SEND OTP →"
    }

    private fun setupPasswordToggle() {
        binding.ivTogglePassword.setOnClickListener {
            passwordVisible = !passwordVisible
            binding.etPassword.inputType = if (passwordVisible)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            binding.etPassword.typeface = binding.etPhone.typeface
            binding.etPassword.setSelection(binding.etPassword.text?.length ?: 0)
            binding.ivTogglePassword.setImageResource(
                if (passwordVisible) R.drawable.ic_eye_off else R.drawable.ic_eye
            )
        }
    }

    private fun setupFieldFocus() {
        val fields = listOf(
            Triple(binding.etPhone, binding.llPhone, binding.tvPhoneError),
            Triple(binding.etPassword, binding.llPassword, binding.tvPasswordError)
        )
        fields.forEach { (edit, box, err) ->
            edit.setOnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    err.visibility = View.GONE
                    box.setBackgroundResource(R.drawable.bg_field_focused)
                } else {
                    box.setBackgroundResource(R.drawable.bg_field)
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            if (mode == MODE_PASSWORD) doPasswordLogin() else doOtpLogin()
        }
        binding.tvGoToSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }
        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }
    }

    // ── Password login (your existing backend) ──
    private fun doPasswordLogin() {
        if (!validatePassword()) return
        val request = LoginRequest(
            phoneNumber = binding.etPhone.text.toString().trim(),
            password = binding.etPassword.text.toString().trim(),
            deviceName = android.os.Build.MODEL,
            appVersion = "1.0"
        )
        viewModel.login(request)
    }

    // ── OTP login (Firebase) ──
    private fun doOtpLogin() {
        val phone = binding.etPhone.text.toString().trim()
        if (phone.length != 10) { showFieldError(binding.llPhone, binding.tvPhoneError, "Enter valid 10 digit number"); return }
        clearFieldError(binding.llPhone, binding.tvPhoneError)

        val phoneNumber = "+91$phone"
        showLoading(true)

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // auto-retrieval — sign in directly
                    auth.signInWithCredential(credential).addOnCompleteListener(this@LoginActivity) {
                        showLoading(false)
                        if (it.isSuccessful) goHome() else
                            Snackbar.make(binding.root, it.exception?.message ?: "Login failed", Snackbar.LENGTH_LONG).show()
                    }
                }
                override fun onVerificationFailed(e: FirebaseException) {
                    showLoading(false)
                    Snackbar.make(binding.root, e.message ?: "OTP failed", Snackbar.LENGTH_LONG).show()
                }
                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    showLoading(false)
                    startActivity(Intent(this@LoginActivity, OtpActivity::class.java).apply {
                        putExtra("verificationId", verificationId)
                        putExtra("phoneNumber", phoneNumber)
                        putExtra("purpose", "LOGIN")
                    })
                }
            }).build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private fun observeViewModel() {
        viewModel.loginState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> { showLoading(true); binding.btnLogin.text = "Signing in…" }
                is Resource.Success -> {
                    showLoading(false)
                    val data = resource.data
                    lifecycleScope.launch {
                        viewModel.saveLoginData(
                            token = "", btCode = data.btCode, userName = data.displayName,
                            phone = data.phoneNumber, userType = data.userType, mail = data.email ?: ""
                        )
                        startActivity(Intent(this@LoginActivity, HomeActivity::class.java).apply {
                            putExtra("btCode", data.btCode); putExtra("fromLogin", true)
                        })
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                        finish()
                    }
                }
                is Resource.Error -> {
                    showLoading(false); binding.btnLogin.text = "SIGN IN"
                    Snackbar.make(binding.root, resource.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(this, HomeActivity::class.java).apply { putExtra("fromLogin", true) })
        finish()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !show
        if (!show) applyMode()   // restore correct button label
    }

    private fun validatePassword(): Boolean {
        var ok = true
        val phone = binding.etPhone.text.toString().trim()
        when {
            phone.isEmpty() -> { showFieldError(binding.llPhone, binding.tvPhoneError, "Phone number is required"); ok = false }
            phone.length < 10 -> { showFieldError(binding.llPhone, binding.tvPhoneError, "Enter valid phone number"); ok = false }
            else -> clearFieldError(binding.llPhone, binding.tvPhoneError)
        }
        val password = binding.etPassword.text.toString().trim()
        when {
            password.isEmpty() -> { showFieldError(binding.llPassword, binding.tvPasswordError, "Password is required"); ok = false }
            password.length < 6 -> { showFieldError(binding.llPassword, binding.tvPasswordError, "Minimum 6 characters"); ok = false }
            else -> clearFieldError(binding.llPassword, binding.tvPasswordError)
        }
        return ok
    }

    private fun showFieldError(box: View, errorView: TextView, message: String) {
        box.setBackgroundResource(R.drawable.bg_field_error)
        errorView.text = message
        errorView.visibility = View.VISIBLE
    }

    private fun clearFieldError(box: View, errorView: TextView) {
        box.setBackgroundResource(R.drawable.bg_field)
        errorView.visibility = View.GONE
    }
}
