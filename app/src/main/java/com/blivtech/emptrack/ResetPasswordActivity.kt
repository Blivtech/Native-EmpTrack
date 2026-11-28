package com.blivtech.emptrack

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.ActivityResetPasswordBinding
import com.blivtech.emptrack.ui.forgot.ForgotViewModel
import com.blivtech.emptrack.ui.login.LoginActivity
import com.blivtech.emptrack.utils.Resource
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

/**
 * Forgot password — step 2: set a new password.
 * Calls backend /auth/forgot/reset with { phoneNumber, idToken, newPassword }.
 * Backend verifies the Firebase idToken (proves phone ownership) → updates password.
 */
@AndroidEntryPoint
class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetPasswordBinding
    private val viewModel: ForgotViewModel by viewModels()

    private val phoneNumber by lazy { intent.getStringExtra("phoneNumber") ?: "" }
    private val idToken by lazy { intent.getStringExtra("idToken") ?: "" }

    private var pwVisible = false
    private var confirmVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResetPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.ivBack.setOnClickListener { finish() }
        binding.tvBackToLogin.setOnClickListener { goLogin() }
        binding.btnReset.setOnClickListener { if (validate()) reset() }

        binding.ivToggleNew.setOnClickListener {
            pwVisible = !pwVisible
            toggle(binding.etNewPassword, pwVisible, binding.ivToggleNew)
        }
        binding.ivToggleConfirm.setOnClickListener {
            confirmVisible = !confirmVisible
            toggle(binding.etConfirmPassword, confirmVisible, binding.ivToggleConfirm)
        }

        observe()
    }

    private fun toggle(edit: android.widget.EditText, visible: Boolean, icon: android.widget.ImageView) {
        edit.inputType = if (visible)
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        else
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        edit.setSelection(edit.text?.length ?: 0)
        icon.setImageResource(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye)
    }

    private fun validate(): Boolean {
        val pw = binding.etNewPassword.text.toString().trim()
        val confirm = binding.etConfirmPassword.text.toString().trim()
        if (pw.length < 6) {
            binding.tvError.text = "Password must be at least 6 characters"
            binding.tvError.visibility = View.VISIBLE
            return false
        }
        if (pw != confirm) {
            binding.tvError.text = "Passwords do not match"
            binding.tvError.visibility = View.VISIBLE
            return false
        }
        binding.tvError.visibility = View.GONE
        return true
    }

    private fun reset() {
        viewModel.resetPassword(
            phoneNumber = phoneNumber,
            idToken = idToken,
            newPassword = binding.etNewPassword.text.toString().trim()
        )
    }

    private fun observe() {
        viewModel.resetState.observe(this) { res ->
            when (res) {
                is Resource.Loading -> { binding.progressBar.visibility = View.VISIBLE; binding.btnReset.isEnabled = false }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Snackbar.make(binding.root, "Password reset successfully ✅", Snackbar.LENGTH_SHORT).show()
                    binding.root.postDelayed({ goLogin() }, 900)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnReset.isEnabled = true
                    Snackbar.make(binding.root, res.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun goLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
