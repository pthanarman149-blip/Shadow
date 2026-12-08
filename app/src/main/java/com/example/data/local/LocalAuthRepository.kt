package com.example.data.local

import android.content.Context
import android.util.Base64
import android.util.Patterns
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.localAuthDataStore by preferencesDataStore(name = "ultron_local_accounts")

data class LocalAccount(
    val username: String,
    val email: String,
    val createdAt: Long
)

sealed interface LocalAuthSession {
    data object Loading : LocalAuthSession
    data class SignedOut(val hasExistingAccounts: Boolean) : LocalAuthSession
    data class SignedIn(val account: LocalAccount) : LocalAuthSession
}

class LocalAuthRepository(private val context: Context) {

    private object Keys {
        val ACCOUNTS_JSON = stringPreferencesKey("accounts_json")
        val ACTIVE_USERNAME = stringPreferencesKey("active_username")
    }

    private data class StoredAccountRecord(
        val username: String,
        val email: String,
        val passwordHash: String,
        val salt: String,
        val algorithm: String,
        val iterations: Int,
        val createdAt: Long
    ) {
        fun toPublic(): LocalAccount = LocalAccount(
            username = username,
            email = email,
            createdAt = createdAt
        )
    }

    private companion object {
        const val ALG_SHA256 = "PBKDF2WithHmacSHA256"
        const val ALG_SHA1_FALLBACK = "PBKDF2WithHmacSHA1"
        const val DEFAULT_ITERATIONS = 65_536
        const val KEY_LENGTH_BITS = 256
        const val SALT_BYTES = 16
        val USERNAME_REGEX = Regex("^[a-zA-Z0-9_.-]{3,24}$")
        val EMAIL_FALLBACK_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        val secureRandom = SecureRandom()
    }

    val sessionFlow: Flow<LocalAuthSession> = context.localAuthDataStore.data.map { prefs ->
        val records = parseRecords(prefs[Keys.ACCOUNTS_JSON])
        val activeUsername = prefs[Keys.ACTIVE_USERNAME]?.trim().orEmpty()
        val matched = if (activeUsername.isNotEmpty()) {
            records.firstOrNull { it.username.equals(activeUsername, ignoreCase = true) }
        } else {
            null
        }
        if (matched != null) {
            LocalAuthSession.SignedIn(matched.toPublic())
        } else {
            LocalAuthSession.SignedOut(hasExistingAccounts = records.isNotEmpty())
        }
    }

    suspend fun registerAccount(
        rawUsername: String,
        rawEmail: String,
        password: String,
        confirmPassword: String
    ): Result<LocalAccount> = withContext(Dispatchers.Default) {
        val username = rawUsername.trim()
        val email = rawEmail.trim().lowercase()

        if (!USERNAME_REGEX.matches(username)) {
            return@withContext Result.failure(
                IllegalArgumentException("Username 3-24 characters ka rakhein (sirf letters, numbers, _, ., - aur bina space ke).")
            )
        }
        if (!isValidEmail(email)) {
            return@withContext Result.failure(
                IllegalArgumentException("Sahi Email address daalein (jaise name@gmail.com).")
            )
        }
        if (password.length < 6) {
            return@withContext Result.failure(
                IllegalArgumentException("Password kam se kam 6 characters ka hona chahiye.")
            )
        }
        if (password.length > 128) {
            return@withContext Result.failure(
                IllegalArgumentException("Password 128 characters se chhota rakhein.")
            )
        }
        if (password != confirmPassword) {
            return@withContext Result.failure(
                IllegalArgumentException("Dono passwords match nahi kar rahe. Same password 2 baar daalein.")
            )
        }

        val saltBytes = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val (alg, hashBytes) = hashPassword(password, saltBytes, DEFAULT_ITERATIONS, preferredAlg = null)
        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hashBytes, Base64.NO_WRAP)

        var error: Throwable? = null
        val newRecord = StoredAccountRecord(
            username = username,
            email = email,
            passwordHash = hashB64,
            salt = saltB64,
            algorithm = alg,
            iterations = DEFAULT_ITERATIONS,
            createdAt = System.currentTimeMillis()
        )

