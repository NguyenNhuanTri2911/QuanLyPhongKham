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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminRoomsBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAdminCardBinding
import vn.udn.ute.appck.apphealthmate.model.Phong
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository
import vn.udn.ute.appck.apphealthmate.repository.PatientRepository
import vn.udn.ute.appck.apphealthmate.util.VietnameseTelex

/**
 * Màn hình Quản lý Phòng khám (dbo.Phong):
 * - Tìm kiếm theo tên phòng, tầng/vị trí, chuyên khoa
 * - Thêm mới & Sửa phòng khám với Spinner chọn Chuyên khoa
 * - Kiểm tra phòng đang có lịch trực và hỏi xác nhận trước khi xóa
 */
class AdminRoomsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminRoomsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminRoomsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddRoom.setOnClickListener { showRoomDialog(null) }

        VietnameseTelex.attach(binding.etSearchAdminRoom)
        binding.etSearchAdminRoom.doAfterTextChanged { loadRooms() }

        loadRooms()
    }

    private fun loadRooms() {
        binding.layoutAdminRooms.removeAllViews()
        val allRooms = AdminRepository.getAllRooms()
        val q = binding.etSearchAdminRoom.text?.toString().orEmpty().trim()
        val normQ = VietnameseTelex.removeAccents(q)
        val rooms = if (normQ.isEmpty()) {
            allRooms
        } else {
            allRooms.filter { r ->
                VietnameseTelex.removeAccents(r.tenPhong).contains(normQ) ||
                        VietnameseTelex.removeAccents(r.tenKhoa).contains(normQ) ||
                        VietnameseTelex.removeAccents(r.viTri.orEmpty()).contains(normQ)
            }
        }

        if (rooms.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không tìm thấy phòng khám nào phù hợp."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminRooms.addView(tvEmpty)
            return
        }

        for (room in rooms) {
            val inUse = AdminRepository.isRoomInUse(room.maPhong)
            val itemCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAdminRooms, false)
            itemCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_teal)
            itemCard.tvAvatarText.text = "P${room.maPhong}"
            itemCard.tvItemTitle.text = room.tenPhong
            itemCard.tvItemSubtitle.text = "Trực thuộc: Khoa ${room.tenKhoa}"
            itemCard.tvItemBadge.text = if (inUse) "Có ca trực" else "Phòng trống"
            itemCard.tvItemBadge.setBackgroundResource(
                if (inUse) R.drawable.bg_badge_blue else R.drawable.bg_badge_green
            )
            itemCard.tvItemBadge.setTextColor(
                Color.parseColor(if (inUse) "#1E40AF" else "#059669")
            )
            itemCard.tvItemDetails.text = "Vị trí phòng khám: ${room.viTri ?: "Tầng 1 - Khu Khám bệnh"}"
            itemCard.layoutActions.visibility = View.VISIBLE

            itemCard.btnPrimary.text = "✎ Sửa phòng"
            itemCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
            itemCard.btnPrimary.setTextColor(Color.parseColor("#1D4ED8"))
            itemCard.btnPrimary.setOnClickListener {
                showRoomDialog(room)
            }

            itemCard.btnSecondary.visibility = View.VISIBLE
            itemCard.btnSecondary.text = "🗑 Xóa phòng"
            itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
            itemCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
            itemCard.btnSecondary.setOnClickListener {
                if (inUse) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("⚠️ Phòng đang có lịch trực")
                        .setMessage("${room.tenPhong} hiện đang được phân công cho ca trực đã duyệt. Bạn có chắc chắn vẫn muốn xóa phòng này không?")
                        .setPositiveButton("Xóa phòng") { _, _ ->
                            AdminRepository.deleteRoom(room.maPhong)
                            Toast.makeText(this, "Đã xóa ${room.tenPhong}!", Toast.LENGTH_SHORT).show()
                            loadRooms()
                        }
                        .setNegativeButton("Hủy", null)
                        .show()
                } else {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("Xác nhận xóa phòng khám")
                        .setMessage("Bạn có chắc muốn xóa ${room.tenPhong} (${room.viTri})?")
                        .setPositiveButton("Xóa") { _, _ ->
                            AdminRepository.deleteRoom(room.maPhong)
                            Toast.makeText(this, "Đã xóa phòng khám!", Toast.LENGTH_SHORT).show()
                            loadRooms()
                        }
                        .setNegativeButton("Hủy", null)
                        .show()
                }
            }
            binding.layoutAdminRooms.addView(itemCard.root)
        }
    }

    private fun showRoomDialog(existingRoom: Phong?) {
        val depts = PatientRepository.getAllDepartments()
        val deptNames = depts.map { "Khoa ${it.tenKhoa}" }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val tvDeptLabel = TextView(this).apply {
            text = "Chọn Chuyên khoa quản lý phòng:"
            setTextColor(Color.parseColor("#1E293B"))
            textSize = 13f
        }
        val spDept = Spinner(this).apply {
            adapter = ArrayAdapter(this@AdminRoomsActivity, android.R.layout.simple_spinner_dropdown_item, deptNames)
            if (existingRoom != null) {
                val idx = depts.indexOfFirst { it.maKhoa == existingRoom.maKhoa }
                if (idx >= 0) setSelection(idx)
            }
        }
        val etName = EditText(this).apply {
            hint = "Tên phòng khám (VD: Phòng Nội 105)"
            setText(existingRoom?.tenPhong.orEmpty())
        }
        val etLoc = EditText(this).apply {
            hint = "Vị trí (VD: Tầng 1 - Dãy B)"
            setText(existingRoom?.viTri.orEmpty())
        }
        VietnameseTelex.attach(etName)
        VietnameseTelex.attach(etLoc)
        container.addView(tvDeptLabel)
        container.addView(spDept)
        container.addView(etName)
        container.addView(etLoc)

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existingRoom != null) "✎ Cập nhật Phòng khám" else "+ Thêm Phòng khám mới (dbo.Phong)")
            .setView(container)
            .setPositiveButton("Lưu") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isEmpty()) return@setPositiveButton
                val loc = etLoc.text.toString().trim().ifEmpty { "Tầng 1 - Khu khám bệnh" }
                val chosenDept = depts.getOrNull(spDept.selectedItemPosition) ?: depts.first()
                if (existingRoom != null) {
                    AdminRepository.updateRoom(existingRoom.maPhong, name, loc, chosenDept.maKhoa)
                    Toast.makeText(this, "Đã cập nhật phòng khám $name!", Toast.LENGTH_SHORT).show()
                } else {
                    AdminRepository.addRoom(name, loc, chosenDept.maKhoa)
                    Toast.makeText(this, "Đã thêm $name thuộc Khoa ${chosenDept.tenKhoa}!", Toast.LENGTH_SHORT).show()
                }
                loadRooms()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }
}
