package com.perkantas.perpusptas_new.util

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.DatePicker
import androidx.fragment.app.DialogFragment
import java.util.Calendar

class DatePickerFragment(
    private val listener: OnDateSelectedListener,
    private val initialYear: Int? = null,
    private val initialMonth: Int? = null,
    private val initialDay: Int? = null
) : DialogFragment(), DatePickerDialog.OnDateSetListener {

    interface OnDateSelectedListener {
        fun onDateSelected(year: Int, month: Int, dayOfMonth: Int)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val c = Calendar.getInstance()
        val year = initialYear ?: c.get(Calendar.YEAR)
        val month = initialMonth ?: c.get(Calendar.MONTH)
        val day = initialDay ?: c.get(Calendar.DAY_OF_MONTH)

        val dialog = DatePickerDialog(requireActivity(), this, year, month, day)
        dialog.datePicker.maxDate = System.currentTimeMillis()
        return dialog
    }

    override fun onDateSet(view: DatePicker?, year: Int, month: Int, dayOfMonth: Int) {
        listener.onDateSelected(year, month, dayOfMonth)
    }
}
