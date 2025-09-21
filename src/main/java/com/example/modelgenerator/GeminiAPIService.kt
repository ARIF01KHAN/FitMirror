import com.example.modelgenerator.GeminiRequest
import com.example.modelgenerator.GeminiResponse
import com.example.modelgenerator.ImagenRequest
import com.example.modelgenerator.ImagenResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

interface GeminiApiService {

    // Your existing method for text generation
    @POST("v1beta/models/gemini-1.5-pro-latest:generateContent")
    fun generateContent(
        @Query("key") apiKey: String,
        @Body requestBody: GeminiRequest
    ): Call<GeminiResponse?>

    // ADD THIS NEW METHOD: For image generation
    @POST("v1beta/models/imagen-3.0-generate-002:predict")
    fun generateImage(
        @Query("key") apiKey: String,
        @Body requestBody: ImagenRequest
    ): Call<ImagenResponse?>
}