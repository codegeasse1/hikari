package com.hikari.app.tracker

import com.hikari.app.data.Logs
import com.hikari.app.data.TrackerAccount
import com.hikari.app.data.TrackerClient
import com.hikari.app.data.TrackerKind
import com.hikari.app.data.TrackerMatch
import com.hikari.app.data.TrackerMedia
import com.hikari.app.data.matchScore
import com.hikari.app.data.matchScoreAny
import com.hikari.app.data.titleVariants
import com.hikari.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64

object TrackerApi {

    const val REDIRECT_URI = "hikari://oauth"

    /** A sign-in the user confirms elsewhere: a code to show, and a page. */
    data class DeviceLogin(
        val userCode: String,
        val verifyUrl: String,
        /** What the poll call needs: the user code (Simkl) or device code (Trakt). */
        val pollCode: String,
        val intervalSec: Int = 5,
        val expiresInSec: Int = 600,
        /** PKCE verifier required by Simkl OAuth2 device authorization. */
        val codeVerifier: String = "",
    )

    // ------------------------------------------------------------------ replies

    /** One HTTP answer, already read into a string. */
    private class Reply(val code: Int, val body: String) {
        val ok: Boolean get() = code in 200..299
        fun json(): JSONObject? = runCatching { JSONObject(body) }.getOrNull()
        fun array(): JSONArray? = runCatching { JSONArray(body) }.getOrNull()

        /** A GraphQL answer is HTTP 200 even when it failed — see [graphql]. */
        fun graphQlError(): String? {
            val errors = json()?.optJSONArray("errors") ?: return null
            if (errors.length() == 0) return null
            val first = errors.optJSONObject(0) ?: return "the service refused the request"
            return first.optString("message").ifBlank { "the service refused the request" }
        }
    }

    private fun replyOf(r: okhttp3.Response): Reply = r.use {
        Reply(it.code, runCatching { it.body?.string() ?: "" }.getOrDefault(""))
    }