        context.localAuthDataStore.edit { prefs ->
            val current = parseRecords(prefs[Keys.ACCOUNTS_JSON]).toMutableList()
            if (current.any { it.username.equals(username, ignoreCase = true) }) {
                error = IllegalStateException("Ye Username pehle se registered hai. 'Old Account' tab se login karein.")
                return@edit
            }
            if (current.any { it.email.equals(email, ignoreCase = true) }) {
                error = IllegalStateException("Ye Email pehle se registered hai. 'Old Account' tab se login karein.")
                return@edit
            }
            current.add(newRecord)
            prefs[Keys.ACCOUNTS_JSON] = serializeRecords(current)
            prefs[Keys.ACTIVE_USERNAME] = newRecord.username
        }

        val failure = error
        if (failure != null) {
            Result.failure(failure)
        } else {
            Result.success(newRecord.toPublic())
        }
    }

    suspend fun loginAccount(
        rawIdentifier: String,
        password: String
    ): Result<LocalAccount> = withContext(Dispatchers.Default) {
        val identifier = rawIdentifier.trim()
        if (identifier.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Apna Username ya Email daalein.")
            )
        }
        if (password.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Apna Password daalein.")
            )
        }

        var matchedAccount: LocalAccount? = null
        var failure: Throwable? = null

        context.localAuthDataStore.edit { prefs ->
            val records = parseRecords(prefs[Keys.ACCOUNTS_JSON])
            val record = records.firstOrNull {
                it.username.equals(identifier, ignoreCase = true) ||
                    it.email.equals(identifier, ignoreCase = true)
            }
            if (record == null) {
                failure = IllegalArgumentException("Is Username/Email ka koi account nahi mila. Pehle 'New Account' banayein.")
                return@edit
            }

            val verified = runCatching {
                val saltBytes = Base64.decode(record.salt, Base64.NO_WRAP)
                val storedHash = Base64.decode(record.passwordHash, Base64.NO_WRAP)
                val (_, candidateHash) = hashPassword(
                    password = password,
                    salt = saltBytes,
                    iterations = record.iterations.coerceAtLeast(10_000),
                    preferredAlg = record.algorithm
                )
                MessageDigest.isEqual(candidateHash, storedHash)
            }.getOrDefault(false)

            if (!verified) {
                failure = IllegalArgumentException("Galat password. Sahi password daal kar dobara try karein.")
                return@edit
            }

            prefs[Keys.ACTIVE_USERNAME] = record.username
            matchedAccount = record.toPublic()
        }

        val err = failure
        val ok = matchedAccount
        when {
            err != null -> Result.failure(err)
            ok != null -> Result.success(ok)
            else -> Result.failure(IllegalStateException("Login failed."))
        }
    }

    suspend fun signOut() {
        context.localAuthDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USERNAME)
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return runCatching { Patterns.EMAIL_ADDRESS.matcher(email).matches() }
            .getOrElse { EMAIL_FALLBACK_REGEX.matches(email) }
    }

    private fun hashPassword(
        password: String,
        salt: ByteArray,
        iterations: Int,
        preferredAlg: String?
    ): Pair<String, ByteArray> {
        val chosenAlg = preferredAlg ?: ALG_SHA256
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(chosenAlg)
            chosenAlg to factory.generateSecret(spec).encoded
        } catch (_: NoSuchAlgorithmException) {
            val fallbackFactory = SecretKeyFactory.getInstance(ALG_SHA1_FALLBACK)
            ALG_SHA1_FALLBACK to fallbackFactory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun parseRecords(rawJson: String?): List<StoredAccountRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val username = obj.optString("username", "").trim()
                    val email = obj.optString("email", "").trim()
                    val hash = obj.optString("passwordHash", "")
                    val salt = obj.optString("salt", "")
                    val alg = obj.optString("algorithm", ALG_SHA256)
                    val iterations = obj.optInt("iterations", DEFAULT_ITERATIONS)
                    val createdAt = obj.optLong("createdAt", 0L)
                    if (username.isNotEmpty() && email.isNotEmpty() && hash.isNotEmpty() && salt.isNotEmpty()) {
                        add(
                            StoredAccountRecord(
                                username = username,
                                email = email,
                                passwordHash = hash,
                                salt = salt,
                                algorithm = alg,
                                iterations = iterations,
                                createdAt = createdAt
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRecords(records: List<StoredAccountRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("username", rec.username)
                    put("email", rec.email)
                    put("passwordHash", rec.passwordHash)
                    put("salt", rec.salt)
                    put("algorithm", rec.algorithm)
                    put("iterations", rec.iterations)
                    put("createdAt", rec.createdAt)
                }
            )
        }
        return arr.toString()
    }
}
