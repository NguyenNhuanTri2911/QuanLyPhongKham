package vn.udn.ute.quanlyphongkham.ui.admin


import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import vn.udn.ute.appck.apphealthmate.R
import vn.udn.ute.appck.apphealthmate.databinding.ActivityAdminSchedulesBinding
import vn.udn.ute.appck.apphealthmate.databinding.BottomSheetAssignRoomBinding
import vn.udn.ute.appck.apphealthmate.databinding.ItemAdminCardBinding
import vn.udn.ute.appck.apphealthmate.model.LichTruc
import vn.udn.ute.appck.apphealthmate.repository.AdminRepository

/**
 * Màn hình Duyệt lịch trực Bác sĩ & Gán phòng khám trống (dbo.LichTruc):
 * - 3 Tab lọc trạng thái (Tất cả ca, Chờ duyệt, Đã duyệt)
 * - Ưu tiên gợi ý phòng đúng chuyên khoa & Chống xếp trùng phòng (2 bác sĩ cùng ngày + cùng ca)
 */
class AdminSchedulesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminSchedulesBinding
    private var currentFilter = "ALL"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminSchedulesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSchedFilterAll.setOnClickListener { selectFilter("ALL") }
        binding.btnSchedFilterPending.setOnClickListener { selectFilter("PENDING") }
        binding.btnSchedFilterApproved.setOnClickListener { selectFilter("APPROVED") }

        selectFilter("ALL")
    }

    private fun selectFilter(filter: String) {
        currentFilter = filter
        val map = mapOf(
            "ALL" to binding.btnSchedFilterAll,
            "PENDING" to binding.btnSchedFilterPending,
            "APPROVED" to binding.btnSchedFilterApproved
        )
        for ((k, btn) in map) {
            if (k == filter) {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2563EB"))
                btn.setTextColor(Color.WHITE)
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EFF6FF"))
                btn.setTextColor(Color.parseColor("#1E40AF"))
            }
        }
        loadSchedules()
    }

    private fun loadSchedules() {
        binding.layoutAdminSchedules.removeAllViews()
        val all = AdminRepository.getAllSchedules()
        val schedules = when (currentFilter) {
            "PENDING" -> all.filter { !it.trangThai || it.trangThaiDuyet == "Chờ duyệt" }
            "APPROVED" -> all.filter { it.trangThai && it.trangThaiDuyet == "Đã duyệt" }
            else -> all
        }

        if (schedules.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Không có ca trực nào trong mục lọc này."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
            }
            binding.layoutAdminSchedules.addView(tvEmpty)
            return
        }

        for (sc in schedules) {
            val itemCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAdminSchedules, false)
            itemCard.boxAvatar.setBackgroundResource(
                if (sc.trangThai) R.drawable.bg_squircle_green else R.drawable.bg_squircle_amber
            )
            itemCard.tvAvatarText.text = sc.caTruc.take(1).uppercase()
            itemCard.tvItemTitle.text = "${sc.tenBacSi} (Khoa ${sc.tenKhoa})"
            itemCard.tvItemSubtitle.text = "Ngày: ${sc.ngayTruc} • Ca ${sc.caTruc} (${sc.gioBatDau}-${sc.gioKetThuc})"
            itemCard.tvItemBadge.text = sc.trangThaiDuyet
            itemCard.tvItemBadge.setBackgroundResource(
                if (sc.trangThai) R.drawable.bg_badge_green else R.drawable.bg_badge_amber
            )
            itemCard.tvItemBadge.setTextColor(
                Color.parseColor(if (sc.trangThai) "#059669" else "#D97706")
            )
            itemCard.tvItemDetails.text = "Phòng được phân công: ${sc.tenPhong} • Tối đa: ${sc.soLuongToiDa} BN"
            itemCard.layoutActions.visibility = View.VISIBLE
            itemCard.btnPrimary.text = if (sc.trangThai) "🔄 Đổi phòng trực" else "✓ Duyệt & Xếp phòng"
            itemCard.btnPrimary.setOnClickListener {
                showAssignRoomDialog(sc)
            }
            itemCard.btnSecondary.visibility = View.VISIBLE
            itemCard.btnSecondary.text = "✕ Từ chối"
            itemCard.btnSecondary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
            itemCard.btnSecondary.setTextColor(Color.parseColor("#DC2626"))
            itemCard.btnSecondary.setOnClickListener {
                AdminRepository.rejectSchedule(sc.maLichTruc)
                Toast.makeText(this, "Đã từ chối ca trực!", Toast.LENGTH_SHORT).show()
                loadSchedules()
            }
            binding.layoutAdminSchedules.addView(itemCard.root)
        }
    }

    private fun showAssignRoomDialog(sc: LichTruc) {
        val rooms = AdminRepository.getAllRooms().sortedByDescending {
            it.tenKhoa.equals(sc.tenKhoa, ignoreCase = true)
        }
        val sheetBinding = BottomSheetAssignRoomBinding.inflate(layoutInflater)
        sheetBinding.tvAssignRoomTitle.text = "Xếp phòng Ca ${sc.caTruc} (${sc.ngayTruc})"
        sheetBinding.tvAssignRoomSub.text = "Bác sĩ: ${sc.tenBacSi} • Khoa ${sc.tenKhoa}"
        sheetBinding.tvAssignConflictAlert.visibility = View.GONE

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.layoutAssignRoomList.removeAllViews()
        for (room in rooms) {
            val conflict = AdminRepository.findConflictingSchedule(room.maPhong, sc.ngayTruc, sc.caTruc, sc.maLichTruc)
            val isSameDept = room.tenKhoa.equals(sc.tenKhoa, ignoreCase = true)
            val card = ItemAdminCardBinding.inflate(layoutInflater, sheetBinding.layoutAssignRoomList, false)

            card.tvAvatarText.text = if (conflict != null) "🔒" else "P${room.maPhong}"
            card.tvItemTitle.text = room.tenPhong
            card.tvItemSubtitle.text = "${room.viTri} • Khoa ${room.tenKhoa}"

            if (conflict != null) {
                card.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_red)
                card.tvAvatarText.setTextColor(Color.parseColor("#DC2626"))
                card.tvItemBadge.text = "Đã có BS trực"
                card.tvItemBadge.setBackgroundResource(R.drawable.bg_badge_red)
                card.tvItemBadge.setTextColor(Color.parseColor("#DC2626"))
                card.tvItemDetails.text = "Đang có ${conflict.tenBacSi} trực Ca ${sc.caTruc} (${sc.ngayTruc})"
                card.cardItem.setOnClickListener {
                    sheetBinding.tvAssignConflictAlert.visibility = View.VISIBLE
                    sheetBinding.tvAssignConflictAlert.text =
                        "⚠️ ${room.tenPhong} đã được xếp cho ${conflict.tenBacSi}. Vui lòng chọn phòng trống khác!"
                }
            } else {
                card.boxAvatar.setBackgroundResource(
                    if (isSameDept) R.drawable.bg_squircle_green else R.drawable.bg_squircle_blue
                )
                card.tvAvatarText.setTextColor(
                    Color.parseColor(if (isSameDept) "#059669" else "#1E40AF")
                )
                card.tvItemBadge.text = if (isSameDept) "★ Đúng khoa" else "Phòng trống"
                card.tvItemBadge.setBackgroundResource(
                    if (isSameDept) R.drawable.bg_badge_green else R.drawable.bg_badge_blue
                )
                card.tvItemBadge.setTextColor(
                    Color.parseColor(if (isSameDept) "#059669" else "#1E40AF")
                )
                card.tvItemDetails.text = "Sẵn sàng tiếp nhận Ca ${sc.caTruc} ngày ${sc.ngayTruc}"
                card.layoutActions.visibility = View.VISIBLE
                card.btnPrimary.text = "Chọn ${room.tenPhong} →"
                card.btnPrimary.setOnClickListener {
                    AdminRepository.approveScheduleWithRoom(sc.maLichTruc, room.maPhong)
                    dialog.dismiss()
                    Toast.makeText(
                        this,
                        "Đã duyệt ca trực và xếp vào ${room.tenPhong}!",
                        Toast.LENGTH_LONG
                    ).show()
                    loadSchedules()
                }
            }
            sheetBinding.layoutAssignRoomList.addView(card.root)
        }

        sheetBinding.btnCloseAssignRoom.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}
