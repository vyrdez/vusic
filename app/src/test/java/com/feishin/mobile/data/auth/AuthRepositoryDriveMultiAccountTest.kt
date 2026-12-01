package com.feishin.mobile.data.auth

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.data.backend.BackendClientFactory
import com.feishin.mobile.data.remote.CleartextGuardInterceptor
import com.feishin.mobile.data.remote.ProfileAuthInterceptor
import com.feishin.mobile.data.remote.ProfileTrustManager
import com.feishin.mobile.data.remote.drive.DriveAuthCoordinator
import com.feishin.mobile.data.remote.drive.DriveAuthResult
import com.feishin.mobile.data.settings.SettingsStore
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.ProfileCredentials
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import java.io.File
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AuthRepositoryDriveMultiAccountTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun newSettingsStore(scope: CoroutineScope): SettingsStore =
        SettingsStore(
            PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { File(tmp.root, "settings_${UUID.randomUUID()}.preferences_pb") },
            ),
        )

    private fun stubContext(): Context = object : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private fun testJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private data class Harness(
        val auth: AuthRepository,
        val profileStore: ProfileStore,
        val profilePrefs: InMemorySharedPreferences,
        val legacyPrefs: InMemorySharedPreferences,
        val legacyCreds: CredentialsStore,
        val backendFactory: BackendClientFactory,
        val probeRegistry: TransientProbeRegistry,
        val settings: SettingsStore,
    )

    private fun newHarness(
        scope: CoroutineScope,
        profilePrefs: InMemorySharedPreferences = InMemorySharedPreferences(),
        legacyPrefs: InMemorySharedPreferences = InMemorySharedPreferences(),
        preload: Boolean = true,
    ): Harness {
        val settings = newSettingsStore(scope)
        val legacyCreds = CredentialsStore(stubContext())
        val profileStore = ProfileStore(profilePrefs, legacyCreds, settings, legacyPrefs)
        val probeRegistry = TransientProbeRegistry()
        val cleartextGuard = CleartextGuardInterceptor(profileStore, probeRegistry, settings)
        val profileAuth = ProfileAuthInterceptor(profileStore, probeRegistry)
        val trustManager = ProfileTrustManager(profileStore, probeRegistry, settings)
        val driveAboutInterceptor = Interceptor { chain ->
            val req = chain.request()
            if (req.url.host == "www.googleapis.com" && req.url.encodedPath == "/drive/v3/about") {
                val bearer = req.header("Authorization").orEmpty()
                val (email, name) = when (bearer) {
                    "Bearer tok-user1",
                    "Bearer tok-user1-refreshed",
                    -> "user1@gmail.com" to "User One"
                    "Bearer tok-user2" -> "user2@gmail.com" to "User Two"
                    else -> "" to ""
                }
                if (email.isBlank()) {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            """{"user":{"emailAddress":"$email","displayName":"$name"}}"""
                                .toResponseBody("application/json".toMediaType()),
                        )
                        .build()
                }
            } else {
                chain.proceed(req)
            }
        }
        val baseClient = OkHttpClient.Builder()
            .sslSocketFactory(trustManager.sslContext().socketFactory, trustManager)
            .hostnameVerifier(trustManager.hostnameVerifier())
            .addInterceptor(cleartextGuard)
            .addInterceptor(profileAuth)
            .addNetworkInterceptor(profileAuth.redirectGuard())
            .addInterceptor(driveAboutInterceptor)
            .build()
        val backendFactory = BackendClientFactory(testJson(), baseClient)
        val auth = AuthRepository(
            profileStore = profileStore,
            legacyCredentials = legacyCreds,
            backendFactory = backendFactory,
            probeRegistry = probeRegistry,
            settings = settings,
            profileAuthStateStore = ProfileAuthStateStore(),
        )
        if (preload) {
            kotlinx.coroutines.runBlocking { auth.preload() }
        }
        return Harness(
            auth = auth,
            profileStore = profileStore,
            profilePrefs = profilePrefs,
            legacyPrefs = legacyPrefs,
            legacyCreds = legacyCreds,
            backendFactory = backendFactory,
            probeRegistry = probeRegistry,
            settings = settings,
        )
    }

    @Test
    fun connectingTwoDriveEmails_createsTwoDistinctProfilesInProfileStore() = runTest {
        val harness = newHarness(backgroundScope)

        val first = harness.auth.connectGoogleDrive(
            name = "Drive One",
            email = "user1@gmail.com",
            accessToken = "tok-user1",
            expiresAtEpochMs = 1_900_000_000_000L,
            rootFolderId = "folder-1",
            rootFolderName = "Music 1",
        )
        val second = harness.auth.connectGoogleDrive(
            name = "Drive Two",
            email = "user2@gmail.com",
            accessToken = "tok-user2",
            expiresAtEpochMs = 1_900_000_100_000L,
            rootFolderId = "folder-2",
            rootFolderName = "Music 2",
        )

        assertTrue(first is Result.Ok)
        assertTrue(second is Result.Ok)
        val p1 = (first as Result.Ok).value.profile
        val p2 = (second as Result.Ok).value.profile

        assertNotEquals(p1.id, p2.id)
        assertEquals(BackendClientFactory.GOOGLE_DRIVE_BASE_URL, p1.url)
        assertEquals(BackendClientFactory.GOOGLE_DRIVE_BASE_URL, p2.url)
        assertEquals(BackendType.GOOGLE_DRIVE, p1.type)
        assertEquals(BackendType.GOOGLE_DRIVE, p2.type)

        val stored = harness.profileStore.profiles.value
        assertEquals(2, stored.size)
        assertEquals(listOf(p1.id, p2.id), stored.map { it.id })
        assertEquals("user1@gmail.com", (stored[0].credentials as ProfileCredentials.GoogleDrive).accountEmail)
        assertEquals("tok-user1", (stored[0].credentials as ProfileCredentials.GoogleDrive).accessToken)
        assertEquals("user2@gmail.com", (stored[1].credentials as ProfileCredentials.GoogleDrive).accountEmail)
        assertEquals("tok-user2", (stored[1].credentials as ProfileCredentials.GoogleDrive).accessToken)
    }

    @Test
    fun reconnectingExistingDriveEmail_updatesInPlaceWithoutDuplicating() = runTest {
        val harness = newHarness(backgroundScope)

        val first = harness.auth.connectGoogleDrive(
            name = "Drive One",
            email = "user1@gmail.com",
            accessToken = "tok-user1",
            expiresAtEpochMs = 1_900_000_000_000L,
            rootFolderId = "folder-1",
            rootFolderName = "Music 1",
        ) as Result.Ok
        val second = harness.auth.connectGoogleDrive(
            name = "Drive Two",
            email = "user2@gmail.com",
            accessToken = "tok-user2",
            expiresAtEpochMs = 1_900_000_100_000L,
            rootFolderId = "folder-2",
            rootFolderName = "Music 2",
        ) as Result.Ok

        val reconnected = harness.auth.connectGoogleDrive(
            name = "Drive One Updated",
            email = "USER1@GMAIL.COM",
            accessToken = "tok-user1-refreshed",
            expiresAtEpochMs = 1_950_000_000_000L,
            rootFolderId = "folder-1-new",
            rootFolderName = "Lossless",
        ) as Result.Ok

        assertEquals(first.value.profile.id, reconnected.value.profile.id)
        assertEquals(first.value.profile.priority, reconnected.value.profile.priority)

        val stored = harness.profileStore.profiles.value
        assertEquals(2, stored.size)
        val updatedFirst = stored.first { it.id == first.value.profile.id }
        assertEquals("Drive One Updated", updatedFirst.name)
        assertEquals("folder-1-new", updatedFirst.driveRootFolderId)
        assertEquals("Lossless", updatedFirst.driveRootFolderName)
        assertEquals(
            "tok-user1-refreshed",
            (updatedFirst.credentials as ProfileCredentials.GoogleDrive).accessToken,
        )

        val untouchedSecond = stored.first { it.id == second.value.profile.id }
        assertEquals("user2@gmail.com", (untouchedSecond.credentials as ProfileCredentials.GoogleDrive).accountEmail)
        assertEquals("tok-user2", (untouchedSecond.credentials as ProfileCredentials.GoogleDrive).accessToken)
    }

    @Test
    fun reconnectingBeforeExplicitPreload_preloadsAndUpdatesInPlace() = runTest {
        val sharedProfilePrefs = InMemorySharedPreferences()
        val sharedLegacyPrefs = InMemorySharedPreferences()
        val initialHarness = newHarness(
            scope = backgroundScope,
            profilePrefs = sharedProfilePrefs,
            legacyPrefs = sharedLegacyPrefs,
            preload = true,
        )
        val initial = initialHarness.auth.connectGoogleDrive(
            name = "Drive One",
            email = "user1@gmail.com",
            accessToken = "tok-user1",
        ) as Result.Ok

        // New AuthRepository instance without calling auth.preload() first
        val coldHarness = newHarness(
            scope = backgroundScope,
            profilePrefs = sharedProfilePrefs,
            legacyPrefs = sharedLegacyPrefs,
            preload = false,
        )
        val updated = coldHarness.auth.connectGoogleDrive(
            name = "Drive One Refreshed",
            email = "user1@gmail.com",
            accessToken = "tok-user1-refreshed",
        ) as Result.Ok

        assertEquals(initial.value.profile.id, updated.value.profile.id)
        assertEquals(1, coldHarness.profileStore.profiles.value.size)
        assertEquals("Drive One Refreshed", coldHarness.profileStore.profiles.value.single().name)
    }

    @Test
    fun driveAuthCoordinator_mapsWebClientIdMissing_andApiExceptionsAccurately() = runTest {
        val authorizeCalls = AtomicInteger(0)
        var intentException: Exception? = null
        val fakeClient = Proxy.newProxyInstance(
            AuthorizationClient::class.java.classLoader,
            arrayOf(AuthorizationClient::class.java),
        ) { _, method, _ ->
            when (method.name) {
                "authorize" -> {
                    authorizeCalls.incrementAndGet()
                    throw IllegalStateException("authorize must not be called")
                }
                "getAuthorizationResultFromIntent" -> {
                    throw intentException ?: IllegalStateException("no exception configured")
                }
                else -> null
            }
        } as AuthorizationClient

        val coordinatorMissingClientId = DriveAuthCoordinator(
            appContext = stubContext(),
            authorizationClientProvider = { fakeClient },
            webClientIdProvider = { "   " },
            tokenClearer = { _, _ -> },
        )
        assertTrue(
            coordinatorMissingClientId.signInAndAuthorize(stubContext(), forceAccountPicker = true)
                is DriveAuthResult.Unavailable,
        )
        assertEquals(0, authorizeCalls.get())

        val coordinator = DriveAuthCoordinator(
            appContext = stubContext(),
            authorizationClientProvider = { fakeClient },
            webClientIdProvider = { "test-web-client" },
            tokenClearer = { _, _ -> },
        )

        assertEquals(DriveAuthResult.Cancelled, coordinator.resolveAuthorizationIntent(null))

        intentException = ApiException(Status(CommonStatusCodes.CANCELED))
        assertEquals(DriveAuthResult.Cancelled, coordinator.resolveAuthorizationIntent(Intent()))

        intentException = ApiException(Status(CommonStatusCodes.NETWORK_ERROR))
        val networkErr = coordinator.resolveAuthorizationIntent(Intent()) as DriveAuthResult.Error
        assertTrue(networkErr.message.contains("Network error", ignoreCase = true))

        intentException = ApiException(Status(CommonStatusCodes.INTERNAL_ERROR, "Error 403: access_denied"))
        val blockedErr = coordinator.resolveAuthorizationIntent(Intent()) as DriveAuthResult.Error
        assertTrue(blockedErr.message.contains("access_denied", ignoreCase = true))
        assertTrue(blockedErr.message.contains("403"))
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = linkedMapOf<String, Any?>()
        override fun getAll(): MutableMap<String, *> = synchronized(data) { data.toMutableMap() }
        override fun getString(key: String?, defValue: String?) = synchronized(data) { (data[key] as? String) ?: defValue }
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?) =
            synchronized(data) { (data[key] as? Set<String>)?.toMutableSet() ?: defValues }
        override fun getInt(key: String?, defValue: Int) = synchronized(data) { (data[key] as? Int) ?: defValue }
        override fun getLong(key: String?, defValue: Long) = synchronized(data) { (data[key] as? Long) ?: defValue }
        override fun getFloat(key: String?, defValue: Float) = synchronized(data) { (data[key] as? Float) ?: defValue }
        override fun getBoolean(key: String?, defValue: Boolean) = synchronized(data) { (data[key] as? Boolean) ?: defValue }
        override fun contains(key: String?) = synchronized(data) { data.containsKey(key) }
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val updates = linkedMapOf<String, Any?>()
            private val removals = linkedSetOf<String>()
            private var clearAll = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) updates[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) =
                apply { if (key != null) updates[key] = values?.toSet() }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) updates[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) updates[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) updates[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) updates[key] = value }
            override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
            override fun clear() = apply { clearAll = true }
            override fun commit(): Boolean {
                synchronized(data) {
                    if (clearAll) data.clear()
                    removals.forEach { data.remove(it) }
                    updates.forEach { (k, v) -> if (v == null) data.remove(k) else data[k] = v }
                }
                return true
            }
            override fun apply() {
                commit()
            }
        }
    }
}
