package vn.udn.ute.quanlyphongkham.ui.patient

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import vn.udn.ute.quanlyphongkham.R
import vn.udn.ute.quanlyphongkham.databinding.ActivityAiSymptomBinding
import vn.udn.ute.quanlyphongkham.databinding.BottomSheetAiSettingsBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemAiResultCardBinding
import vn.udn.ute.quanlyphongkham.databinding.ItemDoctorCardBinding
import vn.udn.ute.quanlyphongkham.model.AiAnalysisResult
import vn.udn.ute.quanlyphongkham.repository.AiRepository
import vn.udn.ute.quanlyphongkham.repository.PatientRepository
import vn.udn.ute.quanlyphongkham.util.AiSettingsManager
import vn.udn.ute.quanlyphongkham.util.DoctorFormatter
import vn.udn.ute.quanlyphongkham.util.ExternalAiClient
import vn.udn.ute.quanlyphongkham.util.SessionManager
import java.util.concurrent.Executors

/**
 * Màn hình Trợ lý Y tế AI Chẩn đoán triệu chứng.
 * Kết hợp bộ luật tri thức y khoa đã huấn luyện (Triage v2) và tùy chọn kết nối Gemini AI trực tuyến.
 */
class AiSymptomActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiSymptomBinding
    private var lastClickTime: Long = 0L
    private val aiExecutor = Executors.newSingleThreadExecutor()

    private val quickChips = listOf(
        "Đau đầu dữ dội, cứng gáy, chóng mặt",
        "Tức ngực, khó thở, tim đập nhanh",
        "Đau bụng thượng vị, ợ chua, trào ngược",
        "Ho kéo dài, đau rát họng, sổ mũi",
        "Đau mỏi cổ vai gáy, tê bì chân tay",
        "Nổi mẩn đỏ, ngứa da dị ứng",
        "Mờ mắt, đau nhức hốc mắt",
        "Trẻ sốt cao liên tục, biếng ăn",
        "Chậm kinh, đau bụng dưới, buồn nôn"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiSymptomBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnAiSettings.setOnClickListener { showAiSettingsDialog() }
        vn.udn.ute.quanlyphongkham.util.VietnameseTelex.attach(binding.etSymptom)
        binding.etSymptom.doAfterTextChanged { binding.tilSymptom.error = null }

        updateHeaderAiMode()
        setupQuickSymptomChips()
        addBotWelcomeMessage()

        binding.btnAnalyze.setOnClickListener {
            if (SystemClock.elapsedRealtime() - lastClickTime < 600L) return@setOnClickListener
            lastClickTime = SystemClock.elapsedRealtime()

            val input = binding.etSymptom.text?.toString().orEmpty().trim()
            if (input.length < 3) {
                binding.tilSymptom.error = "Vui lòng mô tả triệu chứng rõ hơn (ít nhất 3 ký tự)"
                binding.etSymptom.requestFocus()
                return@setOnClickListener
            }
            if (!AiRepository.isValidSymptomInput(input)) {
                binding.tilSymptom.error = "Nội dung chưa hợp lệ. Hãy nhập mô tả triệu chứng cụ thể (VD: đau đầu, sốt cao, đau dạ dày...)"
                binding.etSymptom.requestFocus()
                return@setOnClickListener
            }

            binding.etSymptom.setText("")
            processSymptomAnalysis(input)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        aiExecutor.shutdownNow()
    }

    private fun updateHeaderAiMode() {
        binding.tvAiModeSubtitle.text = if (AiSettingsManager.isExternalAiEnabled(this)) {
            val providerLabel = when (AiSettingsManager.getProvider(this)) {
                AiSettingsManager.PROVIDER_GEMINI -> "Gemini AI"
                AiSettingsManager.PROVIDER_OPENAI_COMPAT -> "OpenAI/OpenRouter"
                else -> "Groq Llama 3.3"
            }
            "Đang bật: $providerLabel (${AiSettingsManager.getModelName(this)})"
        } else {
            "Triage Y khoa v2 (13+ nhóm bệnh) • Bấm ⚙️ chọn Groq/Gemini"
        }
    }

    private fun setupQuickSymptomChips() {
        binding.layoutQuickSymptoms.removeAllViews()
        val density = resources.displayMetrics.density
        val padH = (14 * density).toInt()
        val padV = (8 * density).toInt()
        for (symptom in quickChips) {
            val btn = MaterialButton(this).apply {
                text = symptom
                isAllCaps = false
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minHeight = (38 * density).toInt()
                minimumHeight = 0
                setPadding(padH, padV, padH, padV)
                setBackgroundColor(Color.WHITE)
                setTextColor(Color.parseColor("#1E40AF"))
                cornerRadius = (20 * density).toInt()
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, (10 * density).toInt(), 0)
                layoutParams = params
                setOnClickListener {
                    processSymptomAnalysis(symptom)
                }
            }
            binding.layoutQuickSymptoms.addView(btn)
        }
    }

    private fun addBotWelcomeMessage() {
        val card = MaterialCardView(this).apply {
            radius = 28f
            setCardBackgroundColor(Color.WHITE)
            cardElevation = 2f
            strokeWidth = 2
            strokeColor = Color.parseColor("#E2E8F0")
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 0, 20)
            layoutParams = params
        }
        val tv = TextView(this).apply {
            text = "Xin chào ${SessionManager.currentName.ifBlank { "Bạn" }}!\n" +
                "Tôi là Trợ lý Y tế AI HealthMate v2 hỗ trợ nhận diện tự nhiên các triệu chứng thuộc cả 11 chuyên khoa (Nội, Ngoại, Nhi, Sản, Da liễu, Mắt, Tai Mũi Họng, Thần kinh, Tim mạch, Tiêu hóa, Cơ Xương Khớp).\n" +
                "• Bạn có thể nhập mô tả tự nhiên bất kỳ, hoặc bấm nút ⚙️ AI góc trên phải để kết nối trực tiếp Google Gemini AI bên ngoài."
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 14f
            setLineSpacing(6f, 1f)
            setPadding(36, 28, 36, 28)
        }
        card.addView(tv)
        binding.layoutChatMessages.addView(card)
    }

    private fun processSymptomAnalysis(symptomInput: String) {
        val userCard = MaterialCardView(this).apply {
            radius = 28f
            setCardBackgroundColor(Color.parseColor("#2563EB"))
            cardElevation = 1f
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(72, 0, 0, 18)
            layoutParams = params
        }
        val tvUser = TextView(this).apply {
            text = "Triệu chứng của tôi: $symptomInput"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(32, 22, 32, 22)
        }
        userCard.addView(tvUser)
        binding.layoutChatMessages.addView(userCard)

        val phone = SessionManager.currentPhone.ifBlank { "0912345678" }
        val useGemini = AiSettingsManager.isExternalAiEnabled(this)

        if (!useGemini) {
            val result = AiRepository.analyzeSymptoms(symptomInput, phone)
            addAiResultCard(result)
            binding.scrollChat.post { binding.scrollChat.fullScroll(View.FOCUS_DOWN) }
            return
        }

        // Gọi Gemini AI trực tuyến trên background thread kèm loading indicator
        val loadingCard = MaterialCardView(this).apply {
            radius = 24f
            setCardBackgroundColor(Color.parseColor("#EFF6FF"))
            cardElevation = 1f
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 0, 0, 18)
            layoutParams = params
        }
        val tvLoading = TextView(this).apply {
            text = "✨ Gemini AI đang phân tích triệu chứng..."
            setTextColor(Color.parseColor("#1E40AF"))
            textSize = 13f
            setPadding(28, 18, 28, 18)
        }
        loadingCard.addView(tvLoading)
        binding.layoutChatMessages.addView(loadingCard)
        binding.scrollChat.post { binding.scrollChat.fullScroll(View.FOCUS_DOWN) }

        val provider = AiSettingsManager.getProvider(this)
        val apiKey = AiSettingsManager.getGeminiApiKey(this)
        val model = AiSettingsManager.getModelName(this)
        val endpoint = AiSettingsManager.getCustomEndpoint(this)
        val deptNames = PatientRepository.getAllDepartments().map { it.tenKhoa }

        aiExecutor.execute {
            val externalCall = ExternalAiClient.analyzeSymptomOnline(
                provider = provider,
                apiKey = apiKey,
                modelName = model,
                customEndpoint = endpoint,
                symptomText = symptomInput,
                availableDepartments = deptNames
            )
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                binding.layoutChatMessages.removeView(loadingCard)
                val extResp = externalCall.response
                val result = if (extResp != null) {
                    AiRepository.buildResultFromExternalAi(symptomInput, phone, extResp)
                } else {
                    Toast.makeText(
                        this,
                        "${externalCall.errorMessage} Đang dùng HealthMate AI nội bộ.",
                        Toast.LENGTH_SHORT
                    ).show()
                    AiRepository.analyzeSymptoms(symptomInput, phone)
                }
                addAiResultCard(result)
                binding.scrollChat.post { binding.scrollChat.fullScroll(View.FOCUS_DOWN) }
            }
        }
    }

    private fun showAiSettingsDialog() {
        val sheetBinding = BottomSheetAiSettingsBinding.inflate(layoutInflater)
        val providerKeys = listOf(
            AiSettingsManager.PROVIDER_GROQ,
            AiSettingsManager.PROVIDER_GEMINI,
            AiSettingsManager.PROVIDER_OPENAI_COMPAT
        )
        val providerLabels = listOf(
            "Groq Cloud (Llama 3.3 70B — Ổn định & Nhanh)",
            "Google Gemini (Tự động dự phòng 2.0-flash)",
            "OpenRouter / OpenAI-Compatible"
        )
        sheetBinding.spAiProvider.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            providerLabels
        )
        val currentProvider = AiSettingsManager.getProvider(this)
        val initIdx = providerKeys.indexOf(currentProvider).coerceAtLeast(0)
        sheetBinding.spAiProvider.setSelection(initIdx)

        sheetBinding.swAiOnline.isChecked = AiSettingsManager.isExternalAiEnabled(this) ||
            AiSettingsManager.getGeminiApiKey(this).isNotBlank()
        sheetBinding.etAiApiKey.setText(AiSettingsManager.getGeminiApiKey(this))
        sheetBinding.etAiModel.setText(AiSettingsManager.getModelName(this))
        sheetBinding.etAiEndpoint.setText(AiSettingsManager.getCustomEndpoint(this))
        sheetBinding.tilCustomEndpoint.visibility =
            if (currentProvider == AiSettingsManager.PROVIDER_OPENAI_COMPAT) View.VISIBLE else View.GONE

        var firstSelect = true
        sheetBinding.spAiProvider.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = providerKeys[position]
                sheetBinding.tilCustomEndpoint.visibility =
                    if (selected == AiSettingsManager.PROVIDER_OPENAI_COMPAT) View.VISIBLE else View.GONE
                if (!firstSelect) {
                    sheetBinding.etAiModel.setText(AiSettingsManager.defaultModelFor(selected))
                }
                firstSelect = false
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.behavior.skipCollapsed = true

        sheetBinding.btnCloseAiSettings.setOnClickListener { dialog.dismiss() }
        sheetBinding.btnSaveAiSettings.setOnClickListener {
            val selectedProvider = providerKeys[sheetBinding.spAiProvider.selectedItemPosition]
            val key = sheetBinding.etAiApiKey.text?.toString().orEmpty().trim()
            val model = sheetBinding.etAiModel.text?.toString().orEmpty().trim()
            val endpoint = sheetBinding.etAiEndpoint.text?.toString().orEmpty().trim()

            AiSettingsManager.setProvider(this, selectedProvider)
            AiSettingsManager.setGeminiApiKey(this, key)
            AiSettingsManager.setModelName(this, model)
            if (endpoint.isNotBlank()) AiSettingsManager.setCustomEndpoint(this, endpoint)
            AiSettingsManager.setExternalAiEnabled(this, sheetBinding.swAiOnline.isChecked && key.isNotEmpty())
            updateHeaderAiMode()
            dialog.dismiss()
            Toast.makeText(
                this,
                if (AiSettingsManager.isExternalAiEnabled(this)) "Đã bật AI trực tuyến!" else "Đang dùng HealthMate AI Y khoa v2!",
                Toast.LENGTH_SHORT
            ).show()
        }
        dialog.show()
    }

    private fun addAiResultCard(result: AiAnalysisResult) {
        val aiCard = ItemAiResultCardBinding.inflate(layoutInflater, binding.layoutChatMessages, false)

        if (!result.isRecognized) {
            aiCard.tvPriorityBadge.text = "CHƯA ĐỦ THÔNG TIN Y KHOA"
            aiCard.tvPriorityBadge.setBackgroundResource(R.drawable.bg_badge_amber)
            aiCard.tvPriorityBadge.setTextColor(Color.parseColor("#D97706"))
            aiCard.tvConfidenceBadge.text = "Không xác định"
            aiCard.tvDeptBoxLabel.text = "Trạng thái phân tích triệu chứng"
            aiCard.tvRecommendedDept.text = "Vui lòng mô tả triệu chứng rõ hơn"
            aiCard.tvMatchedRule.text = "[${result.engineSource}] ${result.ruleName}"
            aiCard.tvAiAdvice.text = result.advice
            aiCard.tvSuggestedDoctorsTitle.visibility = View.GONE
            aiCard.layoutSuggestedDoctors.visibility = View.GONE
            binding.layoutChatMessages.addView(aiCard.root)
            return
        }

        when (result.priority) {
            5 -> {
                aiCard.tvPriorityBadge.text = "MỨC 5 - CẤP CỨU / RẤT KHẨN CẤP"
                aiCard.tvPriorityBadge.setBackgroundResource(R.drawable.bg_badge_red)
                aiCard.tvPriorityBadge.setTextColor(Color.parseColor("#DC2626"))
            }
            4 -> {
                aiCard.tvPriorityBadge.text = "MỨC 4 - KHẨN CẤP"
                aiCard.tvPriorityBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                aiCard.tvPriorityBadge.setTextColor(Color.parseColor("#D97706"))
            }
            3 -> {
                aiCard.tvPriorityBadge.text = "MỨC 3 - CẦN KHÁM SỚM"
                aiCard.tvPriorityBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                aiCard.tvPriorityBadge.setTextColor(Color.parseColor("#D97706"))
            }
            else -> {
                aiCard.tvPriorityBadge.text = "MỨC ${result.priority} - KHÁM ĐỊNH KỲ"
                aiCard.tvPriorityBadge.setBackgroundResource(R.drawable.bg_badge_green)
                aiCard.tvPriorityBadge.setTextColor(Color.parseColor("#059669"))
            }
        }

        aiCard.tvConfidenceBadge.text = "Độ tin cậy: ${result.confidence}%"
        aiCard.tvDeptBoxLabel.text = "Chuyên khoa đề xuất thăm khám"
        aiCard.tvRecommendedDept.text = "Khoa ${result.recommendedDepartment}"
        aiCard.tvMatchedRule.text = "[${result.engineSource}] ${result.ruleName}"
        aiCard.tvAiAdvice.text = result.advice

        aiCard.layoutSuggestedDoctors.removeAllViews()
        if (result.suggestedDoctors.isEmpty()) {
            aiCard.tvSuggestedDoctorsTitle.visibility = View.GONE
            aiCard.layoutSuggestedDoctors.visibility = View.GONE
        } else {
            aiCard.tvSuggestedDoctorsTitle.visibility = View.VISIBLE
            aiCard.layoutSuggestedDoctors.visibility = View.VISIBLE
            for (doc in result.suggestedDoctors) {
                val docBinding = ItemDoctorCardBinding.inflate(layoutInflater, aiCard.layoutSuggestedDoctors, false)
                docBinding.tvDocInitials.text = DoctorFormatter.initials(doc.hoTen)
                docBinding.tvDocName.text = DoctorFormatter.formatName(doc.hocVi, doc.hoTen)
                docBinding.tvDocDeptBadge.text = "Khoa ${doc.tenKhoa}"
                docBinding.tvDocExp.text = "• ${doc.kinhNghiem}"
                docBinding.tvDocRating.text = String.format("%.1f", doc.danhGia)
                docBinding.tvDocBio.text = doc.chiTietChuyenMon
                docBinding.btnBookDoctor.text = "Đặt khám với bác sĩ này →"
                docBinding.btnBookDoctor.setOnClickListener {
                    val intent = Intent(this, BookingActivity::class.java)
                    intent.putExtra("EXTRA_DOCTOR_ID", doc.maBacSi)
                    startActivity(intent)
                }
                aiCard.layoutSuggestedDoctors.addView(docBinding.root)
            }
        }

        binding.layoutChatMessages.addView(aiCard.root)
    }
}
