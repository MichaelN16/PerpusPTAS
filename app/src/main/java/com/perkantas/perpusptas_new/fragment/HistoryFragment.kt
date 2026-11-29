package com.perkantas.perpusptas_new.fragment

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.perkantas.perpusptas_new.R
import com.perkantas.perpusptas_new.adapter.HistoryPagerAdapter
import com.perkantas.perpusptas_new.auth.SessionManager
import com.perkantas.perpusptas_new.databinding.FragmentHistoryBinding
import com.perkantas.perpusptas_new.model.RentStatus
import com.perkantas.perpusptas_new.retrofit.ApiClient

class HistoryFragment : Fragment() {
    private lateinit var binding: FragmentHistoryBinding
    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient

    private val tabAnimators = mutableMapOf<Int, ValueAnimator>()
    private val tabCurrentBgColors = mutableMapOf<Int, Int>()
    private val tabCurrentStrokeColors = mutableMapOf<Int, Int>()

    private data class CategoryTabStyle(
        val iconRes: Int,
        val accentColorRes: Int
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentHistoryBinding.inflate(inflater, container, false)

        sessionManager = SessionManager(requireContext())
        apiClient = ApiClient()

        viewPager = binding.viewPager
        tabLayout = binding.tabLayout

        setupViewPager()

        return binding.root
    }

    override fun onDestroyView() {
        tabAnimators.values.forEach { it.cancel() }
        tabAnimators.clear()
        tabCurrentBgColors.clear()
        tabCurrentStrokeColors.clear()
        super.onDestroyView()
    }

    private fun setupViewPager() {
        val rentStatusList = listOf(
            RentStatus("pending", "Menunggu"),
            RentStatus("renting", "Meminjam"),
            RentStatus("overdue", "Terlambat"),
            RentStatus("finish", "Selesai")
        )

        val adapter = HistoryPagerAdapter(requireActivity(), rentStatusList)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = rentStatusList[position].value
        }.attach()

