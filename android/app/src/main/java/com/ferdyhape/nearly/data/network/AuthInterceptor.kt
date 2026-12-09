package com.ferdyhape.nearly.data.network

import com.ferdyhape.nearly.data.TokenStore
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/** Adds `Authorization: Bearer <device token>` to every request once an
 * account exists; requests before then (create account, recover device)
 * are sent as-is, matching the backend's own auth rules. */
class AuthInterceptor
    @Inject
    constructor(
        private val tokenStore: TokenStore,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val token = tokenStore.deviceToken
            val request =
                if (token != null) {
                    chain
                        .request()
                        .newBuilder()
                        .addHeader("Authorization", "Bearer $token")
                        .build()
                } else {
                    chain.request()
                }
            return chain.proceed(request)
        }
    }
