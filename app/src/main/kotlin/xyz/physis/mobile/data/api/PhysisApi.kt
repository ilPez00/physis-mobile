package xyz.physis.mobile.data.api

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.logging.HttpLoggingInterceptor
import xyz.physis.mobile.model.*
import xyz.physis.mobile.core.security.KeystoreHelper
import java.util.concurrent.TimeUnit

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "physis_settings")

object PrefKeys {
    val ENDPOINT     = stringPreferencesKey("endpoint")
    val TOKEN        = stringPreferencesKey("token")
    val LLM_ENDPOINT = stringPreferencesKey("llm_endpoint")
    val LLM_KEY      = stringPreferencesKey("llm_key")
    val LLM_MODEL    = stringPreferencesKey("llm_model")
    val PROFILE      = stringPreferencesKey("profile")
    val ONBOARDED    = booleanPreferencesKey("onboarded")
    val ENDPOINTS    = stringPreferencesKey("endpoints")
}

class PhysisPreferences(private val context: Context) {
    val endpointFlow: Flow<String> = context.dataStore.data
        .map { it[PrefKeys.ENDPOINT] ?: "" }
    val tokenFlow: Flow<String> = context.dataStore.data
        .map { KeystoreHelper.decrypt(it[PrefKeys.TOKEN] ?: "") }
    val llmEndpointFlow: Flow<String> = context.dataStore.data
        .map { it[PrefKeys.LLM_ENDPOINT] ?: "" }
    val llmKeyFlow: Flow<String> = context.dataStore.data
        .map { KeystoreHelper.decrypt(it[PrefKeys.LLM_KEY] ?: "") }
    val llmModelFlow: Flow<String> = context.dataStore.data
        .map { it[PrefKeys.LLM_MODEL] ?: "gpt-4o-mini" }
    val profileFlow: Flow<String> = context.dataStore.data.map { it[PrefKeys.PROFILE] ?: "SIMPLE" }
    val onboardedFlow: Flow<Boolean> = context.dataStore.data.map { it[PrefKeys.ONBOARDED] ?: false }
    val endpointsFlow: Flow<String> = context.dataStore.data.map { it[PrefKeys.ENDPOINTS] ?: "[]" }

    suspend fun setEndpoint(v: String) = context.dataStore.edit { it[PrefKeys.ENDPOINT] = v }
    suspend fun setToken(v: String)    = context.dataStore.edit { it[PrefKeys.TOKEN] = KeystoreHelper.encrypt(v) }
    suspend fun setLlmEndpoint(v: String) = context.dataStore.edit { it[PrefKeys.LLM_ENDPOINT] = v }
    suspend fun setLlmKey(v: String)   = context.dataStore.edit { it[PrefKeys.LLM_KEY] = KeystoreHelper.encrypt(v) }
    suspend fun setLlmModel(v: String) = context.dataStore.edit { it[PrefKeys.LLM_MODEL] = v }
    suspend fun setProfile(v: String) = context.dataStore.edit { it[PrefKeys.PROFILE] = v }
    suspend fun setOnboarded(v: Boolean) = context.dataStore.edit { it[PrefKeys.ONBOARDED] = v }
    suspend fun setEndpoints(v: String) = context.dataStore.edit { it[PrefKeys.ENDPOINTS] = v }

    suspend fun snapshot(): PhysisSnapshot {
        return PhysisSnapshot(
            endpoint    = endpointFlow.first(),
            token       = tokenFlow.first(),
            llmEndpoint = llmEndpointFlow.first(),
            llmKey      = llmKeyFlow.first(),
            llmModel    = llmModelFlow.first()
        )
    }
}

data class PhysisSnapshot(
    val endpoint: String,
    val token: String,
    val llmEndpoint: String,
    val llmKey: String,
    val llmModel: String
)

class PhysisClient(private val context: Context) {
    private val prefs = PhysisPreferences(context)
    private val gson  = Gson()
    private val JSON  = "application/json".toMediaType()

