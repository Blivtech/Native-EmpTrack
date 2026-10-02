package com.blivtech.emptrack

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.R
import com.blivtech.emptrack.databinding.ActivityPhoneLoginBinding
import com.blivtech.emptrack.ui.home.HomeActivity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

class PhoneLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPhoneLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityPhoneLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnSendOtp.setOnClickListener {
            sendOtp()
        }
    }

    private fun sendOtp() {

        val phone = binding.etPhone.text.toString().trim()

        if (phone.isEmpty()) {
            binding.etPhone.error = "Enter mobile number"
            return
        }

        if (phone.length != 10) {
            binding.etPhone.error = "Enter valid 10 digit mobile number"
            return
        }

        val phoneNumber = "+91$phone"

        showLoading(true)

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(this)
            .setCallbacks(object :
                PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                override fun onVerificationCompleted(
                    credential: com.google.firebase.auth.PhoneAuthCredential
                ) {
                    showLoading(false)

                    // Automatic verification
                    signInWithCredential(credential)
                }

                override fun onVerificationFailed(
                    e: FirebaseException
                ) {
                    showLoading(false)

                    Toast.makeText(
                        this@PhoneLoginActivity,
                        e.message ?: "OTP verification failed",
                        Toast.LENGTH_LONG
                    ).show()
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    showLoading(false)

                    Toast.makeText(
                        this@PhoneLoginActivity,
                        "OTP sent successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    val intent = Intent(
                        this@PhoneLoginActivity,
                        OtpActivity::class.java
                    )

                    intent.putExtra(
                        "verificationId",
                        verificationId
                    )

                    intent.putExtra(
                        "phoneNumber",
                        phoneNumber
                    )

                    startActivity(intent)
                }
            })
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    private fun signInWithCredential(
        credential: com.google.firebase.auth.PhoneAuthCredential
    ) {

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    Toast.makeText(
                        this,
                        "Login successful",
                        Toast.LENGTH_SHORT
                    ).show()

                    openMainActivity()

                } else {

                    Toast.makeText(
                        this,
                        task.exception?.message
                            ?: "Login failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun showLoading(show: Boolean) {

        binding.progressBar.visibility =
            if (show)
                android.view.View.VISIBLE
            else
                android.view.View.GONE

        binding.btnSendOtp.isEnabled = !show
    }

    private fun openMainActivity() {

        val intent = Intent(
            this,
            HomeActivity::class.java
        )

        startActivity(intent)

        finish()
    }
}