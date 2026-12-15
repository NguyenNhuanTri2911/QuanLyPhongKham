package vn.udn.ute.quanlyphongkham.ui.admin


import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminDepartmentsBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAdminCardBinding
import vn.udn.ute.appck.apphealthmate.model.ChuyenKhoa
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository
import vn.udn.ute.appck.apphealthmate.repository.PatientRepository
import vn.udn.ute.appck.apphealthmate.util.VietnameseTelex

/**
 * Màn hình Quản lý Chuyên khoa (dbo.ChuyenKhoa):
 * - Tìm kiếm theo tên hoặc mô tả
 * - Hiển thị số lượng bác sĩ & phòng khám trực thuộc từng khoa
 * - Hỗ trợ Thêm mới, Chỉnh sửa (updateDepartment) và Xác nhận trước khi xóa
 */
class AdminDepartmentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDepartmentsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDepartmentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddDepartment.setOnClickListener { showDepartmentDialog(null) }

        VietnameseTelex.attach(binding.etSearchAdminDept)
        binding.etSearchAdminDept.doAfterTextChanged { loadDepartments() }

        loadDepartments()
    }

    private fun loadDepartments() {
        binding.layoutAdminDepartments.removeAllViews()
        val allDepts = PatientRepository.getAllDepartments()
        val allDocs = PatientRepository.getAllDoctors()
        val allRooms = AdminRepository.getAllRooms()

        val q = binding.etSearchAdminDept.text?.toString().orEmpty().trim()
        val normQ = VietnameseTelex.removeAccents(q)
        val depts = if (normQ.isEmpty()) {
            allDepts
        } else {
            allDepts.filter { d ->
                VietnameseTelex.removeAccents(d.tenKhoa).contains(normQ) ||
                        VietnameseTelex.removeAccents(d.moTa.orEmpty()).contains(normQ)
            }
        }

        if (depts.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có chuyên khoa nào khớp từ khóa."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminDepartments.addView(tvEmpty)
            return
        }

        for (dept in depts) {
            val docCount = allDocs.count { it.maKhoa == dept.maKhoa || it.tenKhoa.equals(dept.tenKhoa, ignoreCase = true) }
            val roomCount = allRooms.count { it.maKhoa == dept.maKhoa || it.tenKhoa.equals(dept.tenKhoa, ignoreCase = true) }

            val itemCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAdminDepartments, false)
            itemCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_blue)
            itemCard.tvAvatarText.text = dept.tenKhoa.take(2).uppercase()
            itemCard.tvItemTitle.text = "Khoa ${dept.tenKhoa}"
            itemCard.tvItemSubtitle.text = "Mã khoa #${dept.maKhoa} • $docCount Bác sĩ • $roomCount Phòng khám"
            itemCard.tvItemBadge.text = "$docCount BS"
            itemCard.tvItemDetails.text = dept.moTa ?: "Khám và điều trị chuyên sâu"
            itemCard.layoutActions.visibility = View.VISIBLE

            itemCard.btnPrimary.text = "✎ Sửa chuyên khoa"
            itemCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
            itemCard.btnPrimary.setTextColor(Color.parseColor("#1D4ED8"))
            itemCard.btnPrimary.setOnClickListener {
                showDepartmentDialog(dept)
            }

            itemCard.btnSecondary.visibility = View.VISIBLE
            itemCard.btnSecondary.text = "🗑 Xóa khoa"
            itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
            itemCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
            itemCard.btnSecondary.setOnClickListener {
                MaterialAlertDialogBuilder(this)
                    .setTitle("Xác nhận xóa Khoa ${dept.tenKhoa}?")
                    .setMessage("Khoa này hiện có $docCount bác sĩ và $roomCount phòng khám. Bạn có chắc chắn muốn xóa không?")
                    .setPositiveButton("Xóa chuyên khoa") { _, _ ->
                        AdminRepository.deleteDepartment(dept.maKhoa)
                        Toast.makeText(this, "Đã xóa Khoa ${dept.tenKhoa}!", Toast.LENGTH_SHORT).show()
                        loadDepartments()
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            }
            binding.layoutAdminDepartments.addView(itemCard.root)
        }
    }

    private fun showDepartmentDialog(existingDept: ChuyenKhoa?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etName = EditText(this).apply {
            hint = "Tên chuyên khoa"
            setText(existingDept?.tenKhoa.orEmpty())
        }
        val etDesc = EditText(this).apply {
            hint = "Mô tả chức năng chuyên khoa"
            setText(existingDept?.moTa.orEmpty())
        }
        VietnameseTelex.attach(etName)
        VietnameseTelex.attach(etDesc)
        container.addView(etName)
        container.addView(etDesc)

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existingDept != null) "✎ Chỉnh sửa Khoa ${existingDept.tenKhoa}" else "+ Thêm Chuyên khoa mới")
            .setView(container)
            .setPositiveButton("Lưu") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isEmpty()) return@setPositiveButton
                val desc = etDesc.text.toString().trim().ifEmpty { "Khám và điều trị chuyên khoa $name" }
                if (existingDept != null) {
                    AdminRepository.updateDepartment(existingDept.maKhoa, name, desc)
                    Toast.makeText(this, "Đã cập nhật Khoa $name!", Toast.LENGTH_SHORT).show()
                } else {
                    AdminRepository.addDepartment(name, desc)
                    Toast.makeText(this, "Đã thêm chuyên khoa $name!", Toast.LENGTH_SHORT).show()
                }
                loadDepartments()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}