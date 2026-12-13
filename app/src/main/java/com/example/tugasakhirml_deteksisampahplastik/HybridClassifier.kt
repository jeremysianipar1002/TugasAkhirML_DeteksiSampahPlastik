package com.example.tugasakhirml_deteksisampahplastik

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class HybridClassifier(context: Context) : Closeable {

    private val interpreter: Interpreter
    private val svmModel: SvmModel
    private val inputSize = 224

    init {
        val modelBuffer = loadModelFile(context)
        interpreter = Interpreter(modelBuffer)
        svmModel = SvmModel(context, SVM_WEIGHTS_FILE)
    }

    private fun loadModelFile(context: Context): MappedByteBuffer {
        return context.assets.openFd(MODEL_FILE).use { fileDescriptor ->
            FileInputStream(fileDescriptor.fileDescriptor).use { inputStream ->
                inputStream.channel.use { fileChannel ->
                    fileChannel.map(
                        FileChannel.MapMode.READ_ONLY,
                        fileDescriptor.startOffset,
                        fileDescriptor.declaredLength,
                    )
                }
            }
        }
    }

    fun classify(bitmap: Bitmap): ClassificationResult {
        val resized = bitmap.scale(inputSize, inputSize)
        val inputBuffer = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * Float.SIZE_BYTES)
        inputBuffer.order(ByteOrder.nativeOrder())

        val intValues = IntArray(inputSize * inputSize)
        resized.getPixels(intValues, 0, inputSize, 0, 0, inputSize, inputSize)

        for (pixel in intValues) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF

            // Normalisasi standar MobileNetV2 Keras: [-1, 1]
            // (Jika di Colab Anda memakai / 255.0f, ubah rumus di bawah menjadi r / 255.0f)
            inputBuffer.putFloat((r - 127.5f) / 127.5f)
            inputBuffer.putFloat((g - 127.5f) / 127.5f)
            inputBuffer.putFloat((b - 127.5f) / 127.5f)
        }
        inputBuffer.rewind()

        val outputShape = interpreter.getOutputTensor(0).shape()
        val featureDim = outputShape.last()
        val outputFeatures = Array(1) { FloatArray(featureDim) }

        interpreter.run(inputBuffer, outputFeatures)
        return svmModel.predict(outputFeatures[0])
    }

    override fun close() {
        interpreter.close()
    }

    private companion object {
        const val MODEL_FILE = "mobilenetv2_feature_extractor.tflite"
        const val SVM_WEIGHTS_FILE = "svm_weights.json"
    }
}
