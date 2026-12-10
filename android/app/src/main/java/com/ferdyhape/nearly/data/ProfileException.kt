package com.ferdyhape.nearly.data

/** What went wrong with a profile change; the screen maps each to a translated message. */
sealed class ProfileException(
    message: String,
) : Exception(message) {
    data object InvalidName : ProfileException("The name must be 1 to 30 characters.")

    data object InvalidPhoto : ProfileException("That photo can't be used.")

    data object Unauthorized : ProfileException("This device is no longer recognized.")

    data class Unknown(
        val httpStatus: Int,
    ) : ProfileException("Something went wrong (HTTP $httpStatus).")

    companion object {
        private const val HTTP_BAD_REQUEST = 400
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_TOO_LARGE = 413

        fun from(
            httpStatus: Int,
            forPhoto: Boolean,
        ): ProfileException =
            when (httpStatus) {
                HTTP_BAD_REQUEST -> if (forPhoto) InvalidPhoto else InvalidName
                HTTP_TOO_LARGE -> InvalidPhoto
                HTTP_UNAUTHORIZED -> Unauthorized
                else -> Unknown(httpStatus)
            }
    }
}
