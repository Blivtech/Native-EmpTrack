package com.blivtech.emptrack.ui.profile

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.blivtech.emptrack.databinding.ActivityProfileBinding
import com.blivtech.emptrack.ui.BaseActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityProfileBinding
    @Inject lateinit var preferenceManager: PreferenceManager


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadProfile()
        setupNav()
    }

    // ─────────────────────────────────────────
    // Load profile (TODO: from PreferenceManager / API)
    // ─────────────────────────────────────────
    private fun loadProfile() {
        lifecycleScope.launch {
            combine(
                preferenceManager.userName,
                preferenceManager.userType,
                preferenceManager.phoneNumber,
                preferenceManager.email
            ) { name, role, phone, email ->
                ProfileData(
                    name = name,
                    role = role,
                    phone = phone,
                    email = email
                )
            }.collectLatest { profile ->

                binding.tvName.text = profile.name
                binding.tvRole.text =  "Manager"
                binding.tvPhone.text = profile.phone

                binding.tvAvatar.text =
                    profile.name
                        .trim()
                        .firstOrNull()
                        ?.uppercaseChar()
                        ?.toString()
                        ?: "U"

                binding.tvInfoName.text = profile.name
                binding.tvInfoPhone.text = profile.phone
                binding.tvInfoEmail.text = profile.email
                binding.tvInfoUserType.text = "Manager"
            }
        }
    }



    private fun setupNav() {
        binding.ivBack.setOnClickListener { finish() }

        val openEdit = {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        binding.ivEdit.setOnClickListener { openEdit() }
        binding.btnEditProfile.setOnClickListener { openEdit() }

        binding.btnChangePassword.setOnClickListener {
            startActivity(Intent(this, ChangePasswordActivity::class.java))
        }

        binding.btnLogout.setOnClickListener { confirmLogout() }
    }

    // ─────────────────────────────────────────
    // Logout -> confirm -> clear session -> Login
    // ─────────────────────────────────────────
    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Log out?")
            .setMessage("You'll need to sign in again to use EmpTrack.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Log out") { _, _ -> doLogout() }
            .show()
    }

    private fun doLogout() {
        // TODO: clear your session, e.g. lifecycleScope.launch { preferenceManager.clearSession() }

        // Go to Login and clear the back stack.
        // Replace with your LoginActivity if you prefer an explicit target:
        //   val i = Intent(this, com.blivtech.emptrack.ui.login.LoginActivity::class.java)
        val i = packageManager.getLaunchIntentForPackage(packageName)
        i?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        finish()
    }

    data class ProfileData(
        val name: String,
        val role: String,
        val phone: String,
        val email: String
    )
}
