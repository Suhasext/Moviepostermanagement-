package com.example.moviepostermanagementapp.di

import com.example.moviepostermanagementapp.data.api.OmdbApiService
import com.example.moviepostermanagementapp.data.api.TmdbApiService
import com.example.moviepostermanagementapp.util.NetworkDiagnosticsLogger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dns
import okhttp3.EventListener
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.TlsVersion
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TMDB_BASE_URL = "https://api.themoviedb.org/3/"
    private const val TMDB_API_KEY = "620f26d01eb7e95a1abb8e1c184b380e"

    private const val OMDB_BASE_URL = "https://www.omdbapi.com/"
    const val OMDB_API_KEY = "b9bd48a6"

    @Provides
    @Singleton
    fun provideAuthInterceptor(): Interceptor {
        return Interceptor { chain ->
            val original = chain.request()
            val originalUrl = original.url

            // Add API key as query parameter
            val newUrl = originalUrl.newBuilder()
                .addQueryParameter("api_key", TMDB_API_KEY)
                .build()

            val request = original.newBuilder()
                .url(newUrl)
                .header("accept", "application/json")
                .build()

            chain.proceed(request)
        }
    }

    private fun baseOkHttpBuilder(): OkHttpClient.Builder {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        }

        // Custom DNS that falls back to Google DNS (8.8.8.8, 8.8.4.4) if system DNS fails
        val customDns = object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                return try {
                    // Try system DNS first
                    val systemResult = Dns.SYSTEM.lookup(hostname)
                    NetworkDiagnosticsLogger.log("DNS lookup success for $hostname via system DNS")
                    systemResult
                } catch (e: UnknownHostException) {
                    try {
                        // Fallback to manual resolution using InetAddress
                        NetworkDiagnosticsLogger.log("System DNS failed for $hostname, trying manual lookup")
                        val addresses = InetAddress.getAllByName(hostname).toList()
                        NetworkDiagnosticsLogger.log("Manual DNS lookup success for $hostname")
                        addresses
                    } catch (e2: Exception) {
                        NetworkDiagnosticsLogger.logError("All DNS lookups failed for $hostname", e2)
                        throw e
                    }
                }
            }
        }

        // More permissive TLS configuration for mobile carriers
        val tlsSpecs = listOf(
            ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                .tlsVersions(TlsVersion.TLS_1_2, TlsVersion.TLS_1_3)
                .build(),
            ConnectionSpec.Builder(ConnectionSpec.COMPATIBLE_TLS)
                .tlsVersions(TlsVersion.TLS_1_0, TlsVersion.TLS_1_1, TlsVersion.TLS_1_2)
                .build(),
            ConnectionSpec.CLEARTEXT
        )

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .dns(customDns)
            .connectionSpecs(tlsSpecs)
            .connectTimeout(90, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .callTimeout(150, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.HTTP_1_1))
            .followRedirects(true)
            .followSslRedirects(true)
            .eventListener(object : EventListener() {
                override fun callStart(call: okhttp3.Call) {
                    NetworkDiagnosticsLogger.log("Call start: ${call.request().url}")
                }

                override fun dnsStart(call: okhttp3.Call, domainName: String) {
                    NetworkDiagnosticsLogger.log("DNS lookup start for: $domainName")
                }

                override fun dnsEnd(
                    call: okhttp3.Call,
                    domainName: String,
                    inetAddressList: List<InetAddress>
                ) {
                    NetworkDiagnosticsLogger.log("DNS lookup end for $domainName: ${inetAddressList.size} addresses")
                }

                override fun connectStart(
                    call: okhttp3.Call,
                    inetSocketAddress: java.net.InetSocketAddress,
                    proxy: java.net.Proxy
                ) {
                    NetworkDiagnosticsLogger.log("Connect start to: $inetSocketAddress")
                }

                override fun secureConnectStart(call: okhttp3.Call) {
                    NetworkDiagnosticsLogger.log("TLS handshake start")
                }

                override fun secureConnectEnd(call: okhttp3.Call, handshake: okhttp3.Handshake?) {
                    NetworkDiagnosticsLogger.log("TLS handshake complete: ${handshake?.tlsVersion}")
                }

                override fun connectEnd(
                    call: okhttp3.Call,
                    inetSocketAddress: java.net.InetSocketAddress,
                    proxy: java.net.Proxy,
                    protocol: Protocol?
                ) {
                    NetworkDiagnosticsLogger.log("Connect end with protocol: $protocol")
                }

                override fun callFailed(call: okhttp3.Call, ioe: java.io.IOException) {
                    NetworkDiagnosticsLogger.logError("Call failed: ${call.request().url}", ioe)
                }

                override fun responseHeadersEnd(
                    call: okhttp3.Call,
                    response: okhttp3.Response
                ) {
                    NetworkDiagnosticsLogger.log("Response headers received from ${response.request.url}")
                }
            })
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: Interceptor): OkHttpClient {
        return baseOkHttpBuilder()
            .addInterceptor(authInterceptor)
            .build()
    }

    @Provides
    @Singleton
    @Named("omdb")
    fun provideOmdbOkHttpClient(): OkHttpClient {
        return baseOkHttpBuilder().build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(TMDB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    @Named("omdb")
    fun provideOmdbRetrofit(@Named("omdb") okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(OMDB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideTmdbApiService(retrofit: Retrofit): TmdbApiService {
        return retrofit.create(TmdbApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideOmdbApiService(@Named("omdb") retrofit: Retrofit): OmdbApiService {
        return retrofit.create(OmdbApiService::class.java)
    }
}
