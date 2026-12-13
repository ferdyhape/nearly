package com.ferdyhape.nearly.data.location

import com.ferdyhape.nearly.data.network.AccountResponse
import com.ferdyhape.nearly.data.network.AuthRequest
import com.ferdyhape.nearly.data.network.CreateLinkCodeResponse
import com.ferdyhape.nearly.data.network.GoogleRequest
import com.ferdyhape.nearly.data.network.NearlyApi
import com.ferdyhape.nearly.data.network.PairResponse
import com.ferdyhape.nearly.data.network.PartnerPointResponse
import com.ferdyhape.nearly.data.network.PostLocationsRequest
import com.ferdyhape.nearly.data.network.RedeemLinkCodeRequest
import com.ferdyhape.nearly.data.network.TokenResponse
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.time.Instant

class LocationRepositoryTest {
    private val source = FakeSource(Fix(LAT, LNG, ACCURACY, TIME))
    private val dao = FakeDao()
    private val api = FakeApi()
    private val repository = LocationRepository(FakeBattery, FakeLastUsed, source, dao, api)

    private object FakeLastUsed : LastUsedSource {
        override fun lastUsedMillis(): Long? = LAST_USED
    }

    @Test
    fun `a sent point carries when the phone was last used`() =
        runBlocking {
            repository.collectAndSend()
            assertEquals(
                Instant.ofEpochMilli(LAST_USED).toString(),
                api.sent
                    .single()
                    .points
                    .single()
                    .lastUsedAt,
            )
        }

    @Test
    fun `a sent point leaves the queue`() =
        runBlocking {
            assertEquals(SyncResult.Done, repository.collectAndSend())
            assertEquals(
                1,
                api.sent
                    .single()
                    .points.size,
            )
            assertTrue(dao.points.isEmpty())
        }

    @Test
    fun `an offline run keeps the point and the next run sends it with the new one`() =
        runBlocking {
            api.offline = true
            assertEquals(SyncResult.RetryLater, repository.collectAndSend())
            assertEquals(1, dao.points.size)

            api.offline = false
            source.fix = Fix(LAT, LNG, ACCURACY, TIME + 1)
            assertEquals(SyncResult.Done, repository.collectAndSend())
            assertEquals(
                listOf(TIME, TIME + 1),
                api.sent
                    .single()
                    .points
                    .map { Instant.parse(it.recordedAt).toEpochMilli() },
            )
            assertTrue(dao.points.isEmpty())
        }

    @Test
    fun `not paired or signed out keeps the point`() =
        runBlocking {
            for (code in listOf(CONFLICT, UNAUTHORIZED, SERVER_ERROR)) {
                api.code = code
                assertEquals(SyncResult.RetryLater, repository.collectAndSend())
            }
            assertEquals(3, dao.points.size)
        }

    @Test
    fun `a rejected batch is dropped`() =
        runBlocking {
            api.code = BAD_REQUEST
            assertEquals(SyncResult.Done, repository.collectAndSend())
            assertTrue(dao.points.isEmpty())
        }

    @Test
    fun `no position still flushes what is queued`() =
        runBlocking {
            api.offline = true
            repository.collectAndSend()
            api.offline = false
            source.fix = null
            assertEquals(SyncResult.Done, repository.collectAndSend())
            assertEquals(1, api.sent.size)
            assertTrue(dao.points.isEmpty())
        }

    @Test
    fun `clearing the queue drops unsent points`() =
        runBlocking {
            api.offline = true
            repository.collectAndSend()
            repository.clearQueue()
            assertTrue(dao.points.isEmpty())
        }

    private companion object {
        const val LAT = -6.2
        const val LNG = 106.8
        const val ACCURACY = 10f
        const val TIME = 1_000_000L
        const val LAST_USED = 900_000L
        const val BAD_REQUEST = 400
        const val UNAUTHORIZED = 401
        const val CONFLICT = 409
        const val SERVER_ERROR = 500
    }
}

private object FakeBattery : BatteryReader {
    override fun percent() = 80
}

private class FakeSource(
    var fix: Fix?,
) : LocationSource {
    override suspend fun currentFix(precise: Boolean) = fix

    override fun lastKnownFix() = fix
}

private class FakeDao : PendingPointDao {
    val points = mutableListOf<PendingPoint>()
    private var nextId = 1L

    override suspend fun insert(point: PendingPoint) {
        points += point.copy(id = nextId++)
    }

    override suspend fun oldest(limit: Int) = points.sortedBy { it.recordedAtMillis }.take(limit)

    override suspend fun delete(ids: List<Long>) {
        points.removeAll { it.id in ids }
    }

    override suspend fun clear() = points.clear()
}

private class FakeApi : NearlyApi {
    val sent = mutableListOf<PostLocationsRequest>()
    var offline = false
    var code = 204

    override suspend fun postLocations(request: PostLocationsRequest): Response<Unit> {
        if (offline) throw IOException("offline")
        sent += request
        return if (code in 200..299) Response.success(Unit) else Response.error(code, "".toResponseBody())
    }

    override suspend fun register(request: AuthRequest): Response<Unit> = error("unused")

    override suspend fun verifyRegister(request: AuthRequest): Response<TokenResponse> = error("unused")

    override suspend fun login(request: AuthRequest): Response<TokenResponse> = error("unused")

    override suspend fun googleSignIn(request: GoogleRequest): Response<TokenResponse> = error("unused")

    override suspend fun forgotPassword(request: AuthRequest): Response<Unit> = error("unused")

    override suspend fun resetPassword(request: AuthRequest): Response<TokenResponse> = error("unused")

    override suspend fun logout(): Response<Unit> = error("unused")

    override suspend fun getAccount(): Response<AccountResponse> = error("unused")

    override suspend fun createLinkCode(): CreateLinkCodeResponse = error("unused")

    override suspend fun redeemLinkCode(request: RedeemLinkCodeRequest): Response<Unit> = error("unused")

    override suspend fun getPair(): Response<PairResponse> = error("unused")

    override suspend fun unlink(): Response<Unit> = error("unused")



    override suspend fun getPartnerLocation(): Response<PartnerPointResponse> = error("unused")
}
