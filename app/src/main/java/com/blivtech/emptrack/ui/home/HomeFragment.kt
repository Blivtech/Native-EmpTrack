package com.blivtech.emptrack.ui.home

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.MarginPageTransformer
import androidx.viewpager2.widget.ViewPager2
import com.blivtech.emptrack.R
import com.blivtech.emptrack.data.local.entity.CompanyEntity
import com.blivtech.emptrack.data.local.entity.ShiftEntity
import com.blivtech.emptrack.data.model.Banner
import com.blivtech.emptrack.data.model.SubStatus
import com.blivtech.emptrack.databinding.FragmentHomeBinding
import com.blivtech.emptrack.ui.advance.AddEntryActivity
import com.blivtech.emptrack.ui.attendance.AttendanceHomeFragment
import com.blivtech.emptrack.ui.company.CompanyListActivity
import com.blivtech.emptrack.ui.missed.MissedDataActivity
import com.blivtech.emptrack.ui.product.ProductListActivity
import com.blivtech.emptrack.ui.report.WorkReportActivity
import com.blivtech.emptrack.ui.salary.SalaryListActivity
import com.blivtech.emptrack.ui.shiftplan.ShiftPlanActivity
import com.blivtech.emptrack.ui.subscription.SubscriptionActivity
import com.blivtech.emptrack.ui.subscription.SubscriptionViewModel
import com.blivtech.emptrack.ui.workentry.EmployeeSelectionActivity
import com.blivtech.emptrack.ui.workers.DailyEntryActivity
import com.blivtech.emptrack.utils.PreferenceManager
import com.blivtech.emptrack.utils.Resource
import com.blivtech.emptrack.utils.SubscriptionGate
import com.blivtech.emptrack.utils.SyncEventBus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val subVm: SubscriptionViewModel by viewModels()

    private lateinit var adapter: DashboardAdapter
    private val viewModel: HomeViewModel by viewModels()

    @Inject
    lateinit var preferenceManager: PreferenceManager

    private var currentCompany: CompanyEntity? = null
    private var currentShifts  = listOf<ShiftEntity>()
    private var selectedCompanyCode = ""
    private var selectedCompanyName = ""
    private var btCode = ""

    // ✅ Missed Dates → "Mark" returns a date → open the Attendance tab on that date
    private val missedLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val date = result.data?.getStringExtra(MissedDataActivity.EXTRA_ATTENDANCE_DATE)
            ?: return@registerForActivityResult
        findNavController().navigate(
            R.id.attendanceFragment,
            Bundle().apply { putString(AttendanceHomeFragment.ARG_DATE, date) }
        )
    }

    // ── Banner carousel ──
    private lateinit var bannerAdapter: BannerAdapter
    private var bannerCount = 0
    private val bannerHandler = Handler(Looper.getMainLooper())
    private val bannerRunnable = object : Runnable {
        override fun run() {
            if (bannerCount == 0) return
            val next = (binding.vpBanner.currentItem + 1) % bannerCount
            binding.vpBanner.setCurrentItem(next, true)
            bannerHandler.postDelayed(this, 4200)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setGreeting()
        setupBanners()
        setupModules()
        setupAvatarClick()
        //observeData()
        observeSyncBus()
        observeSubscription()
    }


    private fun setGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        binding.tvGreeting.text = when {
            hour < 12 -> "Good morning,"
            hour < 17 -> "Good afternoon,"
            else      -> "Good evening,"
        }
    }


    private fun setupBanners() {
        val banners = listOf(
            Banner("New", "Monthly reports, one tap",
                "Export attendance & piece-rate pay to PDF or Excel.",
                "Try it", R.drawable.bg_banner_blue),
            Banner("Coming soon", "Biometric integration",
                "Pull attendance straight from your device.",
                "Learn more", R.drawable.bg_banner_teal),
            Banner("Live now", "Work-Based Pay is on",
                "Log pieces — rates & names resolve automatically.",
                "Open module", R.drawable.bg_banner_purple)
        )
        bannerCount = banners.size

        bannerAdapter = BannerAdapter(banners) { banner ->
            // TODO: route the CTA (e.g. open a module / report screen)
        }

        binding.vpBanner.apply {
            adapter = bannerAdapter
            offscreenPageLimit = 1
            clipToPadding = false
            clipChildren = false
            // peek + gap like the mock
            (getChildAt(0) as RecyclerView).apply {
                setPadding(dp(16), 0, dp(16), 0)
                clipToPadding = false
            }
            setPageTransformer(MarginPageTransformer(dp(12)))
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) = updateDots(position)
            })
        }

        buildDots(bannerCount)
    }

    private fun buildDots(count: Int) {
        binding.dotsContainer.removeAllViews()
        repeat(count) {
            val dot = View(requireContext())
            val lp = LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(6) }
            dot.layoutParams = lp
            dot.background = makeDot(false)
            binding.dotsContainer.addView(dot)
        }
        updateDots(0)
    }

    private fun updateDots(selected: Int) {
        for (i in 0 until binding.dotsContainer.childCount) {
            val dot = binding.dotsContainer.getChildAt(i)
            val lp = dot.layoutParams as LinearLayout.LayoutParams
            lp.width = if (i == selected) dp(20) else dp(7)
            dot.layoutParams = lp
            dot.background = makeDot(i == selected)
        }
    }

    private fun makeDot(active: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(4).toFloat()
        setColor(Color.parseColor(if (active) "#2563EB" else "#C3CEDE"))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun setupAvatarClick() {
        binding.tvAvatar.setOnClickListener {
            (activity as? HomeActivity)?.openDrawer()
        }
        binding.ivplan.setOnClickListener {
            startActivity(Intent(requireContext(), SubscriptionActivity::class.java))
        }
    }

    // ─────────────────────────────────
    // ✅ Modules grid — now 3 columns, compact tiles
    // ─────────────────────────────────
    private fun setupModules() {
        adapter = DashboardAdapter(viewModel.items) { card ->
            navigateToModule(card.title)
        }
        binding.rvModules.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            this.adapter  = this@HomeFragment.adapter
        }
    }

    private fun navigateToModule(name: String) {
        val navController = findNavController()
        when (name) {
            "Overtime" -> openAddEntry("OVERTIME")

            "Advance" -> openAddEntry("ADVANCE")

            "Bonus" -> openAddEntry("BONUS")

            "Employee"   -> navController.navigate(R.id.employeeFragment)
            "Attendance" -> navController.navigate(R.id.attendanceFragment)
            "Reports"    -> navController.navigate(R.id.reportsFragment)

            "Product" -> startActivity(
                Intent(requireContext(), ProductListActivity::class.java).apply {
                    putExtra("companyCode", currentCompany?.companyCode ?: "")
                }
            )
            "Salary" -> {
                startActivity(Intent(requireContext(), SalaryListActivity::class.java))
            }
            "Missed Dates" -> missedLauncher.launch(
                Intent(requireContext(), MissedDataActivity::class.java)
            )
            "Extra Pay & Advances" -> startActivity(
                Intent(requireContext(), AddEntryActivity::class.java).apply {
                    putExtra("btCode", btCode)
                    putExtra("companyName", selectedCompanyName)
                    putExtra("companyCode", selectedCompanyCode)
                }
            )
            "Work-Based Pay" -> startActivity(
                Intent(requireContext(), EmployeeSelectionActivity::class.java).apply {
                    putExtra("btCode", btCode)
                    putExtra("companyName", selectedCompanyName)
                    putExtra("companyCode", selectedCompanyCode)
                }
            )
            "Shift Management" -> startActivity(
                Intent(requireContext(), ShiftPlanActivity::class.java)
            )
        }
    }

    private fun openAddEntry(entryType: String) {
        startActivity(
            Intent(requireContext(), AddEntryActivity::class.java).apply {
                putExtra("btCode", btCode)
                putExtra("companyName", selectedCompanyName)
                putExtra("companyCode", selectedCompanyCode)
                putExtra("entryType", entryType)
            }
        )
    }

    // ─────────────────────────────────
    // ✅ Observe data
    // ─────────────────────────────────
    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val savedCompanyCode = preferenceManager.selectedCompanyCode.first()

            viewModel.getCompanies().observe(viewLifecycleOwner) { companies ->
                if (companies.isNotEmpty()) {
                    val company = companies.find {
                        it.companyCode == savedCompanyCode
                    } ?: companies.first()
                    currentCompany = company
                } else {
                    // startActivity(Intent(requireContext(), CompanyListActivity::class.java))
                }
            }

            val name = preferenceManager.userName.first()
            val initials = name.split(" ")
                .take(2).joinToString("") { it.first().uppercase() }
            binding.tvUserName.text = name
            binding.tvAvatar.text   = initials
        }
    }

    private fun observeSyncBus() {
        SyncEventBus.syncCompleted.observe(viewLifecycleOwner) {
            observeData()
        }
    }

    override fun onResume() {
        super.onResume()
        observeData()
        bannerHandler.postDelayed(bannerRunnable, 4200)   // start auto-scroll
        viewLifecycleOwner.lifecycleScope.launch {
            btCode = preferenceManager.btCode.first()
            selectedCompanyCode = preferenceManager.selectedCompanyCode.first()
            selectedCompanyName = preferenceManager.selectedCompanyName.first()
            binding.tvCompanyName.text = selectedCompanyName
            if (btCode.isNotBlank()) gateCheck()
            if(selectedCompanyCode.isEmpty()){
                startActivity(Intent(requireContext(), CompanyListActivity::class.java))
            }
        }


    }

    override fun onPause() {
        super.onPause()
        bannerHandler.removeCallbacks(bannerRunnable)      // stop auto-scroll
    }

    override fun onDestroyView() {
        bannerHandler.removeCallbacks(bannerRunnable)
        super.onDestroyView()
        _binding = null
    }

    private fun gateCheck() {
        val ctx = requireContext()
        if (SubscriptionGate.needsApiCheck(ctx)) {
            subVm.checkStatus(btCode)                       // call API
        } else {
            SubscriptionGate.cachedStatus(ctx)?.let { applyStatus(it) }   // use cache, no API
        }
    }

    private fun observeSubscription() {
        subVm.status.observe(viewLifecycleOwner) { res ->
            if (res is Resource.Success) {
                SubscriptionGate.cache(requireContext(), res.data)
                applyStatus(res.data)
            } else if (res is Resource.Error) {
                SubscriptionGate.cachedStatus(requireContext())?.let { applyStatus(it) }
            }
        }
    }

    private fun applyStatus(s: SubStatus) {
        val ctx = requireContext()
        if (!SubscriptionGate.isAllowed(ctx, s)) {
            startActivity(Intent(ctx, SubscriptionActivity::class.java).apply {
                putExtra("blocked", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            requireActivity().finish()
            return
        }
        showPlanChip(s)
    }

    private fun showPlanChip(s: SubStatus) {
        val chip = binding.chipPlan

        // Decide whether to show the chip at all
        val show = when (s.status.uppercase()) {
            "TRIAL"   -> true                    // always show during trial
            "PENDING" -> true                    // show "under verification"
            "ACTIVE"  -> s.daysLeft in 0..7      // ✅ only show if expiring within 7 days
            else      -> false                    // EXPIRED handled by the gate (blocks), no chip
        }

        if (!show) {
            chip.chipRoot.visibility = View.GONE
            binding.ivplan.visibility = View.VISIBLE
            return
        }

        chip.chipRoot.visibility = View.VISIBLE
        binding.ivplan.visibility = View.GONE
        when (s.status.uppercase()) {
            "TRIAL" -> {
                chip.tvChipTitle.text = "Free trial · ${s.daysLeft} days left"
                chip.tvChipSub.text = "Subscribe to keep access"
            }
            "ACTIVE" -> {
                // expiring soon (≤ 7 days)
                chip.tvChipTitle.text = "${pretty(s.plan)} plan · expiring soon"
                chip.tvChipSub.text = "Expires in ${s.daysLeft} days · tap to renew"
            }
            "PENDING" -> {
                val h = SubscriptionGate.graceHoursLeft(requireContext())
                chip.tvChipTitle.text = "Payment under verification"
                chip.tvChipSub.text = if (h > 0) "Access for ~$h h while we verify" else "Verifying your payment"
            }
        }
        chip.chipRoot.setOnClickListener {
            startActivity(Intent(requireContext(), SubscriptionActivity::class.java))
        }

    }

    private fun pretty(p: String?) = when (p?.uppercase()) {
        "PREMIUM" -> "Premium"; "STANDARD" -> "Standard"; else -> p ?: ""
    }



}