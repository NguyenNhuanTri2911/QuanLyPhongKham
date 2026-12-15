package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorListBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemDoctorCardBinding
import vn.udn.ute.quanlyphongkham.model.BacSi
import vn.udn.ute.quanlyphongkham.repository.PatientRepository

/**
 * Màn hình Danh sách bác sĩ theo chuyên khoa + Lọc học vị (Tất cả, BS, CKI, CKII, ThS, TS, PGS, GS).
 */
class DoctorListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorListBinding
    private var departmentName: String = "Tất cả"
    private var selectedDegree: String = "Tất cả"
    private var doctorsInDept: List<BacSi> = emptyList()

    private val degreeList = listOf("Tất cả", "BS", "CKI", "CKII", "ThS", "TS", "PGS", "GS")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        departmentName = intent.getStringExtra("EXTRA_DEPARTMENT_NAME") ?: "Tất cả"
        binding.tvHeaderTitle.text = if (departmentName == "Tất cả") "Danh sách Bác sĩ" else "Khoa $departmentName"
        binding.btnBack.setOnClickListener { finish() }

        doctorsInDept = PatientRepository.getDoctorsByDepartment(departmentName)
        setupDegreeFilterButtons()
        filterAndRender()

        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etSearchDoctor)
        binding.etSearchDoctor.doAfterTextChanged {
            filterAndRender()
        }
    }

    private fun setupDegreeFilterButtons() {
        binding.layoutDegreeFilters.removeAllViews()
        val density = resources.displayMetrics.density
        val padH = (16 * density).toInt()
        val padV = (8 * density).toInt()
        for (deg in degreeList) {
            val isSelected = deg == selectedDegree
            val btn = MaterialButton(this).apply {
                text = deg
                isAllCaps = false
                textSize = 13f
                insetTop = 0
                insetBottom = 0
                minHeight = (38 * density).toInt()
                minimumHeight = 0
                minWidth = 0
                minimumWidth = 0
                setPadding(padH, padV, padH, padV)
                setBackgroundColor(if (isSelected) Color.parseColor("#2563EB") else Color.parseColor("#EFF6FF"))
                setTextColor(if (isSelected) Color.WHITE else Color.parseColor("#1E40AF"))
                cornerRadius = (20 * density).toInt()
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, (8 * density).toInt(), 0)
                layoutParams = params
                setOnClickListener {
                    selectedDegree = deg
                    setupDegreeFilterButtons()
                    filterAndRender()
                }
            }
            binding.layoutDegreeFilters.addView(btn)
        }
    }

    private fun filterAndRender() {
        val query = binding.etSearchDoctor.text?.toString().orEmpty().trim()
        val normQuery = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(query)
        val filtered = doctorsInDept.filter { doc ->
            val matchDegree = selectedDegree == "Tất cả" || doc.hocVi.contains(selectedDegree, ignoreCase = true)
            val matchQuery = query.isEmpty() ||
                doc.hoTen.contains(query, ignoreCase = true) ||
                doc.chiTietChuyenMon.contains(query, ignoreCase = true) ||
                vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(doc.hoTen).contains(normQuery) ||
                vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(doc.chiTietChuyenMon).contains(normQuery)
            matchDegree && matchQuery
        }

        binding.layoutDoctorList.removeAllViews()
        if (filtered.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có bác sĩ nào khớp bộ lọc hiện tại."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutDoctorList.addView(tvEmpty)
            return
        }

        for (doc in filtered) {
            val docBinding = ItemDoctorCardBinding.inflate(layoutInflater, binding.layoutDoctorList, false)
            docBinding.tvDocInitials.text = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.initials(doc.hoTen)
            docBinding.tvDocName.text = vn.udn.ute.quanlyphongkham.util.DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
            docBinding.tvDocDeptBadge.text = "Khoa ${doc.tenKhoa}"
            docBinding.tvDocExp.text = "• ${doc.kinhNghiem}"
            docBinding.tvDocRating.text = String.format("%.1f", doc.danhGia)
            docBinding.tvDocBio.text = doc.chiTietChuyenMon
            docBinding.btnBookDoctor.text = "Chọn khung giờ & Đặt khám →"
            docBinding.btnBookDoctor.setOnClickListener {
                val intent = Intent(this, BookingActivity::class.java)
                intent.putExtra("EXTRA_DOCTOR_ID", doc.maBacSi)
                startActivity(intent)
            }
            binding.layoutDoctorList.addView(docBinding.root)
        }
    }
}
