package com.kiran.gujaraticalendar

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kiran.gujaraticalendar.model.GujaratiDate
import com.kiran.gujaraticalendar.util.PanchangHelper
import com.kiran.gujaraticalendar.widget.GujaratiCalendarWidget
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var currentYearMonth: YearMonth = YearMonth.now()
    private val today: LocalDate = LocalDate.now()

    private lateinit var tvSelectedEngDate: TextView
    private lateinit var tvSelectedGujTithi: TextView
    private lateinit var tvSelectedSpecial: TextView
    private lateinit var tvMonthHeader: TextView
    private lateinit var rvCalendar: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvSelectedEngDate = findViewById(R.id.tv_selected_eng_date)
        tvSelectedGujTithi = findViewById(R.id.tv_selected_guj_tithi)
        tvSelectedSpecial = findViewById(R.id.tv_selected_special)
        tvMonthHeader = findViewById(R.id.tv_month_header)
        rvCalendar = findViewById(R.id.rv_calendar)

        rvCalendar.layoutManager = GridLayoutManager(this, 7)

        findViewById<Button>(R.id.btn_prev_month).setOnClickListener {
            currentYearMonth = currentYearMonth.minusMonths(1)
            renderMonth()
        }

        findViewById<Button>(R.id.btn_next_month).setOnClickListener {
            currentYearMonth = currentYearMonth.plusMonths(1)
            renderMonth()
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            requestPinHomeScreenWidget()
        }

        updateSelectedCard(PanchangHelper.getTodayGujaratiDate())
        renderMonth()
        refreshWidgets()
    }

    private fun updateSelectedCard(data: GujaratiDate) {
        tvSelectedEngDate.text = "${data.gregorianDate} • ${data.vikramSamvat}"
        tvSelectedGujTithi.text = "${data.gujaratiMonth} ${data.paksha} ${data.tithi}"
        if (data.festival != null) {
            tvSelectedSpecial.visibility = View.VISIBLE
            tvSelectedSpecial.text = "★ ${data.festival}"
        } else {
            tvSelectedSpecial.visibility = View.GONE
        }
    }

    private fun renderMonth() {
        val headerFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
        tvMonthHeader.text = currentYearMonth.format(headerFormatter)

        val firstDayOfMonth = currentYearMonth.atDay(1)
        // Sunday = 0, Monday = 1 ... Saturday = 6
        val startOffset = firstDayOfMonth.dayOfWeek.value % 7
        val daysInMonth = currentYearMonth.lengthOfMonth()

        val cells = mutableListOf<DayCell?>()
        repeat(startOffset) { cells.add(null) }

        for (day in 1..daysInMonth) {
            val date = currentYearMonth.atDay(day)
            cells.add(DayCell(date, PanchangHelper.getGujaratiDate(date)))
        }

        rvCalendar.adapter = CalendarAdapter(cells, today) { clickedCell ->
            updateSelectedCard(clickedCell.gujaratiDate)
        }
    }

    private fun requestPinHomeScreenWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val myProvider = ComponentName(this, GujaratiCalendarWidget::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(myProvider, null, null)
        } else {
            Toast.makeText(
                this,
                "Long-press your home screen -> Widgets -> Gujarati Calendar",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun refreshWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, GujaratiCalendarWidget::class.java))
        for (id in ids) {
            GujaratiCalendarWidget.updateAppWidget(this, manager, id)
        }
    }

    data class DayCell(val date: LocalDate, val gujaratiDate: GujaratiDate)

    class CalendarAdapter(
        private val items: List<DayCell?>,
        private val today: LocalDate,
        private val onClick: (DayCell) -> Unit
    ) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

        class DayViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val root: LinearLayout = view.findViewById(R.id.cell_root)
            val tvDayNumber: TextView = view.findViewById(R.id.tv_day_number)
            val tvDayTithi: TextView = view.findViewById(R.id.tv_day_tithi)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_calendar_day, parent, false)
            return DayViewHolder(view)
        }

        override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
            val item = items[position]
            if (item == null) {
                holder.tvDayNumber.text = ""
                holder.tvDayTithi.text = ""
                holder.root.background = null
                holder.root.setOnClickListener(null)
                return
            }

            holder.tvDayNumber.text = item.date.dayOfMonth.toString()
            holder.tvDayTithi.text = "${item.gujaratiDate.paksha} ${item.gujaratiDate.tithi}"

            if (item.date == today) {
                holder.root.setBackgroundResource(R.drawable.bg_today)
                holder.tvDayNumber.setTextColor(Color.WHITE)
                holder.tvDayTithi.setTextColor(Color.parseColor("#FFE082"))
            } else {
                holder.root.setBackgroundColor(Color.WHITE)
                val isSunday = item.date.dayOfWeek.value == 7
                holder.tvDayNumber.setTextColor(if (isSunday) Color.parseColor("#D32F2F") else Color.parseColor("#212121"))
                holder.tvDayTithi.setTextColor(
                    if (item.gujaratiDate.festival != null) Color.parseColor("#2E7D32")
                    else Color.parseColor("#616161")
                )
            }

            holder.root.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
