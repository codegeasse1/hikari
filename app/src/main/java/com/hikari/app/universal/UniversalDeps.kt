package com.hikari.app.universal

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hikari.app.HikariApp
import kotlinx.serialization.json.Json
import okhttp3.Dispatcher
import okhttp3.JavaNetCookieJar
import okhttp3.OkHttpClient
import java.net.CookieManager
import java.net.CookiePolicy
import java.util.concurrent.TimeUnit

/** Manual wiring for the universal scraper stack (no DI framework here). The
 *  client mirrors the upstream shape: shared dispatcher caps, the
 *  disguised-HLS interceptor, redirect following and long timeouts. */
object UniversalDeps {

    val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 128
                    maxRequestsPerHost = 12
                }
            )
            .cookieJar(JavaNetCookieJar(CookieManager(null, CookiePolicy.ACCEPT_ALL)))
            .addInterceptor(DisguisedHlsMediaInterceptor())
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val webViewSniffer: UniversalWebViewSniffer by lazy {
        UniversalWebViewSniffer(HikariApp.instance)
    }

    val engine: UniversalHtmlHeuristicEngine by lazy {
        UniversalHtmlHeuristicEngine(okHttpClient, json, webViewSniffer)
    }

    val sitePlaybackExtractor: UniversalSitePlaybackExtractor by lazy {
        UniversalSitePlaybackExtractor(okHttpClient, json, webViewSniffer)
    }

    val streamResolver: UniversalEpisodeStreamResolver by lazy {
        UniversalEpisodeStreamResolver(okHttpClient, json, webViewSniffer, engine, sitePlaybackExtractor)
    }

    val domainResolver: UniversalDomainResolver by lazy {
        UniversalDomainResolver(okHttpClient)
    }

    @Volatile
    private var repositoryInstance: UniversalScraperRepository? = null

    fun repository(context: Context): UniversalScraperRepository {
        repositoryInstance?.let { return it }
        return synchronized(this) {
            repositoryInstance ?: UniversalScraperRepository(
                store = UniversalScraperStore(context.applicationContext),
                engine = engine,
                streamResolver = streamResolver,
                domainResolver = domainResolver
            ).also { repositoryInstance = it }
        }
    }

    fun viewModelFactory(repository: UniversalScraperRepository): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(UniversalScraperViewModel::class.java)) {
                    "Unknown ViewModel class: " + modelClass.name
                }
                return UniversalScraperViewModel(repository) as T
            }
        }
}
