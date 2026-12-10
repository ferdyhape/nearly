package com.ferdyhape.nearly.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoGeometryTest {
    @Test
    fun landscapePhotoIsScaledToShortSideAndCentreCropped() {
        val g = photoGeometry(4000, 3000)
        assertEquals(PhotoGeometry(341, PHOTO_SIDE_PX, 42, 0, PHOTO_SIDE_PX), g)
    }

    @Test
    fun portraitPhotoIsCroppedVertically() {
        val g = photoGeometry(1000, 2000)
        assertEquals(PhotoGeometry(PHOTO_SIDE_PX, 512, 0, 128, PHOTO_SIDE_PX), g)
    }

    @Test
    fun smallPhotoIsNeverScaledUp() {
        val g = photoGeometry(100, 80)
        assertEquals(PhotoGeometry(100, 80, 10, 0, 80), g)
    }
}
