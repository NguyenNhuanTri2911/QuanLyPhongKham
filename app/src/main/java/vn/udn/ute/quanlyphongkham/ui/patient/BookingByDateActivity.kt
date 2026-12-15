package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import vn.udn.ute.quanlyphongkham.databinding.ActivityBookingByDateBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemDoctorCardBinding
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Màn hình Đặt lịch khám theo ngày (CalendarView khóa ngày quá khứ + Chip lọc theo Chuyên khoa).
 */
class BookingByDateActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookingByDateBinding
    private var selectedDate: String = ""
    private var departmentFilter: String = "Tất cả"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookingByDateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val initDept = intent.getStringExtra("EXTRA_DEPARTMENT_NAME").orEmpty()
        if (initDept.isNotBlank()) departmentFilter = initDept
        selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        // Chặn chọn ngày trong quá khứ trên CalendarView
        binding.calendarView.minDate = System.currentTimeMillis() - 1000L

        binding.btnBack.setOnClickListener { finish() }
        setupDepartmentFilterChips()
        updateDateLabelAndLoad()

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            updateDateLabelAndLoad()
        }
    }

    private fun setupDepartmentFilterChips() {
        binding.layoutDateDeptFilters.removeAllViews()
        val depts = listOf("Tất cả") + PatientRepository.getAllDepartments().map { it.tenKhoa }
        val density = resources.displayMetrics.density
        val padH = (14 * density).toInt()
        val padV = (7 * density).toInt()

        for (dept in depts) {
            val isSelected = dept.equals(departmentFilter, ignoreCase = true)
            val btn = MaterialButton(this).apply {
                text = if (dept == "Tất cả") "Tất cả khoa" else dept
                isAllCaps = false
                textSize = 12.5f
                insetTop = 0
                insetBottom = 0
                minHeight = (36 * density).toInt()
                minimumHeight = 0
                minWidth = 0
                minimumWidth = 0
                setPadding(padH, padV, padH, padV)
                setBackgroundColor(if (isSelected) Color.parseColor("#2563EB") else Color.parseColor("#EFF6FF"))
                setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#1E40AF"))
                cornerRadius = (18 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, (8 * density).toInt(), 0)
                }
                setOnClickListener {
                    departmentFilter = dept
                    setupDepartmentFilterChips()
                    updateDateLabelAndLoad()
                }
            }
            binding.layoutDateDeptFilters.addView(btn)
        }
    }

    private fun updateDateLabelAndLoad() {
        val deptSuffix = if (departmentFilter == "Tất cả") "Tất cả chuyên khoa" else "Khoa $departmentFilter"
        binding.tvSelectedDate.text = "Trực ngày $selectedDate • $deptSuffix"
        loadDoctorsForDate(selectedDate)
    }

    private fun loadDoctorsForDate(dateStr: String) {
        binding.layoutAvailableDoctors.removeAllViews()
        val filterArg = if (departmentFilter == "Tất cả") "" else departmentFilter
        val doctors = PatientRepository.getDoctorsAvailableOnDate(dateStr, filterArg)
        if (doctors.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có bác sĩ thuộc bộ lọc này trực trong ngày $dateStr."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAvailableDoctors.addView(tvEmpty)
            return
        }

        for (doc in doctors) {
            val docBinding = ItemDoctorCardBinding.inflate(layoutInflater, binding.layoutAvailableDoctors, false)
            docBinding.tvDocInitials.text = DoctorFormatter.initials(doc.hoTen)
            docBinding.tvDocName.text = DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
            docBinding.tvDocDeptBadge.text = "Khoa ${doc.tenKhoa}"
            docBinding.tvDocExp.text = "• ${doc.kinhNghiem}"
            docBinding.tvDocRating.text = String.format("%.1f", doc.danhGia)
            docBinding.tvDocBio.text = doc.chiTietChuyenMon
            docBinding.btnBookDoctor.text = "Chọn ca khám ngày $dateStr →"
            docBinding.btnBookDoctor.setOnClickListener {
                val intent = Intent(this, BookingActivity::class.java)
                intent.putExtra("EXTRA_DOCTOR_ID", doc.maBacSi)
                intent.putExtra("EXTRA_PRESELECTED_DATE", dateStr)
                startActivity(intent)
            }
            binding.layoutAvailableDoctors.addView(docBinding.root)
        }
    }
}
