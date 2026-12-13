package com.ferdyhape.nearly.data

/** What the sign-in endpoints answered, as the screen needs to tell the user (Decision #62). */
sealed class AuthException(
    message: String,
) : Exception(message) {
    /** 400: bad email, short password, or a code that is wrong, expired, or used up. */
    data object Rejected : AuthException("The request was rejected.")

    /** 401: wrong email or password. */
    data object BadCredentials : AuthException("Wrong email or password.")

    /** 409: the email already has an account. */
    data object EmailTaken : AuthException("That email already has an account.")

    /** 429: a code was asked for too soon after the last one. */
    data object TooSoon : AuthException("Wait a minute before asking again.")

    /** 503: this sign-in method is not set up on the server. */
    data object Unavailable : AuthException("This sign-in method is not available.")

    data class Unknown(
        val httpStatus: Int,
    ) : AuthException("Something went wrong (HTTP $httpStatus).")

    companion object {
        private const val HTTP_BAD_REQUEST = 400
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_CONFLICT = 409
        private const val HTTP_TOO_MANY = 429
        private const val HTTP_UNAVAILABLE = 503

        fun from(httpStatus: Int): AuthException =
            when (httpStatus) {
                HTTP_BAD_REQUEST -> Rejected
                HTTP_UNAUTHORIZED -> BadCredentials
                HTTP_CONFLICT -> EmailTaken
                HTTP_TOO_MANY -> TooSoon
                HTTP_UNAVAILABLE -> Unavailable
                else -> Unknown(httpStatus)
            }
    }
}
