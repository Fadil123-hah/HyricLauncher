package id.dilzx.cero.data

import id.dilzx.cero.core.ConfigManager
import id.dilzx.cero.core.SecurityGuard
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {
    private val ceroHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val orig = chain.request()
                val ts = System.currentTimeMillis()
                val path = orig.url.encodedPath
                val sig = SecurityGuard.signRequest(orig.method, path, ts)
                val builder = orig.newBuilder()
                    .header("X-Cero-Timestamp", ts.toString())
                    .header("X-Cero-Signature", sig)
                    .header("X-Cero-Device", SecurityGuard.deviceId)
                val token = SecurityGuard.authToken
                if (token.isNotBlank()) {
                    builder.header("Authorization", "Bearer $token")
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    private val amDilzxHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    val cero: CeroApiService by lazy {
        Retrofit.Builder()
            .baseUrl("${ConfigManager.baseUrl}/")
            .client(ceroHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CeroApiService::class.java)
    }

    val amDilzx: AmDilzxApiService by lazy {
        Retrofit.Builder()
            .baseUrl("${ConfigManager.amDilzxBaseUrl}/")
            .client(amDilzxHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AmDilzxApiService::class.java)
    }
}
