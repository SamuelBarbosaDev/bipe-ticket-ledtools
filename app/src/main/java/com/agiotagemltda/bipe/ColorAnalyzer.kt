package com.agiotagemltda.bipe

import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

enum class DetectedColor {
    VERMELHO, VERDE, AZUL, ROSA, BRANCO, PRETO, DESCONHECIDO
}

class ColorAnalyzer(
    private val expectedColor: DetectedColor,
    private val onColorMatched: () -> Unit
) : ImageAnalysis.Analyzer {

    private var isProcessing = false
    private var lastMatchTime = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val currentTime = System.currentTimeMillis()

        // Cooldown de 2 segundos para não sobrecarregar
        if (isProcessing || currentTime - lastMatchTime < 2000) {
            imageProxy.close()
            return
        }

        isProcessing = true

        try {
            val bitmap = imageProxy.toBitmap()

            // 1. AUMENTAMOS A ÁREA DE LEITURA (De 40 para 120 pixels)
            // Isso garante que vamos pegar uma boa parte da bolinha colorida
            // ignorando pequenas sujeiras ou tremidas de mão.
            val cropSize = 120
            val centerX = bitmap.width / 2
            val centerY = bitmap.height / 2

            // Garantia de segurança para não tentar cortar fora dos limites da imagem
            val safeCropSize = minOf(cropSize, bitmap.width, bitmap.height)

            val centerBitmap = Bitmap.createBitmap(
                bitmap,
                centerX - (safeCropSize / 2),
                centerY - (safeCropSize / 2),
                safeCropSize,
                safeCropSize
            )

            val averageColor = getAverageColor(centerBitmap)
            val detectedColor = classifyColor(averageColor)

            if (detectedColor == expectedColor) {
                lastMatchTime = currentTime
                onColorMatched()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isProcessing = false
            imageProxy.close()
        }
    }

    private fun getAverageColor(bitmap: Bitmap): Int {
        var red = 0L
        var green = 0L
        var blue = 0L
        val pixelCount = bitmap.width * bitmap.height

        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                red += Color.red(pixel)
                green += Color.green(pixel)
                blue += Color.blue(pixel)
            }
        }

        return Color.rgb((red / pixelCount).toInt(), (green / pixelCount).toInt(), (blue / pixelCount).toInt())
    }

    // 2. LÓGICA DE CORES RECALIBRADA PARA O MUNDO REAL
    private fun classifyColor(colorInt: Int): DetectedColor {
        val hsv = FloatArray(3)
        Color.colorToHSV(colorInt, hsv)

        val hue = hsv[0]        // Matiz (0 a 360)
        val saturation = hsv[1] // Saturação (0.0 a 1.0)
        val value = hsv[2]      // Brilho/Luminosidade (0.0 a 1.0)

        // --- CORES NEUTRAS (Preto e Branco) ---
        // O preto impresso reflete a luz do ambiente. Toleramos um brilho de até 45% (0.45).
        if (value < 0.45f && saturation < 0.35f) {
            return DetectedColor.PRETO
        }

        // O branco na sombra pode ficar acinzentado. Exigimos alta luminosidade e baixa saturação.
        if (saturation < 0.25f && value > 0.60f) {
            return DetectedColor.BRANCO
        }

        // --- CORES VIBRANTES ---
        // Se a cor tem uma saturação razoável (não é cinza/preto/branco), olhamos para a Matiz (Hue)
        if (saturation > 0.25f) {
            return when {
                // Vermelho fica nos extremos do círculo cromático
                hue >= 345f || hue <= 20f -> DetectedColor.VERMELHO

                // Rosa/Magenta da sua foto bate exatamente nesta faixa
                hue in 290f..344f -> DetectedColor.ROSA

                // Azul padrão
                hue in 170f..260f -> DetectedColor.AZUL

                // Verde (ajustado para pegar o tom mais amarelado limão da sua foto)
                hue in 60f..160f -> DetectedColor.VERDE

                else -> DetectedColor.DESCONHECIDO
            }
        }

        return DetectedColor.DESCONHECIDO
    }
}