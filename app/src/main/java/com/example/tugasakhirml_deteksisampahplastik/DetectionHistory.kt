package com.example.tugasakhirml_deteksisampahplastik

data class DetectionHistoryItem(
    val id: String,
    val imagePath: String,
    val label: String,
    val confidence: Float,
    val timestamp: String,
    val source: String,
)

data class ClassificationResult(
    val label: String,
    val confidence: Float,
    val allScores: List<Pair<String, Float>> = emptyList(),
)

object WasteLabels {
    private const val CLEAN_LABEL = "Sungai_Bersih"

    // Urutan alfabetis LabelEncoder dari dataset Colab (sesuai n_support di svm_weights.json)
    private val indexToName = mapOf(
        "0" to "Kaleng/Logam",
        "1" to "Kertas/Kardus",
        "2" to "Plastik_Botol",
        "3" to "Plastik_Cup/Sedotan",
        "4" to "Plastik_Kantong",
        "5" to "Plastik_Sachet/Bungkus",
        "6" to "Sampah_Organik/Kayu",
        "7" to "Sungai_Bersih",
    )

    fun resolve(rawLabel: String): String = indexToName[rawLabel] ?: rawLabel

    fun displayName(rawLabel: String): String = resolve(rawLabel).replace("_", " ")

    fun isClean(rawLabel: String?): Boolean = (rawLabel != null) && (resolve(rawLabel) == CLEAN_LABEL)

    fun wasteGroup(rawLabel: String?): String {
        val resolved = rawLabel?.let(::resolve) ?: return "-"
        return when {
            resolved == CLEAN_LABEL -> "Kondisi Bersih (Non-Sampah)"
            resolved.startsWith("Plastik_") -> "Sampah Plastik"
            else -> "Sampah Non-Plastik"
        }
    }
}
