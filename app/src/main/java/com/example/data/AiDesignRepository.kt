package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiDesignRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiDesignIdea(
    val title: String,
    val categoryTag: String,
    val style: String,
    val materialNote: String,
    val dimensionsHint: String,
    val finishColor: String,
    val whyTrending: String,
    val localVisualKey: String,
    val aspectHeightRatio: Float
)

class AiDesignRepository {

    private val designListSchema = Schema.obj(
        properties = mapOf(
            "designs" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short attractive Indian furniture model title"),
                        "categoryTag" to Schema.string(description = "Category such as Almirah, Sofa, Bed, L Shape Sofa, Dining Table, Dressing Table, Wardrobe, Office Chair, Study Table"),
                        "style" to Schema.string(description = "Design style e.g. Modern Indian, Rajasthani Heritage, Minimalist, Contemporary"),
                        "materialNote" to Schema.string(description = "Typical construction material note (no invented prices)"),
                        "dimensionsHint" to Schema.string(description = "Typical standard size hint or empty if varies"),
                        "finishColor" to Schema.string(description = "Suggested popular wood/metal finish or color"),
                        "whyTrending" to Schema.string(description = "1 concise sentence explaining why Indian buyers love this design")
                    ),
                    optionalProperties = listOf("dimensionsHint")
                ),
                description = "4 to 6 fresh furniture design ideas matching the user request"
            )
        )
    )

    private fun designConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = designListSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDesignModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = designConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDesignModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = designConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.PORTRAIT_3x4)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /** Discovers structured furniture design inspiration using Firebase AI Logic streaming JSON. */
    suspend fun discoverDesigns(query: String, category: String): List<AiDesignIdea> {
        val prompt = buildString {
            append("You are an interior furniture design curator for an Indian furniture showroom in Rajasthan. ")
            append("Suggest 4 to 6 trending, practical furniture design inspirations for: ")
            append(if (query.isNotBlank()) "\"$query\"" else "popular $category")
            append(" (category focus: $category). ")
            append("Keep descriptions concise and authentic to Indian homes. Do NOT invent prices, stock counts, or brand trademarks.")
        }

        val rawJson = runWithFallback(primaryDesignModel, fallbackDesignModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty design response.")

        val obj = JSONObject(rawJson)
        val arr = obj.getJSONArray("designs")
        val results = mutableListOf<AiDesignIdea>()
        for (i in 0 until arr.length()) {
            val d = arr.getJSONObject(i)
            val cat = d.optString("categoryTag", category)
            val key = mapCategoryToVisualKey(cat)
            results.add(
                AiDesignIdea(
                    title = d.getString("title"),
                    categoryTag = cat,
                    style = d.optString("style", "Modern Indian"),
                    materialNote = d.optString("materialNote"),
                    dimensionsHint = d.optString("dimensionsHint"),
                    finishColor = d.optString("finishColor"),
                    whyTrending = d.optString("whyTrending"),
                    localVisualKey = key,
                    aspectHeightRatio = if (i % 2 == 0) 1.25f else 0.98f
                )
            )
        }
        return results
    }

    /** Generates a real photorealistic furniture concept image using Gemini Nano Banana 2.1. */
    suspend fun generateConceptImage(title: String, style: String, material: String): Bitmap {
        val prompt = "Editorial showroom furniture photograph of $title, $style style, crafted with $material, standing against a warm cream limewash wall with soft golden sunlight and subtle forest green decor accent, photorealistic, high craftsmanship, no text, no watermarks"
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageGenModel.generateContent(prompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
        }
        return bitmap ?: throw IllegalStateException("No image was returned by the model.")
    }

    private fun mapCategoryToVisualKey(cat: String): String {
        val lc = cat.lowercase()
        return when {
            "almirah" in lc || "wardrobe" in lc || "steel" in lc || "box" in lc || "baksha" in lc -> "res:img_cat_almirah"
            "sofa" in lc || "tv" in lc || "centre" in lc -> "res:img_cat_sofa"
            "bed" in lc || "mattress" in lc || "dressing" in lc -> "res:img_cat_bed"
            else -> "res:img_hero_showroom"
        }
    }
}