        setupCategoryTabs(rentStatusList)
        applyTabSpacing()
    }

    private fun setupCategoryTabs(rentStatusList: List<RentStatus>) {
        val selectedPosition = tabLayout.selectedTabPosition.coerceAtLeast(0)
        (tabLayout.getChildAt(0) as? ViewGroup)?.apply {
            clipChildren = false
            clipToPadding = false
        }

        for (index in rentStatusList.indices) {
            val tab = tabLayout.getTabAt(index) ?: continue
            val style = styleForStatus(rentStatusList[index].key)
            val customView = layoutInflater.inflate(R.layout.item_history_category_tab, tabLayout, false)
            val tabIcon = customView.findViewById<ImageView>(R.id.tabIcon)
            val tabTitle = customView.findViewById<TextView>(R.id.tabTitle)

            customView.background = customView.background?.mutate()
            tabIcon.setImageResource(style.iconRes)
            tabTitle.text = rentStatusList[index].value

            tab.customView = customView
            (tab.view as? ViewGroup)?.apply {
                clipChildren = false
                clipToPadding = false
            }

            applyTabStateImmediate(
                tab = tab,
                style = style,
                isSelected = index == selectedPosition
            )

            // Subtle entrance stagger animation when opening History
            customView.alpha = 0f
            customView.translationY = 14f
            customView.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(index * 45L)
                .setDuration(260L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                val position = tab.position
                val style = styleForStatus(rentStatusList.getOrNull(position)?.key.orEmpty())
                animateTabState(tab, style, isSelected = true)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                val position = tab.position
                val style = styleForStatus(rentStatusList.getOrNull(position)?.key.orEmpty())
                animateTabState(tab, style, isSelected = false)
            }

            override fun onTabReselected(tab: TabLayout.Tab) {
                val tabIcon = tab.customView?.findViewById<ImageView>(R.id.tabIcon) ?: return
                tabIcon.animate().cancel()
                tabIcon.animate()
                    .scaleX(1.18f)
                    .scaleY(1.18f)
                    .setDuration(110L)
                    .withEndAction {
                        tabIcon.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(160L)
                            .setInterpolator(OvershootInterpolator(2f))
                            .start()
                    }
                    .start()
            }
        })
    }

    private fun styleForStatus(key: String): CategoryTabStyle {
        return when (key) {
            "pending" -> CategoryTabStyle(R.drawable.ic_history_status_pending, R.color.history_tab_pending)
            "renting" -> CategoryTabStyle(R.drawable.ic_history_status_renting, R.color.history_tab_renting)
            "overdue" -> CategoryTabStyle(R.drawable.ic_history_status_overdue, R.color.history_tab_overdue)
            "finish" -> CategoryTabStyle(R.drawable.ic_history_status_finish, R.color.history_tab_finish)
            else -> CategoryTabStyle(R.drawable.ic_history_status_renting, R.color.history_tab_renting)
        }
    }

    private fun strokeWidthPx(): Int {
        return (1f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }

    private fun elevationPx(dp: Float): Float {
        return dp * resources.displayMetrics.density
    }

    private fun applyTabStateImmediate(
        tab: TabLayout.Tab,
        style: CategoryTabStyle,
        isSelected: Boolean
    ) {
        val customView = tab.customView ?: return
        val tabIcon = customView.findViewById<ImageView>(R.id.tabIcon)
        val tabTitle = customView.findViewById<TextView>(R.id.tabTitle)

        val accentColor = ContextCompat.getColor(requireContext(), style.accentColorRes)
        val bgColor = if (isSelected) accentColor else ContextCompat.getColor(requireContext(), R.color.white)
        val strokeColor = if (isSelected) accentColor else ContextCompat.getColor(requireContext(), R.color.history_tab_shell_stroke)
        val textColor = ContextCompat.getColor(
            requireContext(),
            if (isSelected) R.color.history_tab_text_selected else R.color.history_tab_text_unselected
        )
        val iconColor = if (isSelected) textColor else accentColor

        (customView.background as? GradientDrawable)?.apply {
            setColor(bgColor)
            setStroke(strokeWidthPx(), strokeColor)
        }
        tabCurrentBgColors[tab.position] = bgColor
        tabCurrentStrokeColors[tab.position] = strokeColor

        tabTitle.setTextColor(textColor)
        ImageViewCompat.setImageTintList(tabIcon, ColorStateList.valueOf(iconColor))
        customView.elevation = elevationPx(if (isSelected) 4f else 1f)
        customView.scaleX = if (isSelected) 1.03f else 1f
        customView.scaleY = if (isSelected) 1.03f else 1f
    }

    private fun animateTabState(
        tab: TabLayout.Tab,
        style: CategoryTabStyle,
        isSelected: Boolean
    ) {
        val customView = tab.customView ?: return
        val tabIcon = customView.findViewById<ImageView>(R.id.tabIcon)
        val tabTitle = customView.findViewById<TextView>(R.id.tabTitle)
        val chipDrawable = customView.background as? GradientDrawable

        val accentColor = ContextCompat.getColor(requireContext(), style.accentColorRes)
        val startBgColor = tabCurrentBgColors[tab.position]
            ?: ContextCompat.getColor(requireContext(), R.color.white)
        val endBgColor = if (isSelected) accentColor else ContextCompat.getColor(requireContext(), R.color.white)

        val startStrokeColor = tabCurrentStrokeColors[tab.position]
            ?: ContextCompat.getColor(requireContext(), R.color.history_tab_shell_stroke)
        val endStrokeColor = if (isSelected) accentColor else ContextCompat.getColor(requireContext(), R.color.history_tab_shell_stroke)

        val startTextColor = tabTitle.currentTextColor
        val endTextColor = ContextCompat.getColor(
            requireContext(),
            if (isSelected) R.color.history_tab_text_selected else R.color.history_tab_text_unselected
        )

        val startIconColor = ImageViewCompat.getImageTintList(tabIcon)?.defaultColor ?: startTextColor
        val endIconColor = if (isSelected) endTextColor else accentColor

        val startElevation = customView.elevation
        val endElevation = elevationPx(if (isSelected) 4f else 1f)
        val strokePx = strokeWidthPx()

        tabAnimators[tab.position]?.cancel()
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 230L
            interpolator = FastOutSlowInInterpolator()
            val evaluator = ArgbEvaluator()
            addUpdateListener { anim ->
                val f = anim.animatedFraction
                val bg = evaluator.evaluate(f, startBgColor, endBgColor) as Int
                val stroke = evaluator.evaluate(f, startStrokeColor, endStrokeColor) as Int
                tabCurrentBgColors[tab.position] = bg
                tabCurrentStrokeColors[tab.position] = stroke

                chipDrawable?.setColor(bg)
                chipDrawable?.setStroke(strokePx, stroke)

                tabTitle.setTextColor(evaluator.evaluate(f, startTextColor, endTextColor) as Int)
                val iconTint = evaluator.evaluate(f, startIconColor, endIconColor) as Int
                ImageViewCompat.setImageTintList(tabIcon, ColorStateList.valueOf(iconTint))
                customView.elevation = startElevation + (endElevation - startElevation) * f
            }
            start()
        }
        tabAnimators[tab.position] = animator

        val targetScale = if (isSelected) 1.03f else 1f
        customView.animate()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(220L)
            .setInterpolator(OvershootInterpolator(1.5f))
            .start()

        if (isSelected) {
            tabIcon.animate().cancel()
            tabIcon.scaleX = 0.85f
            tabIcon.scaleY = 0.85f
            tabIcon.animate()
                .scaleX(1.12f)
                .scaleY(1.12f)
                .setDuration(140L)
                .withEndAction {
                    tabIcon.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140L)
                        .setInterpolator(OvershootInterpolator(1.8f))
                        .start()
                }
                .start()
        } else {
            tabIcon.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(160L)
                .start()
        }
    }

    private fun applyTabSpacing() {
        val tabStrip = tabLayout.getChildAt(0) as? ViewGroup ?: return
        val spacing = resources.getDimensionPixelSize(R.dimen.history_tab_spacing)

        for (i in 0 until tabStrip.childCount) {
            tabStrip.getChildAt(i).updateLayoutParams<LinearLayout.LayoutParams> {
                marginEnd = if (i == tabStrip.childCount - 1) 0 else spacing
            }
        }
    }
}
