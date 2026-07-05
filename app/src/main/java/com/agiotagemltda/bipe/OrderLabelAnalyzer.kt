package com.agiotagemltda.bipe

import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class OrderLabelAnalyzer(
    private val onOrderFound: (String) -> Unit
) : ImageAnalysis.Analyzer {

    // 1. Cliente OCR (Texto)
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    // 2. Cliente Barcode (Código de Barras - Muito mais rápido)
    private val barcodeOptions = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
        .build()
    private val barcodeScanner = BarcodeScanning.getClient(barcodeOptions)

    private val startupTime = System.currentTimeMillis()
    private var lastScanTime = 0L
    private var isProcessing = false

    // Regex para Textos (Tolerantes a erros de OCR)
    private val amazonFuzzyRegex = Regex("""[0-9OoIiLlSs]{3}-[0-9OoIiLlSs]{7}-[0-9OoIiLlSs]{7}""")
    private val amazonStrictRegex = Regex("""\d{3}-\d{7}-\d{7}""")

    // Shopee: A trava (?![A-Z0-9]) garante que ele não roube códigos maiores
    private val shopeeRegex = Regex("""2[0-9]{3}[A-Z0-9]{10}(?![A-Z0-9])""")

    // Mercado Livre (Fuzzy): Aceita "Z" no lugar de "2", "O" no lugar de "0", etc. Limite de 10 a 25 caracteres.
    private val mlFuzzyRegex = Regex("""[0-9ZzOoIiLlSs]{10,25}""")
    private val mlStrictRegex = Regex("""\d{10,25}""")

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()

        // Respeita o delay inicial e o cooldown, e evita sobreposição de processamento
        if (currentTime - startupTime < 1500 || currentTime - lastScanTime < 2000 || isProcessing) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            isProcessing = true

            // ETAPA 1: Tenta ler o Código de Barras primeiro (A prova de falhas)
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    var foundId: String? = null

                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue ?: continue
                        val normalizedValue = rawValue.replace(Regex("\\s+"), "").uppercase()

                        // Verifica se o código de barras lido tem os formatos aceitos
                        if (shopeeRegex.matches(normalizedValue) ||
                            amazonStrictRegex.matches(normalizedValue) ||
                            mlStrictRegex.matches(normalizedValue)) {
                            foundId = normalizedValue
                            break
                        }
                    }

                    if (foundId != null) {
                        // Código de barras lido com sucesso!
                        lastScanTime = System.currentTimeMillis()
                        isProcessing = false
                        onOrderFound(foundId)
                        imageProxy.close()
                    } else {
                        // ETAPA 2: Falhou no código de barras, tenta ler o Texto (OCR) na mesma imagem
                        processTextRecognition(image, imageProxy)
                    }
                }
                .addOnFailureListener {
                    // Falha no motor de barcode, tenta ler o texto mesmo assim
                    processTextRecognition(image, imageProxy)
                }
        } else {
            imageProxy.close()
        }
    }

    // Processamento do Texto (OCR) com dedução inteligente
    private fun processTextRecognition(image: InputImage, imageProxy: ImageProxy) {
        textRecognizer.process(image)
            .addOnSuccessListener { visionText ->
                val normalizedText = visionText.text.replace(Regex("\\s+"), "").uppercase()

                // 1. Shopee
                val shopeeMatch = shopeeRegex.find(normalizedText)
                if (shopeeMatch != null) {
                    lastScanTime = System.currentTimeMillis()
                    onOrderFound(shopeeMatch.value)
                    return@addOnSuccessListener
                }

                // 2. Amazon
                val amazonFuzzyMatch = amazonFuzzyRegex.find(normalizedText)
                if (amazonFuzzyMatch != null) {
                    val correctedAmazonId = amazonFuzzyMatch.value
                        .replace("O", "0").replace("I", "1")
                        .replace("L", "1").replace("S", "5").replace("B", "8")

                    lastScanTime = System.currentTimeMillis()
                    onOrderFound(correctedAmazonId)
                    return@addOnSuccessListener
                }

                // 3. Mercado Livre (Substitui Z por 2, O por 0, etc.)
                val mlMatch = mlFuzzyRegex.find(normalizedText)
                if (mlMatch != null) {
                    val correctedMlId = mlMatch.value
                        .replace("Z", "2")
                        .replace("O", "0")
                        .replace("I", "1")
                        .replace("L", "1")
                        .replace("S", "5")
                        .replace("B", "8")

                    lastScanTime = System.currentTimeMillis()
                    onOrderFound(correctedMlId)
                    return@addOnSuccessListener
                }
            }
            .addOnCompleteListener {
                // Libera a trava e o frame para a câmera continuar fluindo
                isProcessing = false
                imageProxy.close()
            }
    }
}