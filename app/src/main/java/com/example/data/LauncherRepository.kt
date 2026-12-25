package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LauncherRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun settingsDoc(uid: String) =
        db.collection("users").document(uid).collection("settings").document(GLOBAL_SETTINGS_ID)

    private fun profilesCol(uid: String) =
        db.collection("users").document(uid).collection("profiles")

    fun observeSettings(userId: String): Flow<LauncherSettings?> = flow {
        val path = "users/$userId/settings/$GLOBAL_SETTINGS_ID"
        emitAll(
            settingsDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            LauncherSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeProfiles(userId: String): Flow<List<UserProfile>> = flow {
        val path = "users/$userId/profiles"
        emitAll(
            profilesCol(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureInitialData(userId: String, displayName: String?): Result<Unit> {
        val basePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val existingSettings = settingsDoc(uid).get().await()
            val existingProfiles = profilesCol(uid).get().await()

            if (existingProfiles.isEmpty) {
                val primaryName = displayName?.trim()?.take(40)?.ifBlank { "Living Room" } ?: "Living Room"
                val adultRef = profilesCol(uid).document("primary")
                adultRef.set(
                    buildProfileCreateMap(
                        uid = uid,
                        name = primaryName,
                        avatarColor = "#F59E0B",
                        avatarIcon = "tv",
                        profileType = ProfileType.ADULT.name,
                        themeId = "OBSIDIAN",
                        wallpaperId = WallpaperPreset.AURORA.id,
                        gridColumns = 4L,
                        cardDensity = CardDensity.STANDARD.name,
                        tileStyle = TileStyle.BANNER.name,
                        maxRating = ContentRating.TVMA.name,
                        dailyLimitMinutes = 240L
                    )
                ).await()

                val kidsRef = profilesCol(uid).document("kids")
                kidsRef.set(
                    buildProfileCreateMap(
                        uid = uid,
                        name = "Kids",
                        avatarColor = "#34D399",
                        avatarIcon = "star",
                        profileType = ProfileType.KIDS.name,
                        themeId = "EMERALD",
                        wallpaperId = WallpaperPreset.NATURE.id,
                        gridColumns = 3L,
                        cardDensity = CardDensity.CINEMA.name,
                        tileStyle = TileStyle.ROUNDED.name,
                        maxRating = ContentRating.PG.name,
                        dailyLimitMinutes = 90L
                    )
                ).await()
            }

            if (!existingSettings.exists()) {
                val defaultProfileId = if (existingProfiles.isEmpty) {
                    "primary"
                } else {
                    existingProfiles.documents.firstOrNull()?.id ?: "primary"
                }
                settingsDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "activeProfileId" to defaultProfileId,
                        "parentalEnabled" to false,
                        "parentalPinHash" to "",
                        "parentalPinSalt" to "",
                        "defaultClock24h" to false,
                        "screensaverMinutes" to 15L,
                        "quickSwitcherEnabled" to true,
                        "ambientEffects" to true,
                        "familyNote" to "Movie night at 8 PM — grab popcorn!",
                        "weatherCity" to "London",
                        "weatherCountry" to "UK",
                        "tempUnitC" to true,
                        "prayerMethod" to 2L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!existingSettings.contains("weatherCity")) {
                settingsDoc(uid).update(
                    mapOf(
                        "weatherCity" to "London",
                        "weatherCountry" to "UK",
                        "tempUnitC" to true,
                        "prayerMethod" to 2L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val activeId = existingSettings.getString("activeProfileId")
                val activeDoc = existingProfiles.documents.firstOrNull { it.id == activeId }
                    ?: existingProfiles.documents.firstOrNull()
                if (activeDoc != null) {
                    val currentWidgets = (activeDoc.get("enabledWidgets") as? List<*>)
                        ?.filterIsInstance<String>()
                        .orEmpty()
                    val merged = (listOf(WidgetId.WEATHER.name, WidgetId.PRAYER.name) + currentWidgets)
                        .distinct()
                        .take(8)
                    if (merged != currentWidgets) {
                        profilesCol(uid).document(activeDoc.id).update(
                            mapOf(
                                "enabledWidgets" to merged,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(updates: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("User must be signed in before updating settings.")
        )
        val docPath = "users/$uid/settings/$GLOBAL_SETTINGS_ID"
        return try {
            require(uid == requireUserId()) { "Signed-in user mismatch" }
            val allowed = setOf(
                "activeProfileId", "parentalEnabled", "parentalPinHash", "parentalPinSalt",
                "defaultClock24h", "screensaverMinutes", "quickSwitcherEnabled",
                "ambientEffects", "familyNote",
                "weatherCity", "weatherCountry", "tempUnitC", "prayerMethod"
            )
            val payload = updates.filterKeys { it in allowed }.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            settingsDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createProfile(
        name: String,
        avatarColor: String,
        avatarIcon: String,
        profileType: ProfileType,
        themeId: String,
        wallpaperId: String,
        gridColumns: Int,
        maxRating: ContentRating,
        dailyLimitMinutes: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("User must be signed in before creating a profile.")
        )
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.length > 40) {
            return Result.failure(IllegalArgumentException("Profile name must be 1 to 40 characters."))
        }
        val docRef = profilesCol(uid).document()
        return try {
            require(uid == requireUserId()) { "Signed-in user mismatch" }
            docRef.set(
                buildProfileCreateMap(
                    uid = uid,
                    name = trimmed,
                    avatarColor = avatarColor,
                    avatarIcon = avatarIcon,
                    profileType = profileType.name,
                    themeId = themeId,
                    wallpaperId = wallpaperId,
                    gridColumns = gridColumns.coerceIn(3, 6).toLong(),
                    cardDensity = if (profileType == ProfileType.KIDS) CardDensity.CINEMA.name else CardDensity.STANDARD.name,
                    tileStyle = if (profileType == ProfileType.KIDS) TileStyle.ROUNDED.name else TileStyle.BANNER.name,
                    maxRating = maxRating.name,
                    dailyLimitMinutes = dailyLimitMinutes.coerceIn(15, 720).toLong()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(profileId: String, updates: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("User must be signed in before updating a profile.")
        )
        val docPath = "users/$uid/profiles/$profileId"
        return try {
            require(uid == requireUserId()) { "Signed-in user mismatch" }
            require(profileId.isNotBlank()) { "Profile ID cannot be blank" }
            val allowed = setOf(
                "name", "avatarColor", "avatarIcon", "profileType",
                "themeId", "wallpaperId", "gridColumns", "cardDensity", "tileStyle",
                "maxRating", "dailyLimitMinutes", "showLabels", "showContinueWatching",
                "showWidgets", "pinnedApps", "blockedApps", "recentApps",
                "enabledWidgets"
            )
            val payload = updates.filterKeys { it in allowed }.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            profilesCol(uid).document(profileId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(profileId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("User must be signed in before deleting a profile.")
        )
        val docPath = "users/$uid/profiles/$profileId"
        return try {
            require(uid == requireUserId()) { "Signed-in user mismatch" }
            require(profileId.isNotBlank()) { "Profile ID cannot be blank" }
            profilesCol(uid).document(profileId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildProfileCreateMap(
        uid: String,
        name: String,
        avatarColor: String,
        avatarIcon: String,
        profileType: String,
        themeId: String,
        wallpaperId: String,
        gridColumns: Long,
        cardDensity: String,
        tileStyle: String,
        maxRating: String,
        dailyLimitMinutes: Long
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().take(40).ifBlank { "Profile" },
        "avatarColor" to avatarColor,
        "avatarIcon" to avatarIcon,
        "profileType" to profileType,
        "themeId" to themeId,
        "wallpaperId" to wallpaperId,
        "gridColumns" to gridColumns.coerceIn(3L, 6L),
        "cardDensity" to cardDensity,
        "tileStyle" to tileStyle,
        "maxRating" to maxRating,
        "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(15L, 720L),
        "showLabels" to true,
        "showContinueWatching" to true,
        "showWidgets" to true,
        "pinnedApps" to emptyList<String>(),
        "blockedApps" to emptyList<String>(),
        "recentApps" to emptyList<String>(),
        "enabledWidgets" to WidgetId.defaultIds,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val GLOBAL_SETTINGS_ID = "global"
    }
}
