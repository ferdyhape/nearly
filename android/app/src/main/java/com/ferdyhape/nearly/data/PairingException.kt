package com.ferdyhape.nearly.data

/** Maps the backend's Pairing & Account HTTP status codes (see
 * docs/architecture/01-architecture-overview.md §4) to a message a screen
 * can show directly. */
sealed class PairingException(
    message: String,
) : Exception(message) {
    data object InvalidOrUsedCode : PairingException("That code is invalid, expired, or already used.")

    data object AlreadyPaired : PairingException("One of you is already paired.")

    data object Unauthorized : PairingException("This device is no longer recognized.")

    data class Unknown(
        val httpStatus: Int,
    ) : PairingException("Something went wrong (HTTP $httpStatus).")

    companion object {
        private const val HTTP_BAD_REQUEST = 400
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_CONFLICT = 409

        fun from(httpStatus: Int): PairingException =
            when (httpStatus) {
                HTTP_BAD_REQUEST -> InvalidOrUsedCode
                HTTP_UNAUTHORIZED -> Unauthorized
                HTTP_CONFLICT -> AlreadyPaired
                else -> Unknown(httpStatus)
            }
    }
}