    private fun client(token: String): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder().apply {
                    if (token.isNotBlank()) addHeader("Authorization", "Bearer $token")
                    addHeader("User-Agent", "PhysisMobile/0.1")
                }.build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .build()
    }

    private suspend fun conf(): PhysisSnapshot = prefs.snapshot()

    private inline fun <reified T> parse(json: String): T? = try {
        gson.fromJson<T>(json, object : TypeToken<T>() {}.type)
    } catch (_: Exception) { null }

    suspend fun health(): Result<PhysisHealth> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val req = Request.Builder().url("${c.endpoint}/health").get().build()
        val resp = client(c.token).newCall(req).execute()
        val body = resp.body?.string() ?: "{}"
        parse<PhysisHealth>(body) ?: PhysisHealth(status = if (resp.isSuccessful) "ok" else "error")
    }

    suspend fun machines(): Result<List<MachineEntry>> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val req = Request.Builder().url("${c.endpoint}/api/v1/machines").get().build()
        val resp = client(c.token).newCall(req).execute()
        val body = resp.body?.string() ?: "[]"
        // try array first, then wrapped
        try { parse<List<MachineEntry>>(body) ?: emptyList() }
        catch (_: Exception) {
            parse<MachinesResponse>(body)?.machines ?: emptyList()
        }
    }

    suspend fun observeRemote(content: String, kind: String = "fact"): Result<ObserveResponse> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val body = gson.toJson(ObserveRequest(content = content, kind = kind)).toRequestBody(JSON)
        val req = Request.Builder().url("${c.endpoint}/api/v1/observe").post(body).build()
        val resp = client(c.token).newCall(req).execute()
        parse<ObserveResponse>(resp.body?.string() ?: "{}") ?: ObserveResponse()
    }

    suspend fun coherenceNodesAll(): Result<List<CoherenceNode>> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val req = Request.Builder().url("${c.endpoint}/api/v1/coherence/nodes/all").get().build()
        val resp = client(c.token).newCall(req).execute()
        val body = resp.body?.string() ?: "{}"
        parse<CoherenceNodesResponse>(body)?.nodes ?: emptyList()
    }

    suspend fun coherenceSearch(query: String): Result<List<CoherenceNode>> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val url = "${c.endpoint}/api/v1/coherence/nodes?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
        val req = Request.Builder().url(url).get().build()
        val resp = client(c.token).newCall(req).execute()
        val body = resp.body?.string() ?: "{}"
        parse<CoherenceNodesResponse>(body)?.nodes ?: emptyList()
    }

    suspend fun chat(messages: List<ChatMessage>, model: String? = null): Result<String> = runCatching {
        val c = conf()
        // Try physis endpoint first, fall back to direct LLM endpoint
        val (endpoint, token) = when {
            c.endpoint.isNotBlank() -> "${c.endpoint}/api/v1/chat" to c.token
            c.llmEndpoint.isNotBlank() -> "${c.llmEndpoint}/chat/completions" to c.llmKey
            else -> throw Exception("No inference endpoint configured")
        }
        val body = gson.toJson(ChatRequest(
            messages = messages,
            model = model ?: c.llmModel
        )).toRequestBody(JSON)
        val req = Request.Builder().url(endpoint).post(body).build()
        val resp = client(token).newCall(req).execute()
        val respBody = resp.body?.string() ?: "{}"
        // Handle both physis flat response and OpenAI format
        val flat = parse<ChatResponse>(respBody)
        flat?.content
            ?: flat?.choices?.firstOrNull()?.message?.content
            ?: throw Exception("Empty response from inference endpoint")
    }

    suspend fun providers(): Result<List<ProviderEntry>> = runCatching {
        val c = conf()
        if (c.endpoint.isBlank()) throw Exception("No endpoint configured")
        val req = Request.Builder().url("${c.endpoint}/api/v1/providers").get().build()
        val resp = client(c.token).newCall(req).execute()
        parse<ProvidersResponse>(resp.body?.string() ?: "{}")?.providers ?: emptyList()
    }
}
