package com.perkantas.perpusptas_new.adapter

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.perkantas.perpusptas_new.fragment.RentListFragment
import com.perkantas.perpusptas_new.model.RentStatus

class HistoryPagerAdapter(
    fragment: Fragment,
    private val rentStatusList: List<RentStatus>
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = rentStatusList.size

    override fun createFragment(position: Int): Fragment {
        val rentStatus = rentStatusList[position]
        return RentListFragment.newInstance(rentStatus.key, rentStatus.value)
    }
}
