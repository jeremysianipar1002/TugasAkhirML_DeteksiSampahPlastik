package com.example.tugasakhirml_deteksisampahplastik

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import kotlin.math.exp

class SvmModel(context: Context, assetFileName: String = "svm_weights.json") {

    private var kernel: String = "rbf"
    private var gamma: Double = 0.0
    val classes: List<String>
    private var scalerMean: DoubleArray = DoubleArray(0)
    private var scalerScale: DoubleArray = DoubleArray(0)
    private var intercept: DoubleArray = DoubleArray(0)
    private var dualCoef: Array<DoubleArray> = emptyArray()
    private var supportVectors: Array<FloatArray> = emptyArray()
    private var nSupport: IntArray = IntArray(0)

    init {
        val parsedClasses = mutableListOf<String>()
        context.assets.open(assetFileName).bufferedReader().use { buffered ->
            JsonReader(buffered).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "kernel" -> kernel = reader.nextString()
                        "gamma" -> gamma = reader.nextDouble()
                        "classes" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                val rawLabel = when (reader.peek()) {
                                    JsonToken.NUMBER, JsonToken.STRING -> reader.nextString()
                                    else -> {
                                        reader.skipValue()
                                        ""
                                    }
                                }
                                if (rawLabel.isNotEmpty()) {
                                    parsedClasses.add(WasteLabels.resolve(rawLabel))
                                }
                            }
                            reader.endArray()
                        }
                        "scaler_mean" -> scalerMean = readDoubleArray(reader)
                        "scaler_scale" -> scalerScale = readDoubleArray(reader)
                        "intercept" -> intercept = readDoubleArray(reader)
                        "dual_coef" -> dualCoef = readDoubleMatrix(reader)
                        "support_vectors" -> supportVectors = readFloatMatrix(reader)
                        "n_support" -> nSupport = readIntArray(reader)
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        classes = parsedClasses
    }

    private fun readDoubleArray(reader: JsonReader): DoubleArray {
        val list = ArrayList<Double>()
        reader.beginArray()
        while (reader.hasNext()) {
            list.add(reader.nextDouble())
        }
        reader.endArray()
        return list.toDoubleArray()
    }

    private fun readIntArray(reader: JsonReader): IntArray {
        val list = ArrayList<Int>()
        reader.beginArray()
        while (reader.hasNext()) {
            list.add(reader.nextInt())
        }
        reader.endArray()
        return list.toIntArray()
    }

    private fun readDoubleMatrix(reader: JsonReader): Array<DoubleArray> {
        val rows = ArrayList<DoubleArray>()
        reader.beginArray()
        while (reader.hasNext()) {
            rows.add(readDoubleArray(reader))
        }
        reader.endArray()
        return rows.toTypedArray()
    }

    private fun readFloatMatrix(reader: JsonReader): Array<FloatArray> {
        val rows = ArrayList<FloatArray>(1500)
        val buffer = ArrayList<Float>(1280)
        reader.beginArray()
        while (reader.hasNext()) {
            buffer.clear()
            reader.beginArray()
            while (reader.hasNext()) {
                buffer.add(reader.nextDouble().toFloat())
            }
            reader.endArray()
            rows.add(buffer.toFloatArray())
        }
        reader.endArray()
        return rows.toTypedArray()
    }

    fun predict(rawFeatures: FloatArray): ClassificationResult {
        val x = DoubleArray(rawFeatures.size) { i ->
            if ((i < scalerScale.size) && (scalerScale[i] != 0.0)) {
                (rawFeatures[i].toDouble() - scalerMean[i]) / scalerScale[i]
            } else {
                rawFeatures[i].toDouble()
            }
        }

        val kValues = DoubleArray(supportVectors.size) { i ->
            computeKernel(x, supportVectors[i])
        }

        val numClasses = classes.size
        val startIdx = IntArray(numClasses)
        for (i in 1 until numClasses) {
            startIdx[i] = startIdx[i - 1] + nSupport[i - 1]
        }

        val votes = IntArray(numClasses)
        val decisionSums = DoubleArray(numClasses)
        var pairIdx = 0

        for (i in 0 until numClasses) {
            for (j in (i + 1) until numClasses) {
                var sum = intercept[pairIdx]
                for (k in 0 until nSupport[i]) {
                    val svIdx = startIdx[i] + k
                    sum += dualCoef[j - 1][svIdx] * kValues[svIdx]
                }
                for (k in 0 until nSupport[j]) {
                    val svIdx = startIdx[j] + k
                    sum += dualCoef[i][svIdx] * kValues[svIdx]
                }

                if (sum > 0) votes[i]++ else votes[j]++
                decisionSums[i] += sum
                decisionSums[j] -= sum
                pairIdx++
            }
        }

        var bestClassIdx = 0
        for (i in 1 until numClasses) {
            if (votes[i] > votes[bestClassIdx] ||
                (votes[i] == votes[bestClassIdx] && decisionSums[i] > decisionSums[bestClassIdx])
            ) {
                bestClassIdx = i
            }
        }

        val maxLogit = decisionSums.maxOrNull() ?: 0.0
        val expScores = decisionSums.map { exp(it - maxLogit) }
        val sumExp = expScores.sum().takeIf { it > 0.0 } ?: 1.0
        val allScores = classes
            .asSequence()
            .mapIndexed { idx, label -> label to (expScores[idx] / sumExp).toFloat() }
            .sortedByDescending { (_, score) -> score }
            .toList()
        val confidence = (expScores[bestClassIdx] / sumExp).toFloat()

        return ClassificationResult(
            label = classes[bestClassIdx],
            confidence = confidence,
            allScores = allScores,
        )
    }

    private fun computeKernel(x1: DoubleArray, x2: FloatArray): Double {
        return when (kernel) {
            "linear" -> {
                var dot = 0.0
                for (i in x1.indices) dot += x1[i] * x2[i]
                dot
            }
            "rbf" -> {
                var sqDist = 0.0
                for (i in x1.indices) {
                    val diff = x1[i] - x2[i]
                    sqDist += diff * diff
                }
                exp(-gamma * sqDist)
            }
            else -> 0.0
        }
    }
}
