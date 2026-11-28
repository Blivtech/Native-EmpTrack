package com.blivtech.emptrack

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.databinding.ActivityOtpBinding
import com.blivtech.emptrack.ui.home.HomeActivity
import com.blivtech.emptrack.ui.login.LoginViewModel
import com.blivtech.emptrack.utils.Resource
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class OtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpBinding

    private lateinit var auth: FirebaseAuth

    private val loginViewModel: LoginViewModel by viewModels()

    private var verificationId: String? = null

    private var phoneNumber: String? = null

    private var purpose: String = "LOGIN"

    private var resendToken:
            PhoneAuthProvider.ForceResendingToken? = null

    private var resendTimer: CountDownTimer? = null

    private lateinit var boxes: List<EditText>


    // ============================================================
    // ON CREATE
    // ============================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding =
            ActivityOtpBinding.inflate(layoutInflater)

        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // --------------------------------------------------------
        // Get Intent Data
        // --------------------------------------------------------

        verificationId =
            intent.getStringExtra("verificationId")

        phoneNumber =
            intent.getStringExtra("phoneNumber")

        purpose =
            intent.getStringExtra("purpose")
                ?: "LOGIN"


        // --------------------------------------------------------
        // Display Phone Number
        // --------------------------------------------------------

        binding.tvPhone.text =
            "Code sent to $phoneNumber"


        // --------------------------------------------------------
        // Buttons
        // --------------------------------------------------------

        binding.btnVerifyOtp.setOnClickListener {
            verifyOtp()
        }

        binding.ivBack.setOnClickListener {
            finish()
        }


        // --------------------------------------------------------
        // OTP
        // --------------------------------------------------------

        setupOtpBoxes()


        // --------------------------------------------------------
        // Resend
        // --------------------------------------------------------

        setupResend()

        startResendTimer()


        // --------------------------------------------------------
        // Observe Backend OTP Login
        // --------------------------------------------------------

        observeFirebaseLogin()
    }


    // ============================================================
    // OTP BOXES
    // ============================================================

    private fun setupOtpBoxes() {

        boxes = listOf(
            binding.otp1,
            binding.otp2,
            binding.otp3,
            binding.otp4,
            binding.otp5,
            binding.otp6
        )


        boxes.forEachIndexed { index, box ->

            box.addTextChangedListener(
                object : TextWatcher {

                    override fun afterTextChanged(
                        s: Editable?
                    ) {

                        if (!s.isNullOrEmpty()) {

                            // Move to next box
                            if (index < boxes.size - 1) {

                                boxes[index + 1]
                                    .requestFocus()
                            }

                        } else {

                            // Move back when deleting
                            if (index > 0) {

                                boxes[index - 1]
                                    .requestFocus()
                            }
                        }
                    }

                    override fun beforeTextChanged(
                        s: CharSequence?,
                        start: Int,
                        count: Int,
                        after: Int
                    ) {
                    }

                    override fun onTextChanged(
                        s: CharSequence?,
                        start: Int,
                        before: Int,
                        count: Int
                    ) {
                    }
                }
            )
        }
    }


    // ============================================================
    // GET OTP
    // ============================================================

    private fun currentOtp(): String {

        return boxes.joinToString("") {

            it.text
                .toString()
                .trim()
        }
    }


    // ============================================================
    // VERIFY OTP
    // ============================================================

    private fun verifyOtp() {

        val otp = currentOtp()


        // --------------------------------------------------------
        // Validate OTP
        // --------------------------------------------------------

        if (otp.length != 6) {

            Toast.makeText(
                this,
                "Enter 6 digit OTP",
                Toast.LENGTH_SHORT
            ).show()

            return
        }


        // --------------------------------------------------------
        // Verification ID
        // --------------------------------------------------------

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


        // --------------------------------------------------------
        // Firebase Credential
        // --------------------------------------------------------

        val credential =
            PhoneAuthProvider.getCredential(
                id,
                otp
            )


        // --------------------------------------------------------
        // Firebase Verify
        // --------------------------------------------------------

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    /*
                     * OTP verified successfully.
                     *
                     * Now get Firebase ID token.
                     *
                     * IMPORTANT:
                     * This is NOT your application JWT.
                     *
                     * We use this only as proof that
                     * Firebase verified the phone.
                     */

                    auth.currentUser
                        ?.getIdToken(true)
                        ?.addOnCompleteListener { tokenTask ->

                            if (tokenTask.isSuccessful) {

                                val idToken =
                                    tokenTask.result?.token

                                showLoading(false)

                                onVerified(idToken)

                            } else {

                                showLoading(false)

                                Toast.makeText(
                                    this,
                                    "Unable to get Firebase verification",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }

                } else {

                    showLoading(false)

                    Toast.makeText(
                        this,
                        task.exception?.message
                            ?: "Invalid OTP",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }


    // ============================================================
    // AFTER OTP VERIFIED
    // ============================================================

    private fun onVerified(idToken: String?) {

        when (purpose) {


            // ====================================================
            // LOGIN
            // ====================================================

            "LOGIN" -> {

                if (idToken.isNullOrBlank()) {

                    Toast.makeText(
                        this,
                        "Firebase verification failed",
                        Toast.LENGTH_LONG
                    ).show()

                    return
                }


                /*
                 * IMPORTANT:
                 *
                 * Don't directly open HomeActivity.
                 *
                 * First call backend:
                 *
                 * POST /api/auth/login/firebase
                 *
                 * Backend verifies Firebase token,
                 * finds user and returns LoginResponse.
                 */

                loginViewModel.loginWithFirebase(
                    idToken = idToken
                )
            }


            // ====================================================
            // SIGNUP
            // ====================================================

            "SIGNUP" -> {

                setResult(
                    RESULT_OK,
                    Intent().apply {

                        putExtra(
                            "idToken",
                            idToken
                        )

                        putExtra(
                            "phoneNumber",
                            phoneNumber
                        )
                    }
                )

                finish()
            }


            // ====================================================
            // FORGOT PASSWORD
            // ====================================================

            "FORGOT" -> {

                startActivity(
                    Intent(
                        this,
                        ResetPasswordActivity::class.java
                    ).apply {

                        putExtra(
                            "phoneNumber",
                            phoneNumber
                        )

                        putExtra(
                            "idToken",
                            idToken
                        )
                    }
                )

                finish()
            }
        }
    }


    // ============================================================
    // OBSERVE FIREBASE LOGIN BACKEND
    // ============================================================

    private fun observeFirebaseLogin() {

        loginViewModel.firebaseLoginState
            .observe(this) { result ->

                when (result) {


                    // ------------------------------------------------
                    // LOADING
                    // ------------------------------------------------

                    is Resource.Loading -> {

                        showLoading(true)
                    }


                    // ------------------------------------------------
                    // SUCCESS
                    // ------------------------------------------------

                    is Resource.Success -> {

                        showLoading(false)

                        val data =
                            result.data


                        /*
                         * Same LoginResponse as
                         * normal password login.
                         */

                        lifecycleScope.launch {

                            loginViewModel.saveLoginData(

                                /*
                                 * OTP login doesn't have JWT.
                                 *
                                 * Backend returns token = null.
                                 *
                                 * Therefore save empty string.
                                 */

                                token = data.token ?: "",

                                btCode =
                                    data.btCode,

                                userName =
                                    data.displayName,

                                phone =
                                    data.phoneNumber,

                                mail =
                                    data.email ?: "",

                                userType =
                                    data.userType
                            )


                            // ----------------------------------------
                            // Go Home
                            // ----------------------------------------

                            startActivity(
                                Intent(
                                    this@OtpActivity,
                                    HomeActivity::class.java
                                ).apply {

                                    putExtra(
                                        "btCode",
                                        data.btCode
                                    )

                                    putExtra(
                                        "fromLogin",
                                        true
                                    )
                                }
                            )


                            /*
                             * Remove Login + OTP activities.
                             */

                            finishAffinity()
                        }
                    }


                    // ------------------------------------------------
                    // ERROR
                    // ------------------------------------------------

                    is Resource.Error -> {

                        showLoading(false)

                        Toast.makeText(
                            this,
                            result.message,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
    }


    // ============================================================
    // RESEND OTP
    // ============================================================

    private fun setupResend() {

        binding.tvResend.setOnClickListener {

            if (!binding.tvResend.isEnabled) {
                return@setOnClickListener
            }


            val phone = phoneNumber

            if (phone.isNullOrEmpty()) {

                Toast.makeText(
                    this,
                    "Phone number missing",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }


            showLoading(true)


            val builder =
                PhoneAuthOptions
                    .newBuilder(auth)

                    .setPhoneNumber(phone)

                    .setTimeout(
                        60L,
                        TimeUnit.SECONDS
                    )

                    .setActivity(this)

                    .setCallbacks(
                        object :
                            PhoneAuthProvider
                            .OnVerificationStateChangedCallbacks() {


                            // ----------------------------------------
                            // Auto Verification
                            // ----------------------------------------

                            override fun onVerificationCompleted(
                                credential: PhoneAuthCredential
                            ) {

                                auth.signInWithCredential(
                                    credential
                                ).addOnCompleteListener(
                                    this@OtpActivity
                                ) { task ->

                                    if (task.isSuccessful) {

                                        auth.currentUser
                                            ?.getIdToken(true)
                                            ?.addOnCompleteListener { tokenTask ->

                                                showLoading(false)

                                                if (tokenTask.isSuccessful) {

                                                    val token =
                                                        tokenTask.result?.token

                                                    onVerified(token)

                                                } else {

                                                    Toast.makeText(
                                                        this@OtpActivity,
                                                        "Firebase verification failed",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }

                                    } else {

                                        showLoading(false)

                                        Toast.makeText(
                                            this@OtpActivity,
                                            task.exception?.message
                                                ?: "OTP verification failed",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }


                            // ----------------------------------------
                            // Verification Failed
                            // ----------------------------------------

                            override fun onVerificationFailed(
                                e: FirebaseException
                            ) {

                                showLoading(false)

                                Toast.makeText(
                                    this@OtpActivity,
                                    e.message
                                        ?: "OTP resend failed",
                                    Toast.LENGTH_LONG
                                ).show()
                            }


                            // ----------------------------------------
                            // Code Sent
                            // ----------------------------------------

                            override fun onCodeSent(
                                id: String,
                                token:
                                PhoneAuthProvider
                                .ForceResendingToken
                            ) {

                                showLoading(false)

                                verificationId = id

                                resendToken = token

                                Toast.makeText(
                                    this@OtpActivity,
                                    "OTP resent",
                                    Toast.LENGTH_SHORT
                                ).show()

                                startResendTimer()
                            }
                        }
                    )


            /*
             * Firebase provides a resend token.
             *
             * Use it when available.
             */

            resendToken?.let {

                builder.setForceResendingToken(it)
            }


            PhoneAuthProvider
                .verifyPhoneNumber(
                    builder.build()
                )
        }
    }


    // ============================================================
    // RESEND TIMER
    // ============================================================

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

                    binding.tvResend.text =
                        "Resend OTP in ${
                            millisUntilFinished / 1000
                        }s"
                }


                override fun onFinish() {

                    binding.tvResend.text =
                        "Resend OTP"

                    binding.tvResend.isEnabled =
                        true
                }
            }.start()
    }


    // ============================================================
    // LOADING
    // ============================================================

    private fun showLoading(show: Boolean) {

        binding.progressBar.visibility =
            if (show) {
                View.VISIBLE
            } else {
                View.GONE
            }


        binding.btnVerifyOtp.isEnabled =
            !show
    }


    // ============================================================
    // DESTROY
    // ============================================================

    override fun onDestroy() {

        resendTimer?.cancel()

        super.onDestroy()
    }
}