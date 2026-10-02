package com.blivtech.emptrack

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.databinding.ActivityOtpBinding
import com.blivtech.emptrack.ui.home.HomeActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthProvider

class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding
    private lateinit var auth: FirebaseAuth

    private var verificationId: String? = null
    private var phoneNumber: String? = null

    private var resendTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        verificationId =
            intent.getStringExtra("verificationId")

        phoneNumber =
            intent.getStringExtra("phoneNumber")

        binding.tvPhone.text =
            "OTP sent to $phoneNumber"

        binding.btnVerifyOtp.setOnClickListener {
            verifyOtp()
        }

        startResendTimer()
    }

    private fun verifyOtp() {

        val otp =
            binding.etOtp.text.toString().trim()

        if (otp.length != 6) {

            binding.etOtp.error =
                "Enter 6 digit OTP"

            return
        }

        val id = verificationId

        if (id.isNullOrEmpty()) {

            Toast.makeText(
                this,
                "Verification ID missing",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        showLoading(true)

        val credential =
            PhoneAuthProvider.getCredential(
                id,
                otp
            )

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->

                showLoading(false)

                if (task.isSuccessful) {

                    val user = auth.currentUser

                    Toast.makeText(
                        this,
                        "OTP verified successfully",
                        Toast.LENGTH_SHORT
                    ).show()

                    /*
                     * Firebase user information
                     */
                    val uid = user?.uid
                    val phone = user?.phoneNumber

                    println("Firebase UID = $uid")
                    println("Phone = $phone")

                    openMainActivity()

                } else {

                    Toast.makeText(
                        this,
                        task.exception?.message
                            ?: "Invalid OTP",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun startResendTimer() {

        binding.tvResend.isEnabled = false

        resendTimer?.cancel()

        resendTimer =
            object : CountDownTimer(
                60000,
                1000
            ) {

                override fun onTick(
                    millisUntilFinished: Long
                ) {

                    val seconds =
                        millisUntilFinished / 1000

                    binding.tvResend.text =
                        "Resend OTP in ${seconds}s"
                }

                override fun onFinish() {

                    binding.tvResend.text =
                        "Resend OTP"

                    binding.tvResend.isEnabled =
                        true
                }

            }.start()
    }

    private fun showLoading(
        show: Boolean
    ) {

        binding.progressBar.visibility =
            if (show)
                View.VISIBLE
            else
                View.GONE

        binding.btnVerifyOtp.isEnabled =
            !show
    }

    private fun openMainActivity() {

        val intent =
            Intent(
                this,
                HomeActivity::class.java
            )

        startActivity(intent)

        finish()
    }

    override fun onDestroy() {

        resendTimer?.cancel()

        super.onDestroy()
    }
}