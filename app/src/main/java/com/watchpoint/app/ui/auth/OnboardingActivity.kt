package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.watchpoint.app.R

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNext: MaterialButton
    private lateinit var tvSkip: TextView
    private lateinit var dotsContainer: LinearLayout
    private lateinit var prefs: SharedPreferences

    private val slides = listOf(
        OnboardingSlide(
            title = "Secure What\nMatters Most",
            subtitle = "Use smart safety tools, emergency alerts, and check-ins to stay prepared in uncertain situations.",
            illustrationRes = R.drawable.ic_onboarding_shield
        ),
        OnboardingSlide(
            title = "Real-Time\nAlerts & Updates",
            subtitle = "Stay informed with quick notifications and emergency updates when safety matters most.",
            illustrationRes = R.drawable.ic_onboarding_shield
        ),
        OnboardingSlide(
            title = "Stay Connected\nDuring Emergencies",
            subtitle = "Quick alerts, safety check-ins, and emergency contact support when you need assistance.",
            illustrationRes = R.drawable.ic_onboarding_shield
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        viewPager = findViewById(R.id.viewPager)
        btnNext = findViewById(R.id.btnNext)
        tvSkip = findViewById(R.id.tvSkip)
        dotsContainer = findViewById(R.id.dotsContainer)

        viewPager.adapter = OnboardingAdapter(slides)
        setupDots()

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDots(position)
                updateButton(position)
            }
        })

        btnNext.setOnClickListener {
            val current = viewPager.currentItem
            if (current < slides.size - 1) {
                viewPager.currentItem = current + 1
            } else {
                goToLogin()
            }
        }

        tvSkip.setOnClickListener {
            goToLogin()
        }
    }

    private fun setupDots() {
        dotsContainer.removeAllViews()
        slides.forEachIndexed { index, _ ->
            val dot = View(this).apply {
                val size = if (index == 0) dpToPx(10) else dpToPx(8)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = dpToPx(5)
                    marginEnd = dpToPx(5)
                }
                background = if (index == 0)
                    getDrawable(R.drawable.dot_active)
                else
                    getDrawable(R.drawable.dot_inactive)
            }
            dotsContainer.addView(dot)
        }
    }

    private fun updateDots(position: Int) {
        for (i in 0 until dotsContainer.childCount) {
            val dot = dotsContainer.getChildAt(i)
            val isActive = i == position
            val size = if (isActive) dpToPx(10) else dpToPx(8)
            dot.layoutParams = (dot.layoutParams as LinearLayout.LayoutParams).apply {
                width = size
                height = size
            }
            dot.background = if (isActive)
                getDrawable(R.drawable.dot_active)
            else
                getDrawable(R.drawable.dot_inactive)
        }
    }

    private fun updateButton(position: Int) {
        btnNext.text = if (position == slides.size - 1) "Get Started" else "Next"
    }

    private fun goToLogin() {
        prefs.edit().putBoolean("onboarding_shown", true).apply()
        startActivity(Intent(this, GuidelinesActivity::class.java))
        finish()
    }

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).toInt()

    // ─── Data model ──────────────────────────────────────────────────────────────
    data class OnboardingSlide(
        val title: String,
        val subtitle: String,
        val illustrationRes: Int
    )

    // ─── Adapter ─────────────────────────────────────────────────────────────────
    inner class OnboardingAdapter(private val items: List<OnboardingSlide>) :
        RecyclerView.Adapter<OnboardingAdapter.SlideVH>() {

        inner class SlideVH(view: View) : RecyclerView.ViewHolder(view) {
            val ivIllustration: ImageView = view.findViewById(R.id.ivIllustration)
            val tvTitle: TextView = view.findViewById(R.id.tvTitle)
            val tvSubtitle: TextView = view.findViewById(R.id.tvSubtitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideVH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_onboarding_slide, parent, false)
            return SlideVH(view)
        }

        override fun onBindViewHolder(holder: SlideVH, position: Int) {
            val slide = items[position]
            holder.tvTitle.text = slide.title
            holder.tvSubtitle.text = slide.subtitle
            holder.ivIllustration.setImageResource(slide.illustrationRes)
        }

        override fun getItemCount() = items.size
    }
}