    private suspend fun <T> off(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private suspend fun get(url: String, headers: Map<String, String> = emptyMap()): Reply =
        off {
            try {
                replyOf(Http.get(url, headers))
            } catch (e: Exception) {
                Reply(-1, e.message ?: e.javaClass.simpleName)
            }
        }

    private suspend fun post(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): Reply = off {
        try {
            replyOf(Http.post(url, body, headers, contentType))
        } catch (e: Exception) {
            Reply(-1, e.message ?: e.javaClass.simpleName)
        }
    }

    private suspend fun send(
        method: String,
        url: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
        contentType: String = "application/json; charset=utf-8",
    ): Reply = off {
        try {
            replyOf(Http.request(method, url, body, headers, contentType))
        } catch (e: Exception) {
            Reply(-1, e.message ?: e.javaClass.simpleName)
        }
    }

    /** A form body, the way the OAuth token endpoints want it. */
    private fun form(vararg pairs: Pair<String, String?>): String =
        pairs.filter { it.second != null }
            .joinToString("&") { enc(it.first) + "=" + enc(it.second!!) }

    private fun enc(s: String): String = try {
        URLEncoder.encode(s, "UTF-8")
    } catch (e: Exception) {
        s
    }

    private suspend fun sendAny(
        methods: List<String>,
        url: String,
        body: String,
        headers: Map<String, String>,
        contentType: String = "application/json; charset=utf-8",
    ): Reply {
        var last = Reply(-1, "no attempt")
        for (m in methods) {
            last = send(m, url, body, headers, contentType)
            if (last.code != 405) return last
        }
        return last
    }

    /** One sentence a user can act on, from whatever went wrong. */
    private fun problem(reply: Reply, what: String): String {
        val detail = explain(reply.body)
        return when {
            reply.code == -1 -> "$what: no connection (${detail.ifBlank { "the request failed" }})."
            reply.code == 401 || reply.code == 403 ->
                "$what: the service refused the sign-in (HTTP ${reply.code})" +
                    if (detail.isBlank()) "." else " — $detail"
            reply.code == 404 -> "$what: not found on the service (HTTP 404)."
            reply.code == 429 ->
                "$what: the service is rate-limiting (HTTP 429) — try again in a few minutes."
            reply.code in 500..599 -> "$what: the service is having trouble (HTTP ${reply.code})."
            else -> "$what: HTTP ${reply.code}" + if (detail.isBlank()) "." else " — $detail"
        }
    }

    /** The service's own words about the failure, when it sent any. */
    private fun explain(body: String): String {
        val o = runCatching { JSONObject(body) }.getOrNull()
        val text = o?.let {
            listOf("error_description", "message", "error", "detail", "title")
                .firstNotNullOfOrNull { k -> it.optString(k).takeIf { s -> s.isNotBlank() } }
        } ?: body.take(160)
        return text.replace(Regex("\\s+"), " ").trim().take(200)
    }

    // -------------------------------------------------------------- sign-in: url

    fun authorizeUrl(kind: TrackerKind, clientId: String, state: String): String = when (kind) {
        TrackerKind.ANILIST ->
            "https://anilist.co/api/v2/oauth/authorize?client_id=" + enc(clientId) + "&response_type=code" + "&redirect_uri=" + enc(REDIRECT_URI) + "&state=" + enc(state)

        TrackerKind.MAL ->
            "https://myanimelist.net/v1/oauth2/authorize?response_type=code" +
                "&client_id=${enc(clientId)}" +
                "&code_challenge=${enc(state)}&code_challenge_method=plain" +
                "&redirect_uri=${enc(REDIRECT_URI)}&state=${enc(state)}"

        TrackerKind.SHIKIMORI ->
            "https://shikimori.one/oauth/authorize?response_type=code" +
                "&client_id=${enc(clientId)}&redirect_uri=${enc(REDIRECT_URI)}&state=${enc(state)}"

        // Simkl's current public-client flow is PIN based. It does not
        // require a client secret or a redirect URI; the app displays a code and
        // polls /oauth/pin/<user_code>.
        TrackerKind.SIMKL -> ""

        // No browser step: Kitsu takes the account's own credentials, and Trakt
        // is a device code (see [startDevice]).
        TrackerKind.KITSU, TrackerKind.TRAKT -> ""
    }

    /** The `state` we sent, so the redirect can be checked against it. */
    fun newState(): String =
        (java.util.UUID.randomUUID().toString() + java.util.UUID.randomUUID().toString())
            .replace("-", "")

    /** The `access_token` an implicit-grant redirect carries (AniList), if any. */
    fun tokenFromRedirect(redirect: String): String? =
        paramOf(redirect, "access_token")?.takeIf { it.isNotBlank() }

    /** The authorization `code` a redirect carries, if any. */
    fun codeFromRedirect(redirect: String): String? =
        paramOf(redirect, "code")?.takeIf { it.isNotBlank() }

    /** The `error`/`error_description` a redirect carries, if any. */
    fun errorFromRedirect(redirect: String): String? {
        val e = paramOf(redirect, "error") ?: paramOf(redirect, "error_description")
        return e?.takeIf { it.isNotBlank() }
    }

    private fun paramOf(url: String, name: String): String? {
        val hash = url.substringAfter('#', "")
        val query = url.substringAfter('?', "").substringBefore('#')
        for (part in listOf(query, hash)) {
            for (pair in part.split('&')) {
                if (pair.substringBefore('=').equals(name, ignoreCase = true)) {
                    return runCatching { java.net.URLDecoder.decode(pair.substringAfter('='), "UTF-8") }
                        .getOrDefault(pair.substringAfter('='))
                }
            }
        }
        return null
    }

    /** The redirect URI to paste when registering (shown on the card). */
    fun redirectHint(): String = REDIRECT_URI

    /** The `state` a redirect echoes back, if any — checked against the one we
     *  sent before a code is exchanged (see [Pending]). */
    fun stateFromRedirect(redirect: String): String? =
        paramOf(redirect, "state")?.takeIf { it.isNotBlank() }

    // ---------------------------------------------------- sign-in: preflight

    data class Pending(
        val kind: TrackerKind,
        val clientId: String,
        val state: String,
        val at: Long = System.currentTimeMillis(),
    ) {
        fun encode(): String = JSONObject().apply {
            put("kind", kind.key)
            put("clientId", clientId)
            put("state", state)
            put("at", at)
        }.toString()

        companion object {
            fun decode(raw: String?): Pending? {
                if (raw.isNullOrBlank()) return null
                return try {
                    val o = JSONObject(raw)
                    val kind = TrackerKind.of(o.optString("kind")) ?: return null
                    val state = o.optString("state")
                    if (state.isBlank()) return null
                    Pending(kind, o.optString("clientId"), state, o.optLong("at", 0L))
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    suspend fun checkAuthorize(
        kind: TrackerKind,
        clientId: String,
        state: String,
    ): Result<Unit> {
        val url = authorizeUrl(kind, clientId, state)
        if (url.isEmpty()) return Result.success(Unit)
        val reply = get(url)
        if (reply.code == -1) {
            return Result.failure(
                Exception("${kind.label}: could not be reached — check your connection.")
            )
        }
        val o = reply.json()
        val errorCode = o?.optString("error").orEmpty()
        val said = o?.optString("message").orEmpty()
            .ifBlank { o?.optString("error_description").orEmpty() }
        val refused = errorCode.isNotBlank() || reply.code == 401
        if (!refused && reply.code in 200..399) return Result.success(Unit)
        return Result.failure(Exception(appCredentialProblem(kind, errorCode, said, reply.code)))
    }

    /** The sentence [checkAuthorize] fails with — see it for why this exists. */
    private fun appCredentialProblem(
        kind: TrackerKind,
        errorCode: String,
        said: String,
        code: Int,
    ): String {
        val what = when {
            errorCode.equals("invalid_client", true) || errorCode.equals("client_failed", true) ->
                "it does not recognise that app id"
            errorCode.isNotBlank() -> "it refused the request ($errorCode)"
            code == 401 -> "it refused the app id (HTTP 401)"
            else -> "it answered HTTP $code instead of opening its login page"
        }
        val hint = when (kind) {
            TrackerKind.MAL ->
                " The Client ID is the 32-character value in the app's row on MyAnimeList's " +
                    "developer page — it is NOT the Client Secret, which is much longer. If there " +
                    "is no app there yet, create one: its App Redirect URL must be exactly " +
                    "$REDIRECT_URI (MAL is strict about that string, and about the app being " +
                    "saved)."
            TrackerKind.ANILIST ->
                " AniList's developer page shows the Client ID (a number) beside the app name; " +
                    "the Client Secret is a different, longer value and is not what goes in this " +
                    "field."
            TrackerKind.SIMKL ->
                " Simkl's developer page shows the app's Client ID — a long number, not the app " +
                    "name."
            TrackerKind.SHIKIMORI ->
                " Shikimori's application page shows the app's Client ID (a short string) — not " +
                    "the Client Secret."
            else -> ""
        }
        val tail = if (said.isBlank()) "" else " It said: \"" + said.take(160) + "\"."
        return "${kind.label}: $what.$tail$hint"
    }

    // --------------------------------------------------------- sign-in: token in

    private fun anilistIdentity(reply: Reply): Pair<String, String>? {
        val viewer = reply.json()?.optJSONObject("data")?.optJSONObject("Viewer")
        val name = viewer?.optString("name").orEmpty()
        if (viewer == null || name.isBlank()) return null
        return name to viewer.optInt("id", 0).toString()
    }

    private suspend fun anilistMe(token: String): Pair<String, String>? =
        anilistIdentity(graphql(token, "{ Viewer { id name } }"))

    suspend fun signInWithToken(client: TrackerClient, token: String): Result<TrackerAccount> = when (client.kind) {
        TrackerKind.ANILIST -> {
            val reply = graphql(token, "{ Viewer { id name } }")
            val identity = anilistIdentity(reply)
            if (identity == null) {
                Result.failure(Exception(reply.graphQlError()?.let { "AniList: $it" }
                    ?: problem(reply, "AniList sign-in")))
            } else {
                Result.success(
                    TrackerAccount(
                        kind = client.kind,
                        user = identity.first,
                        userId = identity.second,
                        token = token,
                    )
                )
            }
        }
        // Every other flow hands us a code instead — see [exchangeCode].
        else -> Result.failure(Exception("${client.kind.label} has no token sign-in."))
    }

    /** Exchanges an authorization code for a token, per service. */
    suspend fun exchangeCode(
        client: TrackerClient,
        code: String,
        state: String,
        redirect: String = REDIRECT_URI,
    ): Result<TrackerAccount> = when (client.kind) {
        TrackerKind.ANILIST -> {
            val body = form(
                "grant_type" to "authorization_code",
                "client_id" to client.id,
                "client_secret" to client.secret,
                "code" to code,
                "redirect_uri" to redirect,
            )
            tokenAccount(
                client,
                post("https://anilist.co/api/v2/oauth/token", body, contentType = FORM),
                which = "AniList",
                me = { token -> anilistMe(token) },
            )
        }

        TrackerKind.MAL -> {
            val body = form(
                "grant_type" to "authorization_code",
                "client_id" to client.id,
                "client_secret" to client.secret.takeIf { it.isNotBlank() },
                "code" to code,
                "code_verifier" to state,
                "redirect_uri" to redirect,
            )
            tokenAccount(
                client,
                post("https://myanimelist.net/v1/oauth2/token", body, contentType = FORM),
                which = "MyAnimeList",
                me = { token -> malMe(token) },
            )
        }

        TrackerKind.SHIKIMORI -> {
            val body = form(
                "grant_type" to "authorization_code",
                "client_id" to client.id,
                "client_secret" to client.secret,
                "code" to code,
                "redirect_uri" to redirect,
            )
            tokenAccount(
                client,
                post("https://shikimori.one/oauth/token", body, contentType = FORM),
                which = "Shikimori",
                me = { token -> shikimoriMe(token) },
            )
        }

        TrackerKind.SIMKL ->
            Result.failure(Exception("Simkl uses PIN sign-in."))

        else -> Result.failure(Exception("${client.kind.label} does not use a code."))
    }

    /**
     * Kitsu's password grant — the one service here that needs no browser: the
     * user types the e-mail and password they use on Kitsu itself.
     */
    suspend fun loginPassword(
        client: TrackerClient,
        username: String,
        password: String,
    ): Result<TrackerAccount> {
        if (client.kind != TrackerKind.KITSU) {
            return Result.failure(Exception("${client.kind.label} does not use a password sign-in."))
        }
        val body = form(
            "grant_type" to "password",
            "username" to username,
            "password" to password,
            "client_id" to client.id.takeIf { it.isNotBlank() },
            "client_secret" to client.secret.takeIf { it.isNotBlank() },
        )
        return tokenAccount(
            client,
            post("https://kitsu.io/api/oauth/token", body, contentType = FORM),
            which = "Kitsu",
            me = { token -> kitsuMe(token) },
        )
    }

    /** The shared half of every token exchange: read it, then who am I. */
    private suspend fun tokenAccount(
        client: TrackerClient,
        reply: Reply,
        which: String,
        me: suspend (String) -> Pair<String, String>?,
    ): Result<TrackerAccount> {
        val token = reply.json()?.optString("access_token").orEmpty()
        if (!reply.ok || token.isBlank()) {
            return Result.failure(Exception(problem(reply, "$which sign-in")))
        }
        val o = reply.json()
        val expiresIn = o?.optLong("expires_in", 0L) ?: 0L
        val identity = me(token)
        val account = TrackerAccount(
            kind = client.kind,
            user = identity?.first.orEmpty(),
            userId = identity?.second.orEmpty(),
            token = token,
            refresh = o?.optString("refresh_token").orEmpty(),
            expiresAt = if (expiresIn > 0) System.currentTimeMillis() + expiresIn * 1000L else 0L,
        )
        return Result.success(account)
    }

    // ------------------------------------------------------- sign-in: device/PIN

    /** Starts a PIN/device-code sign-in (Simkl + Trakt). */
    suspend fun startDevice(client: TrackerClient): Result<DeviceLogin> = when (client.kind) {
        TrackerKind.SIMKL -> {
            val verifierBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val verifier = Base64.encodeToString(
                verifierBytes,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            val challenge = Base64.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
            )
            val reply = post(
                "https://api.simkl.com/oauth2/device",
                form(
                    "client_id" to client.id,
                    "code_challenge" to challenge,
                    "code_challenge_method" to "S256",
                    "scope" to "media:read media:write",
                ),
                contentType = FORM,
            )
            val o = reply.json()
            val deviceCode = o?.optString("device_code").orEmpty()
            val userCode = o?.optString("user_code").orEmpty()
            val verifyUrl = o?.optString("verification_uri_complete").orEmpty()
                .ifBlank { o?.optString("verification_uri").orEmpty() }
                .ifBlank { "https://simkl.com/oauth/authorize" }
            if (!reply.ok || deviceCode.isBlank() || userCode.isBlank()) {
                Result.failure(Exception(problem(reply, "Simkl sign-in")))
            } else {
                Result.success(
                    DeviceLogin(
                        userCode = userCode,
                        verifyUrl = verifyUrl,
                        pollCode = deviceCode,
                        intervalSec = o?.optInt("interval", 5)?.coerceIn(2, 30) ?: 5,
                        expiresInSec = o?.optInt("expires_in", 900)?.coerceAtLeast(60) ?: 900,
                        codeVerifier = verifier,
                    )
                )
            }
        }

        TrackerKind.TRAKT -> {
            val reply = post(
                "https://api.trakt.tv/oauth/device/code",
                JSONObject().put("client_id", client.id).toString(),
            )
            val o = reply.json()
            val deviceCode = o?.optString("device_code").orEmpty()
            val userCode = o?.optString("user_code").orEmpty()
            if (!reply.ok || deviceCode.isBlank() || userCode.isBlank()) {
                Result.failure(Exception(problem(reply, "Trakt sign-in")))
            } else {
                Result.success(
                    DeviceLogin(
                        userCode = userCode,
                        verifyUrl = o?.optString("verification_url").orEmpty().ifBlank { "https://trakt.tv/activate" },
                        pollCode = deviceCode,
                        intervalSec = o?.optInt("interval", 5)?.coerceIn(2, 30) ?: 5,
                        expiresInSec = o?.optInt("expires_in", 600) ?: 600,
                    )
                )
            }
        }

        else -> Result.failure(Exception("${client.kind.label} has no code sign-in."))
    }

    suspend fun pollDevice(client: TrackerClient, login: DeviceLogin): Result<TrackerAccount?> =
        when (client.kind) {
            TrackerKind.SIMKL -> {
                val reply = post(
                    "https://api.simkl.com/oauth2/token",
                    form(
                        "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                        "device_code" to login.pollCode,
                        "client_id" to client.id,
                        "code_verifier" to login.codeVerifier,
                    ),
                    contentType = FORM,
                )
                val o = reply.json()
                val token = o?.optString("access_token").orEmpty()
                when {
                    token.isNotBlank() -> {
                        val who = simklMe(client.id, token)
                        val expiresIn = o?.optLong("expires_in", 0L) ?: 0L
                        Result.success(
                            TrackerAccount(
                                kind = client.kind,
                                user = who?.first.orEmpty(),
                                userId = who?.second.orEmpty(),
                                token = token,
                                refresh = o?.optString("refresh_token").orEmpty(),
                                expiresAt = if (expiresIn > 0) System.currentTimeMillis() + expiresIn * 1000L else 0L,
                            )
                        )
                    }
                    o?.optString("error") == "authorization_pending" ||
                        o?.optString("error") == "slow_down" ||
                        reply.code == 428 -> Result.success(null)
                    reply.code == 400 && o?.optString("error").orEmpty().isBlank() ->
                        Result.success(null)
                    else -> Result.failure(Exception(problem(reply, "Simkl sign-in")))
                }
            }

            TrackerKind.TRAKT -> {
                val reply = post(
                    "https://api.trakt.tv/oauth/device/token",
                    JSONObject().apply {
                        put("code", login.pollCode)
                        put("client_id", client.id)
                    }.toString(),
                )
                val o = reply.json()
                val token = o?.optString("access_token").orEmpty()
                when {
                    token.isNotBlank() -> {
                        val who = traktMe(client.id, token)
                        val expiresIn = o?.optLong("expires_in", 0L) ?: 0L
                        Result.success(
                            TrackerAccount(
                                kind = client.kind,
                                user = who?.first.orEmpty(),
                                userId = who?.second.orEmpty(),
                                token = token,
                                refresh = o?.optString("refresh_token").orEmpty(),
                                expiresAt = if (expiresIn > 0) {
                                    System.currentTimeMillis() + expiresIn * 1000L
                                } else {
                                    0L
                                },
                            )
                        )
                    }
                    reply.code == 400 -> Result.success(null)
                    reply.code == 409 -> Result.failure(Exception("Trakt: this code was already used — start again."))
                    reply.code == 410 -> Result.failure(Exception("Trakt: the code expired — start again."))
                    reply.code == 418 -> Result.failure(Exception("Trakt: the sign-in was refused on trakt.tv."))
                    else -> Result.failure(Exception(problem(reply, "Trakt sign-in")))
                }
            }

            else -> Result.failure(Exception("${client.kind.label} has no code sign-in."))
        }

    // ------------------------------------------------------------------ refresh

    /** Redeems a refresh token, or null when the service/token has none. */
    suspend fun refresh(client: TrackerClient, account: TrackerAccount): TrackerAccount? {
        if (account.refresh.isBlank()) return null
        val reply = when (client.kind) {
            TrackerKind.MAL -> post(
                "https://myanimelist.net/v1/oauth2/token",
                form(
                    "grant_type" to "refresh_token",
                    "refresh_token" to account.refresh,
                    "client_id" to client.id,
                    "client_secret" to client.secret.takeIf { it.isNotBlank() },
                ),
                contentType = FORM,
            )

            TrackerKind.SHIKIMORI -> post(
                "https://shikimori.one/oauth/token",
                form(
                    "grant_type" to "refresh_token",
                    "refresh_token" to account.refresh,
                    "client_id" to client.id,
                    "client_secret" to client.secret,
                ),
                contentType = FORM,
            )

            TrackerKind.KITSU -> post(
                "https://kitsu.io/api/oauth/token",
                form(
                    "grant_type" to "refresh_token",
                    "refresh_token" to account.refresh,
                    "client_id" to client.id,
                    "client_secret" to client.secret,
                ),
                contentType = FORM,
            )

            TrackerKind.TRAKT -> post(
                "https://api.trakt.tv/oauth/token",
                JSONObject().apply {
                    put("refresh_token", account.refresh)
                    put("client_id", client.id)
                    put("client_secret", client.secret)
                    put("redirect_uri", REDIRECT_URI)
                    put("grant_type", "refresh_token")
                }.toString(),
            )

            // AniList tokens do not expire; Simkl's live until revoked and are
            // replaced by signing in again.
            TrackerKind.ANILIST -> return null

            TrackerKind.SIMKL -> post(
                "https://api.simkl.com/oauth2/token",
                form(
                    "grant_type" to "refresh_token",
                    "refresh_token" to account.refresh,
                    "client_id" to client.id,
                ),
                contentType = FORM,
            )
        }
        val o = reply.json() ?: return null
        val token = o.optString("access_token")
        if (!reply.ok || token.isBlank()) return null
        val expiresIn = o.optLong("expires_in", 0L)
        return account.copy(
            token = token,
            refresh = o.optString("refresh_token").ifBlank { account.refresh },
            expiresAt = if (expiresIn > 0) System.currentTimeMillis() + expiresIn * 1000L else 0L,
        )
    }

    // ------------------------------------------------------------------- search

    suspend fun search(
        client: TrackerClient,
        token: String,
        media: TrackerMedia,
    ): Result<List<TrackerMatch>> {
        val title = media.title.trim()
        if (title.isBlank()) return Result.success(emptyList())
        Logs.log(
            "Tracker",
            "${client.kind.label} search start [${media.describe()}]",
        )
        return try {
            when (client.kind) {
                TrackerKind.ANILIST -> Result.success(anilistSearch(token, title, media))
                TrackerKind.MAL -> Result.success(malSearch(token, title, media))
                TrackerKind.KITSU -> Result.success(if (media.manga) emptyList() else kitsuSearch(token, title, media))
                TrackerKind.SHIKIMORI -> Result.success(if (media.manga) emptyList() else shikimoriSearch(title, media))
                TrackerKind.SIMKL -> Result.success(if (media.manga) emptyList() else simklSearch(client.id, title, media))
                TrackerKind.TRAKT -> Result.success(if (media.manga) emptyList() else traktSearch(client.id, token, title, media))
            }.also { result ->
                val n = result.getOrNull()?.size
                Logs.log(
                    "Tracker",
                    "${client.kind.label} search end [${media.describe()}] candidates=${n ?: "FAILED"}",
                )
            }
        } catch (e: Exception) {
            Logs.log("Tracker", "${client.kind.label} search threw [${media.describe()}]: ${e.message ?: e.javaClass.simpleName}")
            Result.failure(Exception("${client.kind.label} search failed: ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    /** The watched title in the terms the search understands — the first thing
     *  the log needs when a match fails, because the extension's own season /
     *  episode numbering is usually where it went wrong. */
    private fun TrackerMedia.describe(): String =
        "title=\"$title\" season=$season ep=$episode year=$year movie=$movie manga=$manga"

    /** One candidate on one log line: id, score, kind, year, total, title. */
    private fun TrackerMatch.describe(): String =
        "id=$id score=${"%.3f".format(score)} cat=$category year=$year total=$total title=\"$title\""

    private suspend fun logSearch(
        label: String,
        media: TrackerMedia,
        title: String,
        perQuery: List<String>,
        out: List<TrackerMatch>,
    ): List<TrackerMatch> {
        val top = out.sortedByDescending { it.score }
        val queries = searchQueries(title)
        Logs.log(
            "Tracker",
            "$label search [${media.describe()}] queries=${queries.size} " +
                queries.joinToString(" | ") { "\"$it\"" },
        )
        if (perQuery.isNotEmpty()) {
            Logs.log("Tracker", "$label search [${media.describe()}] per-query: " + perQuery.joinToString(" · "))
        }
        if (top.isEmpty()) {
            Logs.log("Tracker", "$label search [${media.describe()}] candidates=0 — nothing returned for any query")
        } else {
            val lines = top.take(10).mapIndexed { i, m -> "#${i + 1} ${m.describe()}" }
            Logs.log("Tracker", "$label search [${media.describe()}] candidates=${top.size}: " + lines.joinToString(" ;; "))
            if (top.size > 10) {
                Logs.log("Tracker", "$label search [${media.describe()}] …and ${top.size - 10} more below score ${"%.3f".format(top[10].score)}")
            }
        }
        return top
    }

    // --------------------------------------------------------------------- push

    suspend fun push(
        client: TrackerClient,
        account: TrackerAccount,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> = try {
        when (client.kind) {
            TrackerKind.ANILIST -> anilistPush(account.token, match, media)
            TrackerKind.MAL -> malPush(account.token, match, media)
            TrackerKind.KITSU -> if (media.manga) Result.failure(Exception("Kitsu: manga sync needs AniList or MyAnimeList.")) else kitsuPush(client, account, match, media)
            TrackerKind.SHIKIMORI -> if (media.manga) Result.failure(Exception("Shikimori: manga sync needs AniList or MyAnimeList.")) else shikimoriPush(account.token, account.userId, match, media)
            TrackerKind.SIMKL -> if (media.manga) Result.failure(Exception("Simkl: manga sync needs AniList or MyAnimeList.")) else simklPush(client.id, account.token, match, media)
            TrackerKind.TRAKT -> if (media.manga) Result.failure(Exception("Trakt: manga sync needs AniList or MyAnimeList.")) else traktPush(client.id, account.token, match, media)
        }
    } catch (e: Exception) {
        Result.failure(Exception("${client.kind.label}: ${e.message ?: e.javaClass.simpleName}"))
    }.also { result ->
        // A just-pushed progress lands in the library's memory at once, so
        // the detail page and shelves show it without waiting out a refetch.
        result.onSuccess {
            runCatching {
                val progress = if (media.movie) 1 else media.episode.coerceAtLeast(1)
                val done = completed(media, match.total)
                val provider = when (client.kind) {
                    TrackerKind.ANILIST -> "anilist"
                    TrackerKind.MAL -> "mal"
                    TrackerKind.KITSU -> "kitsu"
                    TrackerKind.SHIKIMORI -> "shikimori"
                    TrackerKind.SIMKL -> "simkl"
                    TrackerKind.TRAKT -> "trakt"
                }
                val source = when (client.kind) {
                    TrackerKind.ANILIST -> "AniList"
                    TrackerKind.MAL -> "MyAnimeList"
                    TrackerKind.KITSU -> "Kitsu"
                    TrackerKind.SHIKIMORI -> "Shikimori"
                    TrackerKind.SIMKL -> "Simkl"
                    TrackerKind.TRAKT -> "Trakt"
                }
                com.hikari.app.data.TrackerLibraryRepository.noteProgress(
                    provider, match.id, progress,
                    if (done) "COMPLETED" else "CURRENT", source,
                )
            }
        }
    }

    /**
     * Marks a title as currently being watched/read without claiming any
     * progress — what the player runs in the first minute, long before the
     * episode counts as watched. Mirrors [push]'s services and guards, but
     * sends status only, so starting episode 5 never pretends 5 are done and
     * starting a film never files it as completed. Never touches the local
     * library: there is no new progress to remember.
     */
    suspend fun touch(
        client: TrackerClient,
        account: TrackerAccount,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> = try {
        when (client.kind) {
            TrackerKind.ANILIST -> anilistTouch(account.token, match)
            TrackerKind.MAL -> malTouch(account.token, match, media)
            TrackerKind.KITSU -> if (media.manga) Result.failure(Exception("Kitsu: manga sync needs AniList or MyAnimeList.")) else kitsuTouch(client, account, match)
            TrackerKind.SHIKIMORI -> if (media.manga) Result.failure(Exception("Shikimori: manga sync needs AniList or MyAnimeList.")) else shikimoriTouch(account.token, account.userId, match)
            TrackerKind.SIMKL -> if (media.manga) Result.failure(Exception("Simkl: manga sync needs AniList or MyAnimeList.")) else simklTouch(client.id, account.token, match, media)
            TrackerKind.TRAKT -> if (media.manga) Result.failure(Exception("Trakt: manga sync needs AniList or MyAnimeList.")) else traktTouch(client.id, account.token, match, media)
        }
    } catch (e: Exception) {
        Result.failure(Exception("${client.kind.label}: ${e.message ?: e.javaClass.simpleName}"))
    }

    private suspend fun anilistTouch(token: String, match: TrackerMatch): Result<String> {
        val query = """
            mutation (${'$'}id: Int, ${'$'}status: MediaListStatus) {
              SaveMediaListEntry(mediaId: ${'$'}id, status: ${'$'}status) {
                id
                status
              }
            }
        """.trimIndent()
        val variables = JSONObject().apply {
            put("id", match.id.toIntOrNull() ?: 0)
            put("status", "CURRENT")
        }
        val reply = graphql(token, query, variables)
        reply.graphQlError()?.let { return Result.failure(Exception("AniList: $it")) }
        if (!reply.ok) return Result.failure(Exception(problem(reply, "AniList update")))
        val saved = reply.json()?.optJSONObject("data")?.optJSONObject("SaveMediaListEntry")
        return if (saved == null) {
            Result.failure(Exception("AniList: the update was refused — sign in again."))
        } else {
            Result.success("AniList: ${match.title} — watching")
        }
    }

    private suspend fun malTouch(token: String, match: TrackerMatch, media: TrackerMedia): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("MyAnimeList: bad title id."))
        val body = form("status" to if (media.manga) "reading" else "watching")
        val headers = malHeaders(token) + ("Content-Type" to FORM)
        val reply = sendAny(
            listOf("PATCH", "PUT"),
            "https://api.myanimelist.net/v2/" + (if (media.manga) "manga/" else "anime/") + "$id/my_list_status",
            body,
            headers,
            FORM,
        )
        if (!reply.ok) return Result.failure(Exception(problem(reply, "MyAnimeList update")))
        return Result.success("MyAnimeList: ${match.title} — watching")
    }

    private suspend fun kitsuTouch(
        client: TrackerClient,
        account: TrackerAccount,
        match: TrackerMatch,
    ): Result<String> {
        val userId = account.userId
        if (userId.isBlank()) {
            return Result.failure(Exception("Kitsu: the account was not identified — sign in again."))
        }
        val headers = kitsuHeaders(account.token) + ("Content-Type" to JSONAPI)
        val existing = get(
            "https://kitsu.io/api/edge/library-entries" +
                "?filter[userId]=${enc(userId)}&filter[animeId]=${enc(match.id)}&page[limit]=1",
            kitsuHeaders(account.token),
        ).json()?.optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty()

        val attributes = JSONObject().apply {
            put("status", "current")
        }
        val payload: String
        val method: String
        val url: String
        if (existing.isNotBlank()) {
            method = "PATCH"
            url = "https://kitsu.io/api/edge/library-entries/$existing"
            payload = JSONObject().apply {
                put(
                    "data",
                    JSONObject().apply {
                        put("id", existing)
                        put("type", "library-entries")
                        put("attributes", attributes)
                    },
                )
            }.toString()
        } else {
            method = "POST"
            url = "https://kitsu.io/api/edge/library-entries"
            payload = JSONObject().apply {
                put(
                    "data",
                    JSONObject().apply {
                        put("type", "library-entries")
                        put("attributes", attributes)
                        put(
                            "relationships",
                            JSONObject().apply {
                                put(
                                    "user",
                                    JSONObject().put(
                                        "data",
                                        JSONObject().put("type", "users").put("id", userId),
                                    ),
                                )
                                put(
                                    "anime",
                                    JSONObject().put(
                                        "data",
                                        JSONObject().put("type", "anime").put("id", match.id),
                                    ),
                                )
                            },
                        )
                    },
                )
            }.toString()
        }
        val reply = send(method, url, payload, headers, JSONAPI)
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Kitsu update")))
        return Result.success("Kitsu: ${match.title} — watching")
    }

    private suspend fun shikimoriTouch(
        token: String,
        userId: String,
        match: TrackerMatch,
    ): Result<String> {
        val targetId = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Shikimori: bad title id."))
        val headers = shikimoriHeaders(token) + ("Content-Type" to "application/json")
        val existing = runCatching {
            get(
                "https://shikimori.one/api/v2/user_rates?user_id=0&target_id=$targetId&target_type=Anime",
                shikimoriHeaders(token),
            ).array()
        }.getOrNull()
        val rateId = existing?.optJSONObject(0)?.optInt("id", 0) ?: 0
        val rate = JSONObject().apply {
            put("target_id", targetId)
            put("target_type", "Anime")
            put("status", "watching")
        }
        val reply = if (rateId > 0) {
            send(
                "PATCH",
                "https://shikimori.one/api/v2/user_rates/$rateId",
                JSONObject().put("user_rate", rate).toString(),
                headers,
            )
        } else {
            rate.put("user_id", userId.toIntOrNull() ?: 0)
            post(
                "https://shikimori.one/api/v2/user_rates",
                JSONObject().put("user_rate", rate).toString(),
                headers,
            )
        }
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Shikimori update")))
        return Result.success("Shikimori: ${match.title} — watching")
    }

    private suspend fun simklTouch(
        clientId: String,
        token: String,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Simkl: bad title id."))
        val headers = simklHeaders(clientId, token)
        val ids = JSONObject().put("simkl", id)
        val payload = JSONObject().apply {
            if (media.movie) {
                put("movies", JSONArray().put(JSONObject().put("ids", ids)))
            } else if (match.category == "anime") {
                put("anime", JSONArray().put(JSONObject().put("ids", ids)))
            } else {
                put("shows", JSONArray().put(JSONObject().put("ids", ids)))
            }
        }
        val reply = post("https://api.simkl.com/sync/watchlist", payload.toString(), headers)
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Simkl update")))
        return Result.success("Simkl: ${match.title} — watching")
    }

    private suspend fun traktTouch(
        clientId: String,
        token: String,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Trakt: bad title id."))
        val ids = JSONObject().put("trakt", id)
        val payload: JSONObject = if (media.movie || match.category == "movie") {
            JSONObject().apply { put("movies", JSONArray().put(JSONObject().put("ids", ids))) }
        } else {
            JSONObject().apply {
                put("shows", JSONArray().put(JSONObject().put("ids", ids)))
            }
        }
        val reply = post("https://api.trakt.tv/sync/watchlist", payload.toString(), traktHeaders(clientId, token))
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Trakt update")))
        return Result.success("Trakt: ${match.title} — watching")
    }

    /** "episode 12 of 220" / "watched" — the tail of a push sentence. */
    private fun unitNote(media: TrackerMedia): String = if (media.manga) "chapter" else "episode"
    private fun doneNote(media: TrackerMedia, total: Int): String = when {
        media.movie || media.episode <= 0 -> "watched"
        total > 0 -> unitNote(media) + " ${media.episode} of $total"
        else -> unitNote(media) + " ${media.episode}"
    }

    private fun completed(media: TrackerMedia, total: Int): Boolean = when {
        media.movie -> true
        media.episode <= 0 -> false
        total > 0 -> media.episode >= total
        else -> false
    }

    // -------------------------------------------------------------------- AniList

    private suspend fun searchQueries(title: String): List<String> {
        val t = title.trim()
        if (t.isEmpty()) return emptyList()
        val stripped = t
            .replace(Regex("""(?i)\s*[:\-–—]?\s*\bseason\s*\d{1,2}\s*$"""), "")
            .replace(Regex("""(?i)\s*\b\d+(?:st|nd|rd|th)\s+season\s*$"""), "")
            .replace(Regex("""(?i)\s*\b(?:part|cour|movie|film)\s*\d*\s*$"""), "")
            .replace(Regex("""(?i)\s*\bs\d{1,2}\s*$"""), "")
            .replace(Regex("""(?i)\s*\(\d{4}\)\s*$"""), "")
            .trim()
        val out = ArrayList<String>()
        out.add(t)
        if (stripped.isNotBlank() && !stripped.equals(t, true)) out.add(stripped)
        for (v in com.hikari.app.data.titleVariants(t)) {
            if (out.none { it.equals(v, true) }) out.add(v)
            if (out.size >= 5) break
        }
        if (out.size < 7) {
            for (a in runCatching { com.hikari.app.data.AnimeMetadataRepository.aliasesFor(t) }.getOrDefault(emptySet())) {
                val form = a.trim()
                if (form.isNotBlank() && !isNullWord(form) && out.none { it.equals(form, true) }) out.add(form)
                if (out.size >= 7) break
            }
        }
        return out.filter { it.isNotBlank() && !isNullWord(it) }
    }

    /** org.json renders JSON null as the literal "null" (see
     *  AnimeMetadataRepository): never send that word to a tracker. */
    private fun isNullWord(s: String): Boolean {
        val t = s.trim().lowercase()
        return t == "null" || t == "undefined" || t == "none"
    }

    private suspend fun graphql(token: String?, query: String, variables: JSONObject? = null): Reply {
        val body = JSONObject().apply {
            put("query", query)
            if (variables != null) put("variables", variables)
        }
        val headers: Map<String, String> = if (token.isNullOrBlank()) emptyMap()
        else mapOf("Authorization" to "Bearer $token", "Accept" to "application/json")
        return post("https://graphql.anilist.co/", body.toString(), headers)
    }

    private suspend fun anilistSearch(token: String, title: String, media: TrackerMedia): List<TrackerMatch> {
        val mediaType = if (media.manga) "MANGA" else "ANIME"
        val query = """
            query (${'$'}search: String) {
              Page(perPage: 12) {
                media(search: ${'$'}search, type: $mediaType, sort: SEARCH_MATCH) {
                  id
                  episodes
                  chapters
                  format
                  seasonYear
                  startDate { year }
                  title { romaji english native }
                  synonyms
                }
              }
            }
        """.trimIndent()
        val seen = HashSet<Int>()
        val out = ArrayList<TrackerMatch>()
        val perQuery = ArrayList<String>()
        for (q in searchQueries(title)) {
            val reply = graphql(token, query, JSONObject().put("search", q))
            val list = reply.json()?.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("media")
            if (list == null) {
                val err = reply.graphQlError()?.take(120)
                perQuery += "\"$q\" http=${reply.code}" + (if (err != null) " gql-err=$err" else " no-media")
                continue
            }
            val before = out.size
            for (i in 0 until list.length()) {
                val m = list.optJSONObject(i) ?: continue
                val id = m.optInt("id", 0)
                if (id <= 0 || !seen.add(id)) continue
                val titles = m.optJSONObject("title")
                val names = listOfNotNull(
                    titles?.optString("romaji"),
                    titles?.optString("english"),
                    titles?.optString("native"),
                ).filter { it.isNotBlank() } + (0 until (m.optJSONArray("synonyms")?.length() ?: 0))
                    .mapNotNull { m.optJSONArray("synonyms")?.optString(it)?.takeIf { s -> s.isNotBlank() } }
                val seasonYear = m.optInt("seasonYear", 0).takeIf { it > 0 }
                    ?: m.optJSONObject("startDate")?.optInt("year", 0) ?: 0
                val best = names.map { it to matchScoreAny(title, it, media.year, seasonYear) }
                    .maxByOrNull { it.second }
                if (best == null) continue
                out.add(
                    TrackerMatch(
                        id = id.toString(),
                        title = names.firstOrNull().orEmpty(),
                        total = if (media.manga) m.optInt("chapters", 0) else m.optInt("episodes", 0),
                        category = m.optString("format"),
                        score = best.second,
                        year = seasonYear,
                        matchedVia = best.first,
                        english = titles?.optString("english").orEmpty(),
                    )
                )
            }
            perQuery += "\"$q\" http=${reply.code} +${out.size - before}"
        }
        return logSearch("AniList", media, title, perQuery, out)
    }

    suspend fun anilistSequelChain(ids: List<Int>): List<Int> {
        val want = ids.distinct().take(50)
        if (want.size < 2) return emptyList()
        return try {
            val query = """
                query (${'$'}ids: [Int]) {
                  Page(perPage: 50) {
                    media(id_in: ${'$'}ids) {
                      id
                      relations { edges { relationType(version: 2) node { id } } }
                    }
                  }
                }
            """.trimIndent()
            val reply = graphql(null, query, JSONObject().put("ids", JSONArray(want)))
            val arr = reply.json()?.optJSONObject("data")?.optJSONObject("Page")
                ?.optJSONArray("media") ?: return emptyList()
            val pre = HashMap<Int, Int>()
            val seq = HashMap<Int, Int>()
            val inSet = want.toSet()
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                val id = m.optInt("id", 0)
                if (id <= 0) continue
                val edges = m.optJSONObject("relations")?.optJSONArray("edges") ?: continue
                for (e in 0 until edges.length()) {
                    val edge = edges.optJSONObject(e) ?: continue
                    val nid = edge.optJSONObject("node")?.optInt("id", 0) ?: 0
                    if (nid <= 0 || nid !in inSet) continue
                    when (edge.optString("relationType")) {
                        "PREQUEL" -> pre[id] = nid
                        "SEQUEL" -> seq.putIfAbsent(id, nid)
                    }
                }
            }
            val roots = inSet.filter { !pre.containsKey(it) }
            if (roots.size != 1) return emptyList()
            val chain = ArrayList<Int>()
            val seen = HashSet<Int>()
            var cur: Int? = roots.first()
            while (cur != null && seen.add(cur)) {
                chain.add(cur)
                cur = seq[cur]
            }
            chain
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun anilistPush(token: String, match: TrackerMatch, media: TrackerMedia): Result<String> {
        val progress = if (media.movie) 1 else media.episode.coerceAtLeast(1)
        val status = if (completed(media, match.total)) "COMPLETED" else "CURRENT"
        val query = """
            mutation (${'$'}id: Int, ${'$'}progress: Int, ${'$'}status: MediaListStatus) {
              SaveMediaListEntry(mediaId: ${'$'}id, progress: ${'$'}progress, status: ${'$'}status) {
                id
                progress
                status
              }
            }
        """.trimIndent()
        val variables = JSONObject().apply {
            put("id", match.id.toIntOrNull() ?: 0)
            put("progress", progress)
            put("status", status)
        }
        val reply = graphql(token, query, variables)
        reply.graphQlError()?.let { return Result.failure(Exception("AniList: $it")) }
        if (!reply.ok) return Result.failure(Exception(problem(reply, "AniList update")))
        val saved = reply.json()?.optJSONObject("data")?.optJSONObject("SaveMediaListEntry")
        return if (saved == null) {
            Result.failure(Exception("AniList: the update was refused — sign in again."))
        } else {
            Result.success("AniList: ${match.title} — ${doneNote(media, match.total)}")
        }
    }

    // ------------------------------------------------------------------------ MAL

    private fun malHeaders(token: String) =
        mapOf("Authorization" to "Bearer $token", "Accept" to "application/json")

    private suspend fun malMe(token: String): Pair<String, String>? {
        val reply = get("https://api.myanimelist.net/v2/users/@me?fields=id,name", malHeaders(token))
        val o = reply.json() ?: return null
        val name = o.optString("name")
        if (name.isBlank()) return null
        return name to o.optString("id")
    }

    private suspend fun malSearch(token: String, title: String, media: TrackerMedia): List<TrackerMatch> {
        val out = ArrayList<TrackerMatch>()
        val seen = HashSet<Int>()
        val perQuery = ArrayList<String>()
        for (q in searchQueries(title)) {
            val malKind = if (media.manga) "manga" else "anime"
            val url = "https://api.myanimelist.net/v2/" + malKind +
                "?q=${enc(q)}&limit=12&nsfw=true" +
                "&fields=id,title,alternative_titles," + (if (media.manga) "num_chapters" else "num_episodes") + ",start_date,media_type"
            val reply = get(url, malHeaders(token))
            val arr = reply.json()?.optJSONArray("data")
            if (arr == null) {
                perQuery += "\"$q\" http=${reply.code} no-data"
                continue
            }
            val before = out.size
            for (i in 0 until arr.length()) {
                val node = arr.optJSONObject(i)?.optJSONObject("node") ?: continue
                val nid = node.optInt("id", 0)
                if (nid <= 0 || !seen.add(nid)) continue
                val name = node.optString("title")
                val alt = node.optJSONObject("alternative_titles")
                val names = listOfNotNull(name, alt?.optString("en"), alt?.optString("ja"))
                    .filter { it.isNotBlank() } + synopsisTitles(alt)
                val year = node.optString("start_date").take(4).toIntOrNull() ?: 0
                val best = names.map { it to matchScoreAny(title, it, media.year, year) }.maxByOrNull { it.second }
                out.add(
                    TrackerMatch(
                        id = nid.toString(),
                        title = name,
                        total = node.optInt(if (media.manga) "num_chapters" else "num_episodes", 0),
                        category = node.optString("media_type"),
                        score = best?.second ?: 0.0,
                        year = year,
                        matchedVia = best?.first.orEmpty(),
                        english = alt?.optString("en").orEmpty(),
                    )
                )
            }
            perQuery += "\"$q\" http=${reply.code} +${out.size - before}"
        }
        return logSearch("MyAnimeList", media, title, perQuery, out)
    }

    /** MAL's "synonyms" — the other spellings of a title, as a list. */
    private fun synopsisTitles(alt: JSONObject?): List<String> {
        val arr = alt?.optJSONArray("synonyms") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private suspend fun malPush(token: String, match: TrackerMatch, media: TrackerMedia): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("MyAnimeList: bad title id."))
        val watched = if (media.movie) 1 else media.episode.coerceAtLeast(1)
        val status = if (completed(media, match.total)) "completed" else if (media.manga) "reading" else "watching"
        val malField = if (media.manga) "num_chapters_read" else "num_watched_episodes"
        val body = form(
            malField to watched.toString(),
            "status" to status,
        )
        val headers = malHeaders(token) + ("Content-Type" to FORM)
        val reply = sendAny(
            listOf("PATCH", "PUT"),
            "https://api.myanimelist.net/v2/" + (if (media.manga) "manga/" else "anime/") + "$id/my_list_status",
            body,
            headers,
            FORM,
        )
        if (!reply.ok) return Result.failure(Exception(problem(reply, "MyAnimeList update")))
        return Result.success("MyAnimeList: ${match.title} — ${doneNote(media, match.total)}")
    }

    // ---------------------------------------------------------------------- Kitsu

    private fun kitsuHeaders(token: String) =
        mapOf("Authorization" to "Bearer $token", "Accept" to "application/vnd.api+json")

    private suspend fun kitsuMe(token: String): Pair<String, String>? {
        val reply = get("https://kitsu.io/api/edge/users?filter[self]=true", kitsuHeaders(token))
        val first = reply.json()?.optJSONArray("data")?.optJSONObject(0) ?: return null
        val name = first.optJSONObject("attributes")?.optString("name").orEmpty()
            .ifBlank { first.optJSONObject("attributes")?.optString("slug").orEmpty() }
        if (name.isBlank()) return null
        return name to first.optString("id")
    }

    private suspend fun kitsuSearch(token: String, title: String, media: TrackerMedia): List<TrackerMatch> {
        val out = ArrayList<TrackerMatch>()
        val seen = HashSet<String>()
        val perQuery = ArrayList<String>()
        for (q in searchQueries(title)) {
            val url = "https://kitsu.io/api/edge/anime?filter[text]=${enc(q)}&page[limit]=12"
            val reply = get(url, kitsuHeaders(token))
            val arr = reply.json()?.optJSONArray("data")
            if (arr == null) {
                perQuery += "\"$q\" http=${reply.code} no-data"
                continue
            }
            val before = out.size
            for (i in 0 until arr.length()) {
                val node = arr.optJSONObject(i) ?: continue
                val nid = node.optString("id")
                if (nid.isBlank() || !seen.add(nid)) continue
                val attrs = node.optJSONObject("attributes") ?: continue
                val names = (attrs.optJSONObject("titles")?.let { t ->
                    t.keys().asSequence()
                        .mapNotNull { t.optString(it).takeIf { s -> s.isNotBlank() } }
                        .toList()
                } ?: emptyList()) + listOfNotNull(attrs.optString("canonicalTitle").takeIf { it.isNotBlank() })
                val year = attrs.optString("startDate").take(4).toIntOrNull() ?: 0
                val best = names.map { it to matchScoreAny(title, it, media.year, year) }.maxByOrNull { it.second }
                out.add(
                    TrackerMatch(
                        id = nid,
                        title = attrs.optString("canonicalTitle"),
                    total = attrs.optInt("episodeCount", 0),
                    category = attrs.optString("subtype"),
                    score = best?.second ?: 0.0,
                    year = year,
                    )
                )
            }
            perQuery += "\"$q\" http=${reply.code} +${out.size - before}"
        }
        return logSearch("Kitsu", media, title, perQuery, out)
    }

    /**
     * Kitsu's list is a `library-entries` resource, so an update is a PATCH of
     * the existing entry (found by user + anime) or a POST of a new one.
     */
    private suspend fun kitsuPush(
        client: TrackerClient,
        account: TrackerAccount,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val userId = account.userId
        if (userId.isBlank()) {
            return Result.failure(Exception("Kitsu: the account was not identified — sign in again."))
        }
        val watched = if (media.movie) 1 else media.episode.coerceAtLeast(1)
        val status = if (completed(media, match.total)) "completed" else "current"
        val headers = kitsuHeaders(account.token) + ("Content-Type" to JSONAPI)
        val existing = get(
            "https://kitsu.io/api/edge/library-entries" +
                "?filter[userId]=${enc(userId)}&filter[animeId]=${enc(match.id)}&page[limit]=1",
            kitsuHeaders(account.token),
        ).json()?.optJSONArray("data")?.optJSONObject(0)?.optString("id").orEmpty()

        val attributes = JSONObject().apply {
            put("progress", watched)
            put("status", status)
        }
        val payload: String
        val method: String
        val url: String
        if (existing.isNotBlank()) {
            method = "PATCH"
            url = "https://kitsu.io/api/edge/library-entries/$existing"
            payload = JSONObject().apply {
                put(
                    "data",
                    JSONObject().apply {
                        put("id", existing)
                        put("type", "library-entries")
                        put("attributes", attributes)
                    },
                )
            }.toString()
        } else {
            method = "POST"
            url = "https://kitsu.io/api/edge/library-entries"
            payload = JSONObject().apply {
                put(
                    "data",
                    JSONObject().apply {
                        put("type", "library-entries")
                        put("attributes", attributes)
                        put(
                            "relationships",
                            JSONObject().apply {
                                put(
                                    "user",
                                    JSONObject().put(
                                        "data",
                                        JSONObject().put("type", "users").put("id", userId),
                                    ),
                                )
                                put(
                                    "anime",
                                    JSONObject().put(
                                        "data",
                                        JSONObject().put("type", "anime").put("id", match.id),
                                    ),
                                )
                            },
                        )
                    },
                )
            }.toString()
        }
        val reply = send(method, url, payload, headers, JSONAPI)
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Kitsu update")))
        return Result.success("Kitsu: ${match.title} — ${doneNote(media, match.total)}")
    }

    // ------------------------------------------------------------------ Shikimori

    private fun shikimoriHeaders(token: String) =
        mapOf(
            "Authorization" to "Bearer $token",
            "Accept" to "application/json",
            // Shikimori answers 400 to a request whose User-Agent looks like a
            // library's (`okhttp/4.12`); the app's own name is what it asks for.
            "User-Agent" to "Hikari/" + com.hikari.app.BuildConfig.VERSION_NAME,
        )

    private suspend fun shikimoriMe(token: String): Pair<String, String>? {
        val o = get("https://shikimori.one/api/users/whoami", shikimoriHeaders(token)).json() ?: return null
        val name = o.optString("nickname").ifBlank { o.optString("name") }
        if (name.isBlank()) return null
        return name to o.optInt("id", 0).toString()
    }

    private suspend fun shikimoriSearch(title: String, media: TrackerMedia): List<TrackerMatch> {
        val out = ArrayList<TrackerMatch>()
        val seen = HashSet<Int>()
        val perQuery = ArrayList<String>()
        for (q in searchQueries(title)) {
            val url = "https://shikimori.one/api/animes?search=${enc(q)}&limit=12&order=popularity"
            val reply = get(
                url,
                mapOf(
                    "Accept" to "application/json",
                    "User-Agent" to "Hikari/" + com.hikari.app.BuildConfig.VERSION_NAME,
                ),
            )
            val arr = reply.array()
            if (arr == null) {
                perQuery += "\"$q\" http=${reply.code} no-array"
                continue
            }
            val before = out.size
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val nid = o.optInt("id", 0)
                if (nid <= 0 || !seen.add(nid)) continue
                val names = listOfNotNull(
                    o.optString("name").takeIf { it.isNotBlank() },
                    o.optString("russian").takeIf { it.isNotBlank() },
                )
                val year = o.optString("aired_on").take(4).toIntOrNull() ?: 0
                val best = names.map { it to matchScoreAny(title, it, media.year, year) }.maxByOrNull { it.second }
                out.add(
                    TrackerMatch(
                        id = nid.toString(),
                        title = names.firstOrNull().orEmpty(),
                        total = o.optInt("episodes", 0),
                        category = o.optString("kind"),
                        score = best?.second ?: 0.0,
                        year = year,
                    )
                )
            }
            perQuery += "\"$q\" http=${reply.code} +${out.size - before}"
        }
        return logSearch("Shikimori", media, title, perQuery, out)
    }

    private suspend fun shikimoriPush(
        token: String,
        userId: String,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val targetId = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Shikimori: bad title id."))
        val headers = shikimoriHeaders(token) + ("Content-Type" to "application/json")
        val watched = if (media.movie) 1 else media.episode.coerceAtLeast(1)
        val status = if (completed(media, match.total)) "completed" else "watching"
        // Find this user's rate first: Shikimori's list is a collection of
        // `user_rate`s and POSTing a second rate for the same title is refused.
        val existing = runCatching {
            get(
                "https://shikimori.one/api/v2/user_rates?user_id=0&target_id=$targetId&target_type=Anime",
                shikimoriHeaders(token),
            ).array()
        }.getOrNull()
        val rateId = existing?.optJSONObject(0)?.optInt("id", 0) ?: 0
        val rate = JSONObject().apply {
            put("target_id", targetId)
            put("target_type", "Anime")
            put("status", status)
            put("episodes", watched)
            put("score", 0)
        }
        val reply = if (rateId > 0) {
            send(
                "PATCH",
                "https://shikimori.one/api/v2/user_rates/$rateId",
                JSONObject().put("user_rate", rate).toString(),
                headers,
            )
        } else {
            rate.put("user_id", userId.toIntOrNull() ?: 0)
            post(
                "https://shikimori.one/api/v2/user_rates",
                JSONObject().put("user_rate", rate).toString(),
                headers,
            )
        }
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Shikimori update")))
        return Result.success("Shikimori: ${match.title} — ${doneNote(media, match.total)}")
    }

    // ---------------------------------------------------------------------- Simkl

    private fun simklHeaders(clientId: String, token: String) = mapOf(
        "Authorization" to "Bearer $token",
        "simkl-api-key" to clientId,
        "Content-Type" to "application/json",
    )

    private suspend fun simklMe(clientId: String, token: String): Pair<String, String>? {
        // Settings is a POST on Simkl's API (an oddity of theirs, but it is the
        // documented call) — see the CloudStream client this was verified against.
        val reply = post("https://api.simkl.com/users/settings", "", simklHeaders(clientId, token))
        val o = reply.json() ?: return null
        val name = o.optJSONObject("user")?.optString("name").orEmpty()
        if (name.isBlank()) return null
        return name to (o.optJSONObject("account")?.optInt("id", 0)?.toString() ?: "")
    }

    private suspend fun simklSearch(clientId: String, title: String, media: TrackerMedia): List<TrackerMatch> {
        val paths = buildList {
            add("anime")
            if (media.movie) add("movie") else add("tv")
            if (media.movie) add("tv") else add("movie")
        }
        val out = ArrayList<TrackerMatch>()
        val seen = HashSet<String>()
        val perQuery = ArrayList<String>()
        for (query in searchQueries(title)) {
            for (path in paths) {
                val reply = get(
                    "https://api.simkl.com/search/$path?client_id=${enc(clientId)}&q=${enc(query)}&extended=full",
                    mapOf("simkl-api-key" to clientId, "Accept" to "application/json"),
                )
                val arr = reply.array()
                if (arr == null) {
                    perQuery += "\"$query\"/$path http=${reply.code} no-array"
                    continue
                }
                val before = out.size
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optJSONObject("ids")?.optInt("simkl", 0) ?: 0
                    if (id <= 0 || !seen.add(id.toString())) continue
                    val name = o.optString("title")
                    val year = o.optInt("year", 0)
                    val altNames = buildList {
                        o.optString("original_title").takeIf { it.isNotBlank() }?.let { add(it) }
                        o.optJSONArray("aliases")?.let { arr ->
                            for (a in 0 until arr.length()) {
                                arr.optString(a).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    val bestScore = (listOf(name) + altNames)
                        .filter { it.isNotBlank() }
                        .map { it to matchScoreAny(title, it, media.year, year) }
                        .maxByOrNull { it.second }
                    out.add(
                        TrackerMatch(
                            id = id.toString(),
                            title = name,
                            total = o.optInt("total_episodes", o.optInt("ep_count", 0)),
                            // The path the result came from is what tells the push
                            // which Simkl collection to write into.
                            category = if (path == "anime") "anime" else o.optString("type", path),
                            score = bestScore?.second ?: 0.0,
                            year = year,
                            matchedVia = bestScore?.first.orEmpty(),
                        )
                    )
                }
                perQuery += "\"$query\"/$path http=${reply.code} +${out.size - before}"
            }
        }
        return logSearch("Simkl", media, title, perQuery, out)
    }

    private suspend fun simklPush(
        clientId: String,
        token: String,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Simkl: bad title id."))
        val headers = simklHeaders(clientId, token)
        val ids = JSONObject().put("simkl", id)
        val payload: JSONObject
        if (media.movie) {
            payload = JSONObject().apply { put("movies", JSONArray().put(JSONObject().put("ids", ids))) }
        } else if (match.category == "anime") {
            // Simkl's anime form lists episodes directly under the title.
            payload = JSONObject().apply {
                put(
                    "anime",
                    JSONArray().put(
                        JSONObject().apply {
                            put("ids", ids)
                            put(
                                "episodes",
                                JSONArray().put(JSONObject().put("number", media.episode.coerceAtLeast(1))),
                            )
                        }
                    ),
                )
            }
        } else {
            val season = media.season.coerceAtLeast(1)
            payload = JSONObject().apply {
                put(
                    "shows",
                    JSONArray().put(
                        JSONObject().apply {
                            put("ids", ids)
                            put(
                                "seasons",
                                JSONArray().put(
                                    JSONObject().apply {
                                        put("number", season)
                                        put(
                                            "episodes",
                                            JSONArray().put(
                                                JSONObject().put("number", media.episode.coerceAtLeast(1))
                                            ),
                                        )
                                    }
                                ),
                            )
                        }
                    ),
                )
            }
        }
        var reply = post("https://api.simkl.com/sync/history", payload.toString(), headers)
        if (!reply.ok && match.category == "anime" && media.episode > 0) {
            val alternate = JSONObject().apply {
                put(
                    "shows",
                    JSONArray().put(
                        JSONObject().apply {
                            put("ids", ids)
                            put(
                                "seasons",
                                JSONArray().put(
                                    JSONObject().apply {
                                        put("number", media.season.coerceAtLeast(1))
                                        put(
                                            "episodes",
                                            JSONArray().put(
                                                JSONObject().put("number", media.episode.coerceAtLeast(1))
                                            ),
                                        )
                                    }
                                ),
                            )
                        }
                    ),
                )
            }
            reply = post("https://api.simkl.com/sync/history", alternate.toString(), headers)
        }
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Simkl update")))
        return Result.success("Simkl: ${match.title} — ${doneNote(media, match.total)}")
    }

    // ---------------------------------------------------------------------- Trakt

    private fun traktHeaders(clientId: String, token: String?): Map<String, String> {
        val h = HashMap<String, String>()
        h["trakt-api-key"] = clientId
        h["trakt-api-version"] = "2"
        h["Content-Type"] = "application/json"
        if (!token.isNullOrBlank()) h["Authorization"] = "Bearer $token"
        return h
    }

    private suspend fun traktMe(clientId: String, token: String): Pair<String, String>? {
        val o = get("https://api.trakt.tv/users/me", traktHeaders(clientId, token)).json() ?: return null
        val name = o.optString("username")
        if (name.isBlank()) return null
        // Trakt's per-user ids are text (a `slug` and a `uuid`), not numbers.
        return name to o.optJSONObject("ids")?.optString("slug").orEmpty()
    }

    private suspend fun traktSearch(
        clientId: String,
        token: String,
        title: String,
        media: TrackerMedia,
    ): List<TrackerMatch> {
        // Trakt keeps films and series apart, and its search is per kind — which
        // is why the player's own type is what picks the endpoint here.
        val kinds = if (media.movie) listOf("movie", "show") else listOf("show", "movie")
        val out = ArrayList<TrackerMatch>()
        val seen = HashSet<String>()
        val perQuery = ArrayList<String>()
        for (query in searchQueries(title)) {
            for (kind in kinds) {
                val reply = get(
                    "https://api.trakt.tv/search/$kind?query=${enc(query)}&limit=12&extended=full",
                    traktHeaders(clientId, token),
                )
                val arr = reply.array()
                if (arr == null) {
                    perQuery += "\"$query\"/$kind http=${reply.code} no-array"
                    continue
                }
                val before = out.size
                for (i in 0 until arr.length()) {
                    val entry = arr.optJSONObject(i) ?: continue
                    val node = entry.optJSONObject(kind) ?: continue
                    val tid = node.optJSONObject("ids")?.optInt("trakt", 0) ?: 0
                    if (tid <= 0 || !seen.add(kind + tid)) continue
                    val name = node.optString("title")
                    val year = node.optInt("year", 0)
                    // Same multi-spelling scoring as Simkl above: a Spanish
                    // title against the English entry must still match.
                    val traktAlt = buildList {
                        node.optString("original_title").takeIf { it.isNotBlank() && !isNullWord(it) }?.let { add(it) }
                        node.optJSONArray("aliases")?.let { arr ->
                            for (a in 0 until arr.length()) {
                                val entry = arr.opt(a)
                                val text = when (entry) {
                                    is String -> entry
                                    is JSONObject -> entry.optString("title")
                                    else -> ""
                                }
                                text.takeIf { it.isNotBlank() && !isNullWord(it) }?.let { add(it) }
                            }
                        }
                    }
                    val traktScore = (listOf(name) + traktAlt)
                        .filter { it.isNotBlank() }
                        .maxOfOrNull { matchScoreAny(title, it, media.year, year) } ?: 0.0
                    out.add(
                        TrackerMatch(
                            id = tid.toString(),
                            title = name,
                            total = node.optInt("aired_episodes", 0),
                            category = kind,
                            score = traktScore,
                            year = year,
                        )
                    )
                }
                perQuery += "\"$query\"/$kind http=${reply.code} +${out.size - before}"
            }
        }
        return logSearch("Trakt", media, title, perQuery, out)
    }

    private suspend fun traktPush(
        clientId: String,
        token: String,
        match: TrackerMatch,
        media: TrackerMedia,
    ): Result<String> {
        val id = match.id.toIntOrNull()
            ?: return Result.failure(Exception("Trakt: bad title id."))
        val ids = JSONObject().put("trakt", id)
        val payload: JSONObject = if (media.movie || match.category == "movie") {
            JSONObject().apply { put("movies", JSONArray().put(JSONObject().put("ids", ids))) }
        } else {
            JSONObject().apply {
                put(
                    "shows",
                    JSONArray().put(
                        JSONObject().apply {
                            put("ids", ids)
                            put(
                                "seasons",
                                JSONArray().put(
                                    JSONObject().apply {
                                        put("number", media.season.coerceAtLeast(1))
                                        put(
                                            "episodes",
                                            JSONArray().put(
                                                JSONObject().put("number", media.episode.coerceAtLeast(1))
                                            ),
                                        )
                                    }
                                ),
                            )
                        }
                    ),
                )
            }
        }
        val reply = post("https://api.trakt.tv/sync/history", payload.toString(), traktHeaders(clientId, token))
        if (!reply.ok) return Result.failure(Exception(problem(reply, "Trakt update")))
        return Result.success("Trakt: ${match.title} — ${doneNote(media, match.total)}")
    }

    /** Kitsu's JSON:API media type, which is not the plain JSON one. */
    private const val FORM = "application/x-www-form-urlencoded"
    private const val JSONAPI = "application/vnd.api+json"
}
