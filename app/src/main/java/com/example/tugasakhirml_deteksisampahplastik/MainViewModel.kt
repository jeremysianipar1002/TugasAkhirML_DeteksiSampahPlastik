package com.example.tugasakhirml_deteksisampahplastik

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DetectionUiState(
    val isLoading: Boolean = false,
    val loadingStep: String = "",
    val loadingProgress: Float = 0f,
    val currentBitmap: Bitmap? = null,
    val predictedLabel: String? = null,
    val confidenceScore: Float = 0f,
    val inferenceTimeMs: Long = 0L,
    val resultAnimationKey: Int = 0,
    val classScores: List<Pair<String, Float>> = emptyList(),
    val historyList: List<DetectionHistoryItem> = emptyList(),
    val errorMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("deteksi_sampah_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(DetectionUiState())
    val uiState: StateFlow<DetectionUiState> = _uiState.asStateFlow()

    private val classifierDelegate = lazy {
        HybridClassifier(getApplication())
    }
    private val classifier: HybridClassifier by classifierDelegate

    init {
        loadHistory()
    }

    fun processImageUri(uri: Uri, source: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    loadingStep = "Memuat & menyesuaikan ukuran citra...",
                    loadingProgress = 0.25f,
                    errorMessage = null,
                )
            }

            try {
                val bitmap = BitmapLoader.loadFromUri(getApplication(), uri)
                if (bitmap == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadingStep = "",
                            loadingProgress = 0f,
                            errorMessage = "Gagal memuat gambar.",
                        )
                    }
                    return@launch
                }

                
                delay(220)
                _uiState.update {
                    it.copy(
                        loadingStep = "Ekstraksi fitur visual MobileNetV2...",
                        loadingProgress = 0.62f,
                    )
                }

                val startTime = SystemClock.elapsedRealtime()
                val (topLabel, rawConfidence, allScores) = classifier.classify(bitmap)
                val elapsedMs = SystemClock.elapsedRealtime() - startTime

                
                _uiState.update {
                    it.copy(
                        loadingStep = "Klasifikasi margin hyperplane SVM...",
                        loadingProgress = 0.92f,
                    )
                }
                delay(180)

                val topConfidence = rawConfidence * 100f
                val classPercentages = allScores.map { (label, score) -> label to (score * 100f) }

                val savedPath = saveBitmapToInternalStorage(bitmap)
                val timeString = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
                    .format(Date())

                val newItem = DetectionHistoryItem(
                    id = UUID.randomUUID().toString(),
                    imagePath = savedPath,
                    label = topLabel,
                    confidence = topConfidence,
                    timestamp = timeString,
                    source = source,
                )

                var updatedHistory: List<DetectionHistoryItem> = emptyList()
                _uiState.update { state ->
                    updatedHistory = listOf(newItem) + state.historyList
                    state.copy(
                        isLoading = false,
                        loadingStep = "",
                        loadingProgress = 1f,
                        currentBitmap = bitmap,
                        predictedLabel = topLabel,
                        confidenceScore = topConfidence,
                        inferenceTimeMs = elapsedMs,
                        resultAnimationKey = state.resultAnimationKey + 1,
                        classScores = classPercentages,
                        historyList = updatedHistory,
                    )
                }
                saveHistoryToPrefs(updatedHistory)
            } catch (e: OutOfMemoryError) {
                Log.e("MainViewModel", "Out of memory during classification", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingStep = "",
                        loadingProgress = 0f,
                        errorMessage = "Memori perangkat penuh saat memproses model ML.",
                    )
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Classification failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadingStep = "",
                        loadingProgress = 0f,
                        errorMessage = "Error deteksi: ${e.message}",
                    )
                }
            }
        }
    }

    fun clearCurrentResult() {
        _uiState.update {
            it.copy(
                currentBitmap = null,
                predictedLabel = null,
                confidenceScore = 0f,
                inferenceTimeMs = 0L,
                classScores = emptyList(),
                errorMessage = null,
            )
        }
    }

    fun setError(message: String?) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value.historyList
                .find { it.id == id }
                ?.let { File(it.imagePath).delete() }

            var updated: List<DetectionHistoryItem> = emptyList()
            _uiState.update { state ->
                updated = state.historyList.filterNot { it.id == id }
                state.copy(historyList = updated)
            }
            saveHistoryToPrefs(updated)
        }
    }

    private fun saveBitmapToInternalStorage(bitmap: Bitmap): String {
        val dir = File(getApplication<Application>().filesDir, "history_images")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return file.absolutePath
    }

    private fun saveHistoryToPrefs(list: List<DetectionHistoryItem>) {
        val jsonArray = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("imagePath", item.imagePath)
                put("label", item.label)
                put("confidence", item.confidence.toDouble())
                put("timestamp", item.timestamp)
                put("source", item.source)
            }
            jsonArray.put(obj)
        }
        prefs.edit {
            putString("history_json", jsonArray.toString())
        }
    }

    private fun loadHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = prefs.getString("history_json", null) ?: return@launch
            val jsonArray = JSONArray(raw)
            val items = mutableListOf<DetectionHistoryItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                items.add(
                    DetectionHistoryItem(
                        id = obj.getString("id"),
                        imagePath = obj.getString("imagePath"),
                        label = obj.getString("label"),
                        confidence = obj.getDouble("confidence").toFloat(),
                        timestamp = obj.getString("timestamp"),
                        source = obj.optString("source", "Galeri"),
                    ),
                )
            }
            _uiState.update { it.copy(historyList = items) }
        }
    }

    override fun onCleared() {
        if (classifierDelegate.isInitialized()) {
            classifier.close()
        }
    }
}
