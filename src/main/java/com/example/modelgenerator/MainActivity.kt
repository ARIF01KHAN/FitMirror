package com.example.modelgenerator

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.ByteArrayOutputStream

class MainActivity : AppCompatActivity() {

    private var selectedBitmap: Bitmap? = null
    private lateinit var imageViewPreview: ImageView
    private lateinit var generatedImageView: ImageView
    private lateinit var progressBar: ProgressBar

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val bitmap = uriToBitmap(it)
            selectedBitmap = bitmap
            imageViewPreview.setImageBitmap(bitmap)
            generatedImageView.visibility = View.GONE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val promptEditText = findViewById<EditText>(R.id.prompt_edit_text)
        val generateButton = findViewById<Button>(R.id.generate_button)
        val resultTextView = findViewById<TextView>(R.id.result_text_view)
        val selectImageButton = findViewById<Button>(R.id.select_image_button)

        imageViewPreview = findViewById(R.id.image_preview)
        generatedImageView = findViewById(R.id.generated_image_view)
        progressBar = findViewById(R.id.progress_bar)

        selectImageButton.setOnClickListener {
            selectImageLauncher.launch("image/*")
        }

        generateButton.setOnClickListener {
            val prompt = promptEditText.text.toString().trim()
            if (prompt.isEmpty()) {
                Toast.makeText(this, "Please enter a prompt.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedBitmap == null) {
                Toast.makeText(this, "Please select an image.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            setLoading(true)
            resultTextView.text = "Generating description..."
            generatedImageView.visibility = View.GONE
            callGeminiApiForText(prompt, selectedBitmap!!, resultTextView)
        }
    }

    private fun callGeminiApiForText(prompt: String, imageBitmap: Bitmap, resultTextView: TextView) {
        val base64Image = bitmapToBase64(imageBitmap)
        val request = GeminiRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt), Part(inlineData = InlineData("image/jpeg", base64Image))))
            )
        )

        val apiKey = "abcd" //Use your api key
        val call = RetrofitClient.instance.generateContent(apiKey, request)

        call.enqueue(object : Callback<GeminiResponse?> {
            override fun onResponse(call: Call<GeminiResponse?>, response: Response<GeminiResponse?>) {
                if (response.isSuccessful && response.body() != null) {
                    val responseText = response.body()!!.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (responseText != null) {
                        resultTextView.text = "Description: $responseText"
                        Log.d("GeminiSuccess", "Text Response: $responseText")

                        resultTextView.append("\n\nGenerating image from description...")
                        callImagenApiForImage(responseText)

                    } else {
                        resultTextView.text = "No text found in response."
                        setLoading(false)
                    }
                } else {
                    handleApiError(response.code(), response.errorBody()?.string(), resultTextView)
                }
            }

            override fun onFailure(call: Call<GeminiResponse?>, t: Throwable) {
                handleNetworkFailure(t.message, resultTextView)
            }
        })
    }

    private fun callImagenApiForImage(prompt: String) {
        val request = ImagenRequest(instances = listOf(ImagenInstance(prompt = prompt)))

        val apiKey = "abcd" //use you api
        val call = RetrofitClient.instance.generateImage(apiKey, request)

        call.enqueue(object : Callback<ImagenResponse?> {
            override fun onResponse(call: Call<ImagenResponse?>, response: Response<ImagenResponse?>) {
                if (response.isSuccessful && response.body() != null) {
                    val base64ImageString = response.body()!!.predictions.firstOrNull()?.bytesBase64Encoded
                    if (base64ImageString != null) {
                        val imageBitmap = base64ToBitmap(base64ImageString)
                        generatedImageView.setImageBitmap(imageBitmap)
                        generatedImageView.visibility = View.VISIBLE
                        Log.d("ImagenSuccess", "Image generated successfully.")
                    } else {
                        findViewById<TextView>(R.id.result_text_view).append("\n\nCould not get image data from response.")
                    }
                } else {
                    handleApiError(response.code(), response.errorBody()?.string(), findViewById(R.id.result_text_view))
                }
                setLoading(false)
            }

            override fun onFailure(call: Call<ImagenResponse?>, t: Throwable) {
                handleNetworkFailure(t.message, findViewById(R.id.result_text_view))
            }
        })
    }

    private fun setLoading(isLoading: Boolean) {
        progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.generate_button).isEnabled = !isLoading
    }

    private fun handleApiError(code: Int, errorBody: String?, textView: TextView) {
        Log.e("ApiError", "API Error: $code - $errorBody")
        textView.text = "API Error: $code\nCheck Logcat for details."
        setLoading(false)
    }

    private fun handleNetworkFailure(message: String?, textView: TextView) {
        Log.e("NetworkFailure", "Network Failure: $message")
        textView.text = "Network Failure. Check your connection."
        setLoading(false)
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        return Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun base64ToBitmap(base64Str: String): Bitmap {
        val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    }

    private fun uriToBitmap(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(this.contentResolver, uri)
            ImageDecoder.decodeBitmap(source)
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(this.contentResolver, uri)
        }
    }
}