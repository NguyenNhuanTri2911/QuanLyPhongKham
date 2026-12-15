package vn.udn.ute.quanlyphongkham.ui.admin


import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminDoctorsBinding
import vn.udn.ute.appck.apphealthmate.databinding.BottomSheetDoctorFormBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAdminCardBinding
import vn.udn.ute.appck.apphealthmate.model.BacSi
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository
import vn.udn.ute.appck.apphealthmate.repository.PatientRepository
import vn.udn.ute.appck.apphealthmate.util.DoctorFormatter
import vn.udn.ute.appck.apphealthmate.util.VietnameseTelex

/**
 * Màn hình Quản lý Bác sĩ:
 * - Tìm kiếm theo tên, SĐT, học vị + Chip lọc theo Chuyên khoa
 * - Thêm mới / Chỉnh sửa thông tin Bác sĩ với Spinner chọn Chuyên khoa & Số năm kinh nghiệm
 * - Hộp thoại xác nhận trước khi chuyển trạng thái Tạm nghỉ (vì thao tác này tự động hủy lịch hẹn)
 */
class AdminDoctorsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDoctorsBinding
    private var selectedDept: String = "Tất cả"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDoctorsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddDoctor.setOnClickListener { showDoctorDialog(null) }

        VietnameseTelex.attach(binding.etSearchAdminDoctor)
        binding.etSearchAdminDoctor.doAfterTextChanged { loadDoctors() }

        setupDepartmentChips()
        loadDoctors()
    }

    private fun setupDepartmentChips() {
        binding.layoutAdminDoctorDeptFilters.removeAllViews()
        val depts = listOf("Tất cả") + PatientRepository.getAllDepartments().map { it.tenKhoa }
        val density = resources.displayMetrics.density
        for (dept in depts) {
            val isSelected = dept == selectedDept
            val btn = MaterialButton(this).apply {
                text = if (dept == "Tất cả") "Tất cả khoa" else dept
                isAllCaps = false
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minHeight = (36 * density).toInt()
                minimumHeight = 0
                minWidth = 0
                minimumWidth = 0
                setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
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
                    selectedDept = dept
                    setupDepartmentChips()
                    loadDoctors()
                }
            }
            binding.layoutAdminDoctorDeptFilters.addView(btn)
        }
    }

    private fun loadDoctors() {
        binding.layoutAdminDoctors.removeAllViews()
        val allDoctors = PatientRepository.getAllDoctors()
        val byDept = if (selectedDept == "Tất cả") {
            allDoctors
        } else {
            allDoctors.filter { it.tenKhoa.equals(selectedDept, ignoreCase = true) }
        }

        val q = binding.etSearchAdminDoctor.text?.toString().orEmpty().trim()
        val normQ = VietnameseTelex.removeAccents(q)
        val doctors = if (normQ.isEmpty()) {
            byDept
        } else {
            byDept.filter { doc ->
                val name = VietnameseTelex.removeAccents(doc.hoTen)
                val dept = VietnameseTelex.removeAccents(doc.tenKhoa)
                val bio = VietnameseTelex.removeAccents(doc.chiTietChuyenMon)
                name.contains(normQ) || dept.contains(normQ) || bio.contains(normQ) ||
                        doc.soDienThoai.contains(q) || doc.hocVi.contains(q, ignoreCase = true)
            }
        }

        if (doctors.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có bác sĩ nào khớp bộ lọc hiện tại."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminDoctors.addView(tvEmpty)
            return
        }

        for (doc in doctors) {
            val itemCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAdminDoctors, false)
            itemCard.boxAvatar.setBackgroundResource(
                if (doc.trangThaiHoatDong) R.drawable.bg_squircle_blue else R.drawable.bg_squircle_red
            )
            itemCard.tvAvatarText.text = DoctorFormatter.initials(doc.hoTen)
            itemCard.tvItemTitle.text = DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
            itemCard.tvItemSubtitle.text = "Khoa ${doc.tenKhoa} • SĐT: ${doc.soDienThoai.ifBlank { "N/A" }} • ⭐ ${doc.danhGia}"
            itemCard.tvItemBadge.text = if (doc.trangThaiHoatDong) "Đang làm việc" else "Đang tạm nghỉ"
            itemCard.tvItemBadge.setBackgroundResource(
                if (doc.trangThaiHoatDong) R.drawable.bg_badge_green else R.drawable.bg_badge_red
            )
            itemCard.tvItemBadge.setTextColor(
                Color.parseColor(if (doc.trangThaiHoatDong) "#059669" else "#DC2626")
            )
            itemCard.tvItemDetails.text = "Kinh nghiệm: ${doc.kinhNghiem}\nChuyên môn: ${doc.chiTietChuyenMon}"
            itemCard.layoutActions.visibility = View.VISIBLE

            itemCard.btnPrimary.text = "✎ Sửa thông tin"
            itemCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
            itemCard.btnPrimary.setTextColor(Color.parseColor("#1D4ED8"))
            itemCard.btnPrimary.setOnClickListener {
                showDoctorDialog(doc)
            }

            itemCard.btnSecondary.visibility = View.VISIBLE
            if (doc.trangThaiHoatDong) {
                itemCard.btnSecondary.text = "Tạm nghỉ"
                itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
                itemCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
            } else {
                itemCard.btnSecondary.text = "Mở lại làm việc"
                itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#ECFDF5"))
                itemCard.btnSecondary.setTextColor(Color.parseColor("#059669"))
            }

            itemCard.btnSecondary.setOnClickListener {
                val newStatus = !doc.trangThaiHoatDong
                if (!newStatus) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("⚠️ Xác nhận chuyển Tạm nghỉ?")
                        .setMessage("Khi chuyển ${DoctorFormatter.formatName(doc.hocVi, doc.hoTen)} sang trạng thái Tạm nghỉ, các lịch hẹn sắp tới của bác sĩ này sẽ tự động được hủy và thông báo tới bệnh nhân.")
                        .setPositiveButton("Xác nhận tạm nghỉ") { _, _ ->
                            AdminRepository.toggleDoctorActive(doc, false)
                            Toast.makeText(this, "Đã tạm ngưng bác sĩ & hủy lịch hẹn liên quan!", Toast.LENGTH_SHORT).show()
                            loadDoctors()
                        }
                        .setNegativeButton("Đóng", null)
                        .show()
                } else {
                    AdminRepository.toggleDoctorActive(doc, true)
                    Toast.makeText(this, "Đã kích hoạt lại trạng thái làm việc của bác sĩ!", Toast.LENGTH_SHORT).show()
                    loadDoctors()
                }
            }

            binding.layoutAdminDoctors.addView(itemCard.root)
        }
    }

    private fun showDoctorDialog(existingDoc: BacSi?) {
        val depts = PatientRepository.getAllDepartments()
        val deptNames = depts.map { "Khoa ${it.tenKhoa} (#${it.maKhoa})" }
        val isEdit = existingDoc != null

        val sheetBinding = BottomSheetDoctorFormBinding.inflate(layoutInflater)
        sheetBinding.tvDocFormTitle.text = if (isEdit) "Cập nhật hồ sơ Bác sĩ" else "Thêm Bác sĩ mới"
        sheetBinding.spDocFormDept.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            deptNames
        )
        if (existingDoc != null) {
            val idx = depts.indexOfFirst { it.maKhoa == existingDoc.maKhoa }
            if (idx >= 0) sheetBinding.spDocFormDept.setSelection(idx)
        }

        sheetBinding.etDocFormName.setText(existingDoc?.hoTen.orEmpty())
        sheetBinding.etDocFormDegree.setText(existingDoc?.hocVi ?: "ThS.BS")
        sheetBinding.etDocFormExp.setText(existingDoc?.kinhNghiem ?: "10 năm kinh nghiệm")
        sheetBinding.etDocFormPhone.setText(existingDoc?.soDienThoai.orEmpty())
        sheetBinding.etDocFormBio.setText(existingDoc?.chiTietChuyenMon.orEmpty())

        VietnameseTelex.attach(sheetBinding.etDocFormName)
        VietnameseTelex.attach(sheetBinding.etDocFormDegree)
        VietnameseTelex.attach(sheetBinding.etDocFormExp)
        VietnameseTelex.attach(sheetBinding.etDocFormBio)
        sheetBinding.etDocFormName.doAfterTextChanged { sheetBinding.tilDocFormName.error = null }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCancelDocForm.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnSaveDocForm.setOnClickListener {
            val name = sheetBinding.etDocFormName.text?.toString().orEmpty().trim()
            if (name.length < 3) {
                sheetBinding.tilDocFormName.error = "Vui lòng nhập họ tên bác sĩ (tối thiểu 3 ký tự)"
                return@setOnClickListener
            }
            val chosenDept = depts.getOrNull(sheetBinding.spDocFormDept.selectedItemPosition) ?: depts.first()
            val deg = sheetBinding.etDocFormDegree.text?.toString().orEmpty().trim().ifEmpty { "BS" }
            val exp = sheetBinding.etDocFormExp.text?.toString().orEmpty().trim().ifEmpty { "8 năm kinh nghiệm" }
            val phone = sheetBinding.etDocFormPhone.text?.toString().orEmpty().trim()
            val bio = sheetBinding.etDocFormBio.text?.toString().orEmpty().trim()
                .ifEmpty { "Khám và điều trị chuyên khoa ${chosenDept.tenKhoa}" }

            if (existingDoc != null) {
                AdminRepository.updateDoctor(existingDoc.maBacSi, name, chosenDept.maKhoa, deg, exp, phone, bio)
                Toast.makeText(this, "Đã cập nhật thông tin bác sĩ $name!", Toast.LENGTH_SHORT).show()
            } else {
                AdminRepository.addDoctor(name, chosenDept.maKhoa, deg, exp, phone, bio)
                Toast.makeText(this, "Đã thêm bác sĩ mới vào Khoa ${chosenDept.tenKhoa}!", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
            loadDoctors()
        }
        dialog.show()
    }
}