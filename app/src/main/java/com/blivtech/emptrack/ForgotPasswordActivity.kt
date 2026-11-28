package com.blivtech.emptrack

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.OtpActivity
import com.blivtech.emptrack.databinding.ActivityForgotPasswordBinding
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

/**
 * Forgot password — step 1: enter registered phone → Firebase sends OTP → OtpActivity(purpose=FORGOT).
 * After OTP verify, OtpActivity routes to ResetPasswordActivity.
 */
class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.ivBack.setOnClickListener { finish() }
        binding.tvBackToLogin.setOnClickListener { finish() }
        binding.btnSendOtp.setOnClickListener { sendOtp() }
    }

    private fun sendOtp() {
        val phone = binding.etPhone.text.toString().trim()
        if (phone.length != 10) {
            binding.tvPhoneError.text = "Enter valid 10 digit number"
            binding.tvPhoneError.visibility = View.VISIBLE
            return
        }
        binding.tvPhoneError.visibility = View.GONE

        val phoneNumber = "+91$phone"
        showLoading(true)

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // auto-verify → sign in → go straight to reset
                    auth.signInWithCredential(credential).addOnCompleteListener(this@ForgotPasswordActivity) { t ->
                        showLoading(false)
                        if (t.isSuccessful) auth.currentUser?.getIdToken(true)?.addOnCompleteListener { tok ->
                            goReset(phoneNumber, tok.result?.token)
                        }
                    }
                }
                override fun onVerificationFailed(e: FirebaseException) {
                    showLoading(false)
                    Snackbar.make(binding.root, e.message ?: "OTP failed", Snackbar.LENGTH_LONG).show()
                }
                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    showLoading(false)
                    startActivity(Intent(this@ForgotPasswordActivity, OtpActivity::class.java).apply {
                        putExtra("verificationId", verificationId)
                        putExtra("phoneNumber", phoneNumber)
                        putExtra("purpose", "FORGOT")
                    })
                }
            }).build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private fun goReset(phoneNumber: String, idToken: String?) {
        startActivity(Intent(this, ResetPasswordActivity::class.java).apply {
            putExtra("phoneNumber", phoneNumber)
            putExtra("idToken", idToken)
        })
        finish()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnSendOtp.isEnabled = !show
    }
}
