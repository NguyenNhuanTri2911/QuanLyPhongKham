package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivitySelectDepartmentBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.model.ChuyenKhoa
import vn.udn.ute.quanlyphongkham.repository.PatientRepository

/**
 * Màn hình Chọn chuyên khoa khám.
 * Lọc danh sách chuyên khoa tức thì bằng doAfterTextChanged (Lecture 5).
 */
class SelectDepartmentActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySelectDepartmentBinding
    private var allDepartments: List<ChuyenKhoa> = emptyList()
    private var bookingMode: String = "DOCTOR"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySelectDepartmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bookingMode = intent.getStringExtra("EXTRA_BOOKING_MODE") ?: "DOCTOR"
        binding.btnBack.setOnClickListener { finish() }

        allDepartments = PatientRepository.getAllDepartments()
        renderDepartments(allDepartments)

        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etSearchDept)
        binding.etSearchDept.doAfterTextChanged { text ->
            val rawQuery = text?.toString().orEmpty().trim()
            val normQuery = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(rawQuery)
            val filtered = if (normQuery.isEmpty()) {
                allDepartments
            } else {
                val queryTokens = normQuery.split(" ").filter { it.isNotEmpty() }
                allDepartments.mapNotNull { dept ->
                    val score = computeMatchScore(dept, normQuery, queryTokens)
                    if (score > 0) Pair(dept, score) else null
                }
                    .sortedByDescending { it.second }
                    .map { it.first }
            }
            renderDepartments(filtered)
        }
    }

    private fun departmentAliases(deptName: String): String {
        val norm = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(deptName)
        return when {
            norm.contains("noi khoa") -> "noi tong quat cam cum sot met moi tieu duong ho hap kham tong quat"
            norm.contains("ngoai") -> "phau thuat chan thuong xuong gay tay mo ruot thua soi than tri u buou"
            norm.contains("nhi") -> "tre em em be tre nho so sinh ho sot bieng an"
            norm.contains("san") -> "phu nu mang thai kham thai phu khoa cham kinh sinh"
            norm.contains("da lieu") -> "da lieu ngua man do di ung mun nam da toc mong me day"
            norm.contains("mat") -> "nhan khoa can thi vien thi mo mat do mat nhuc mat kinh"
            norm.contains("tai mui hong") -> "tai mui hong viem xoang viem hong ho so mui u tai amidan rang mieng"
            norm.contains("than kinh") -> "dau dau nhuc dau mat ngu chong mat tien dinh dot quy te bi"
            norm.contains("tim") -> "tim mach huyet ap tuc nguc kho tho nhip tim"
            norm.contains("tieu hoa") -> "da day bao tu trao nguoc dau bung o chua dai trang gan mat tieu chay"
            norm.contains("xuong") -> "co xuong khop vai gay cot song thoat vi dau lung dau khop"
            else -> ""
        }
    }

    private fun computeMatchScore(dept: ChuyenKhoa, normQuery: String, queryTokens: List<String>): Int {
        val cleanName = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(dept.tenKhoa)
        val fullTitle = "khoa $cleanName"
        val cleanDesc = vn.udn.ute.quanlyphongkham.util.VietnameseTelex.removeAccents(dept.moTa.orEmpty())
        val aliases = departmentAliases(dept.tenKhoa)
        val combined = "$fullTitle $cleanDesc $aliases"

        // Toàn bộ từ khóa người dùng gõ phải khớp ở tên khoa hoặc mô tả/bí danh
        val allTokensInTitle = queryTokens.all { fullTitle.contains(it) }
        val allTokensAnywhere = queryTokens.all { combined.contains(it) }
        if (!allTokensAnywhere) return 0

        var score = 10
        if (cleanName == normQuery || fullTitle == normQuery) {
            score += 1000
        } else if (cleanName.startsWith(normQuery) || fullTitle.startsWith(normQuery)) {
            score += 600
        } else if (cleanName.contains(normQuery) || fullTitle.contains(normQuery)) {
            score += 350
        } else if (allTokensInTitle) {
            score += 220
        }

        if (cleanDesc.contains(normQuery)) {
            score += 60
        } else if (aliases.contains(normQuery)) {
            score += 40
        }
        return score
    }

    private fun openDepartment(dept: ChuyenKhoa) {
        if (bookingMode == "DATE") {
            val intent = Intent(this, BookingByDateActivity::class.java)
            intent.putExtra("EXTRA_DEPARTMENT_NAME", dept.tenKhoa)
            startActivity(intent)
        } else {
            val intent = Intent(this, DoctorListActivity::class.java)
            intent.putExtra("EXTRA_DEPARTMENT_NAME", dept.tenKhoa)
            startActivity(intent)
        }
    }

    private fun renderDepartments(list: List<ChuyenKhoa>) {
        binding.layoutDepartmentList.removeAllViews()
        if (list.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không tìm thấy chuyên khoa phù hợp."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutDepartmentList.addView(tvEmpty)
            return
        }

        val squircleBgs = listOf(
            R.drawable.bg_squircle_blue,
            R.drawable.bg_squircle_teal,
            R.drawable.bg_squircle_purple,
            R.drawable.bg_squircle_green
        )

        list.forEachIndexed { index, dept ->
            val itemBinding = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutDepartmentList, false)
            itemBinding.boxAvatar.setBackgroundResource(squircleBgs[index % squircleBgs.size])
            itemBinding.tvAvatarText.text = dept.tenKhoa.take(2).uppercase()
            itemBinding.tvItemTitle.text = "Khoa ${dept.tenKhoa}"
            itemBinding.tvItemSubtitle.text = "Mã chuyên khoa #${dept.maKhoa}"
            itemBinding.tvItemBadge.text = "Sẵn sàng"
            itemBinding.tvItemDetails.text = dept.moTa ?: "Khám và điều trị chuyên sâu với đội ngũ bác sĩ giàu kinh nghiệm."
            itemBinding.layoutActions.visibility = View.VISIBLE
            itemBinding.btnPrimary.text = "Chọn chuyên khoa này →"
            itemBinding.root.setOnClickListener { openDepartment(dept) }
            itemBinding.btnPrimary.setOnClickListener { openDepartment(dept) }
            binding.layoutDepartmentList.addView(itemBinding.root)
        }
    }
}
