package vn.udn.ute.quanlyphongkham.ui.doctor

import android.app.DatePickerDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityDoctorPrescriptionBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetSuccessReceiptBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAdminCardBinding
import vn.udn.ute.quanlyphongkham.model.ChiTietDonThuoc
import vn.udn.ute.quanlyphongkham.repository.DoctorRepository
import vn.udn.ute.quanlyphongkham.util.SessionManager
import vn.udn.ute.quanlyphongkham.util.VietnameseTelex
import java.util.Calendar
import java.util.Locale

/**
 * Màn hình Kê đơn thuốc điện tử:
 * - Chip gợi ý danh mục thuốc phổ biến (không tự chèn cứng Paracetamol tránh kê nhầm)
 * - Chọn dạng bào chế (Viên nén, Viên nang, Gói bột, Chai siro, Tuýp bôi, Ống tiêm)
 * - Hẹn ngày tái khám bằng DatePickerDialog
 */
class DoctorPrescriptionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDoctorPrescriptionBinding
    private val medicineList = mutableListOf<ChiTietDonThuoc>()

    private var appointmentId: Int = 1
    private var patientPhone: String = "0912345678"
    private var patientName: String = "Bệnh nhân"
    private var symptoms: String = ""

    private val medicineForms = arrayOf("Viên nén", "Viên nang", "Viên sủi", "Gói bột", "Chai siro", "Tuýp bôi")

    private val suggestedTemplates = listOf(
        ChiTietDonThuoc(tenThuoc = "Paracetamol 500mg", lieuLuong = "1 viên/lần", cachDung = "Uống sáng - tối sau ăn khi sốt/đau", loaiThuoc = "Viên nén", soLuong = 10),
        ChiTietDonThuoc(tenThuoc = "Amoxicillin 500mg", lieuLuong = "1 viên/lần", cachDung = "Uống sáng - tối sau ăn 30 phút", loaiThuoc = "Viên nang", soLuong = 14),
        ChiTietDonThuoc(tenThuoc = "Omeprazole 20mg", lieuLuong = "1 viên/lần", cachDung = "Uống trước ăn sáng 30 phút", loaiThuoc = "Viên nang", soLuong = 14),
        ChiTietDonThuoc(tenThuoc = "Vitamin C 500mg", lieuLuong = "1 viên/lần", cachDung = "Hòa tan uống buổi sáng sau ăn", loaiThuoc = "Viên sủi", soLuong = 10),
        ChiTietDonThuoc(tenThuoc = "Loratadin 10mg", lieuLuong = "1 viên/lần", cachDung = "Uống buổi tối trước khi ngủ", loaiThuoc = "Viên nén", soLuong = 7)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDoctorPrescriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        appointmentId = intent.getIntExtra("EXTRA_APPOINTMENT_ID", 1)
        patientPhone = intent.getStringExtra("EXTRA_PATIENT_PHONE") ?: "0912345678"
        patientName = intent.getStringExtra("EXTRA_PATIENT_NAME") ?: "Nguyễn Văn Bệnh Nhân"
        symptoms = intent.getStringExtra("EXTRA_SYMPTOMS").orEmpty()

        binding.tvPatientSummary.text = "Kê đơn cho: $patientName ($patientPhone)\nTriệu chứng & Sinh hiệu: $symptoms"
        binding.btnBack.setOnClickListener { finish() }

        VietnameseTelex.attach(binding.etDiagnosis)
        VietnameseTelex.attach(binding.etDoctorNote)
        VietnameseTelex.attach(binding.etMedName)
        VietnameseTelex.attach(binding.etMedDosage)
        VietnameseTelex.attach(binding.etMedInstruction)
        binding.etDiagnosis.doAfterTextChanged { binding.tilDiagnosis.error = null }

        binding.etMedForm.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Chọn dạng bào chế thuốc")
                .setItems(medicineForms) { _, which ->
                    binding.etMedForm.setText(medicineForms[which])
                }
                .show()
        }

        binding.etFollowUpDate.setOnClickListener {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    binding.etFollowUpDate.setText(String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d))
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).apply {
                datePicker.minDate = System.currentTimeMillis()
            }.show()
        }

        setupQuickMedicineChips()
        renderMedicineList()

        binding.btnAddMedicineItem.setOnClickListener {
            val name = binding.etMedName.text?.toString().orEmpty().trim()
            val form = binding.etMedForm.text?.toString().orEmpty().trim().ifEmpty { "Viên nén" }
            val dosage = binding.etMedDosage.text?.toString().orEmpty().trim()
            val qty = binding.etMedQuantity.text?.toString().orEmpty().trim().toIntOrNull() ?: 10
            val instr = binding.etMedInstruction.text?.toString().orEmpty().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập tên thuốc hoặc chọn chip gợi ý!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            medicineList.add(
                ChiTietDonThuoc(
                    tenThuoc = name,
                    lieuLuong = dosage.ifEmpty { "1 $form/lần" },
                    cachDung = instr.ifEmpty { "Uống sáng - tối sau ăn" },
                    loaiThuoc = form,
                    soLuong = qty
                )
            )
            binding.etMedName.setText("")
            renderMedicineList()
        }

        binding.btnSavePrescription.setOnClickListener {
            savePrescriptionToSql()
        }
    }

    private fun setupQuickMedicineChips() {
        binding.layoutSuggestedMeds.removeAllViews()
        val density = resources.displayMetrics.density
        for (tpl in suggestedTemplates) {
            val btn = MaterialButton(this).apply {
                text = "+ ${tpl.tenThuoc}"
                isAllCaps = false
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minHeight = (36 * density).toInt()
                minimumHeight = 0
                setPadding((12 * density).toInt(), (6 * density).toInt(), (12 * density).toInt(), (6 * density).toInt())
                setBackgroundColor(Color.parseColor("#E0F2FE"))
                setTextColor(Color.parseColor("#0369A1"))
                cornerRadius = (16 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, (8 * density).toInt(), 0)
                }
                setOnClickListener {
                    medicineList.add(tpl)
                    Toast.makeText(this@DoctorPrescriptionActivity, "Đã thêm nhanh ${tpl.tenThuoc}", Toast.LENGTH_SHORT).show()
                    renderMedicineList()
                }
            }
            binding.layoutSuggestedMeds.addView(btn)
        }
    }

    private fun renderMedicineList() {
        binding.layoutAddedMedicines.removeAllViews()
        if (medicineList.isEmpty()) {
            val tvEmpty = TextView(this).apply {
                text = "Chưa có thuốc nào trong đơn. Hãy bấm chip gợi ý phía trên hoặc nhập thuốc mới."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13f
                setPadding(4, 8, 4, 8)
            }
            binding.layoutAddedMedicines.addView(tvEmpty)
            return
        }

        medicineList.forEachIndexed { index, med ->
            val medCard = ItemAdminCardBinding.inflate(layoutInflater, binding.layoutAddedMedicines, false)
            medCard.boxAvatar.setBackgroundResource(R.drawable.bg_squircle_teal)
            medCard.tvAvatarText.text = "#${index + 1}"
            medCard.tvItemTitle.text = med.tenThuoc
            medCard.tvItemSubtitle.text = "Dạng: ${med.loaiThuoc} • Liều lượng: ${med.lieuLuong}"
            medCard.tvItemBadge.text = "SL: ${med.soLuong}"
            medCard.tvItemDetails.text = "Cách dùng: ${med.cachDung}"
            medCard.layoutActions.visibility = View.VISIBLE
            medCard.btnPrimary.text = "Xóa thuốc này khỏi đơn"
            medCard.btnPrimary.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FEF2F2"))
            medCard.btnPrimary.setTextColor(Color.parseColor("#DC2626"))
            medCard.btnPrimary.setOnClickListener {
                medicineList.removeAt(index)
                renderMedicineList()
            }
            binding.layoutAddedMedicines.addView(medCard.root)
        }
    }

    private fun savePrescriptionToSql() {
        val diagnosis = binding.etDiagnosis.text?.toString().orEmpty().trim()
        val rawNote = binding.etDoctorNote.text?.toString().orEmpty().trim()
        val followUp = binding.etFollowUpDate.text?.toString().orEmpty().trim()
        val fullNote = buildString {
            append(rawNote.ifEmpty { "Uống thuốc đúng giờ theo chỉ định" })
            if (followUp.isNotEmpty()) {
                append(" • Hẹn tái khám ngày: $followUp")
            }
        }

        if (diagnosis.length < 3) {
            binding.tilDiagnosis.error = "Vui lòng nhập chẩn đoán bệnh lý"
            binding.etDiagnosis.requestFocus()
            return
        }
        if (medicineList.isEmpty()) {
            Toast.makeText(this, "Vui lòng thêm ít nhất 1 loại thuốc vào đơn!", Toast.LENGTH_SHORT).show()
            return
        }

        val docId = SessionManager.currentDoctorId ?: 1
        DoctorRepository.createPrescription(
            doctorId = docId,
            patientPhone = patientPhone,
            appointmentId = appointmentId,
            symptoms = symptoms,
            diagnosis = diagnosis,
            note = fullNote,
            items = medicineList
        )

        val sheetBinding = BottomSheetSuccessReceiptBinding.inflate(layoutInflater)
        sheetBinding.tvReceiptTitle.text = "Đã lưu Đơn thuốc thành công!"
        sheetBinding.tvReceiptSubtitle.text = "Đơn thuốc điện tử đã được lưu và gửi thông báo tới bệnh nhân $patientName."

        val rows = mutableListOf(
            "Bệnh nhân" to patientName,
            "Chẩn đoán" to diagnosis,
            "Số loại thuốc" to "${medicineList.size} loại thuốc"
        )
        if (followUp.isNotEmpty()) {
            rows.add("Hẹn tái khám" to followUp)
        }
        sheetBinding.layoutReceiptRows.removeAllViews()
        for ((label, value) in rows) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 6, 0, 6)
            }
            val tvL = TextView(this).apply {
                text = label
                setTextColor(Color.parseColor("#475569"))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvV = TextView(this).apply {
                text = value
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            row.addView(tvL)
            row.addView(tvV)
            sheetBinding.layoutReceiptRows.addView(row)
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.setCancelable(false)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true
        sheetBinding.btnReceiptPrimary.text = "Hoàn tất"
        sheetBinding.btnReceiptPrimary.setOnClickListener {
            dialog.dismiss()
            finish()
        }
        dialog.show()
    }
}
