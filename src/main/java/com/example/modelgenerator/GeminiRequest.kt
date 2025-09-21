package com.example.modelgenerator

import com.google.gson.annotations.SerializedName

data class GeminiRequest(
    val contents: List<Content>
)

data class Content(
    val parts: List<Part>
)

data class Part(
    val text: String? = null,
    @SerializedName("inline_data")
    val inlineData: InlineData? = null
)

data class InlineData(
    @SerializedName("mime_type")
    val mimeType: String,
    val data: String
)

data class GeminiResponse(
    val candidates: List<Candidate>
)

data class Candidate(
    val content: Content
)

// For the Imagen Request
data class ImagenRequest(
    val instances: List<ImagenInstance>
)

data class ImagenInstance(
    val prompt: String
)

// For the Imagen Response
data class ImagenResponse(
    val predictions: List<ImagenPrediction>
)

data class ImagenPrediction(
    @SerializedName("bytesBase64Encoded")
    val bytesBase64Encoded: String
)