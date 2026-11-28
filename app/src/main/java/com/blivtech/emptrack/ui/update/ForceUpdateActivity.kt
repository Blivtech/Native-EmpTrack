package com.blivtech.emptrack.ui.update

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.blivtech.emptrack.databinding.ActivityForceUpdateBinding
import com.blivtech.emptrack.utils.UpdateManager

/**
 * Fallback blocking screen (variant 1). Shown when you want a custom force-update page
 * instead of (or alongside) Google's IMMEDIATE UI — e.g. when driving force-update from
 * your own backend version check. The "Update Now" button opens the Play Store.
 *
 * Launch with optional extras: putExtra("currentVersion","v1.0.3"), putExtra("latestVersion","v1.2.0").
 * It's fully blocking: back is disabled.
 */
class ForceUpdateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForceUpdateBinding
    private lateinit var updateManager: UpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForceUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateManager = UpdateManager(this)

        val current = intent.getStringExtra("currentVersion")
        val latest  = intent.getStringExtra("latestVersion")
        if (current != null) binding.tvCurrent.text = current
        if (latest != null) binding.tvLatest.text = latest
        binding.versionRow.visibility =
            if (current != null || latest != null) View.VISIBLE else View.GONE

        binding.btnUpdate.setOnClickListener { updateManager.openPlayStore() }
    }

    // 🔒 fully blocking — can't back out
    override fun onBackPressed() { /* no-op */ }
}