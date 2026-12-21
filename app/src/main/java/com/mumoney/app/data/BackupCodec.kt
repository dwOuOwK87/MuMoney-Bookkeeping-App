package com.mumoney.app.data

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val exportedAt: Long,
    val appVersion: String,
    val appearanceMode: AppearanceMode,
    val activeLedgerId: Long?,
    val ledgers: List<Ledger>,
    val categories: List<Category>,
    val entries: List<Entry>,
    val templates: List<TransactionTemplate> = emptyList(),
)

data class BackupSummary(
    val exportedAt: Long,
    val ledgerCount: Int,
    val categoryCount: Int,
    val entryCount: Int,
    val templateCount: Int,
    val encrypted: Boolean,
)

fun BackupSnapshot.toSummary(encrypted: Boolean): BackupSummary = BackupSummary(
    exportedAt = exportedAt,
    ledgerCount = ledgers.size,
    categoryCount = categories.size,
    entryCount = entries.size,
    templateCount = templates.size,
    encrypted = encrypted,
)

class BackupFormatException(message: String) : IllegalArgumentException(message)

/** Optional password protection using PBKDF2-HMAC-SHA256 and AES-256-GCM. */
object BackupCrypto {
    private val MAGIC = "MUMONEY-ENC-V1\n".toByteArray(StandardCharsets.US_ASCII)
    private const val ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun isEncrypted(data: ByteArray): Boolean =
        data.size >= MAGIC.size && data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)

    fun encrypt(plain: ByteArray, password: String): ByteArray {
        require(password.isNotEmpty()) { "Password must not be empty" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt, ITERATIONS)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val ciphertext = cipher.doFinal(plain)
            return ByteBuffer.allocate(MAGIC.size + 4 + 1 + 1 + SALT_BYTES + IV_BYTES + ciphertext.size)
                .put(MAGIC)
                .putInt(ITERATIONS)
                .put(SALT_BYTES.toByte())
                .put(IV_BYTES.toByte())
                .put(salt)
                .put(iv)
                .put(ciphertext)
                .array()
        } finally {
            key.fill(0)
        }
    }

    fun decrypt(data: ByteArray, password: String): ByteArray {
        if (!isEncrypted(data)) throw BackupFormatException("这不是加密的 MuMoney 备份文件")
        require(password.isNotEmpty()) { "Password must not be empty" }
        val buffer = ByteBuffer.wrap(data, MAGIC.size, data.size - MAGIC.size)
        val iterations = buffer.int
        val saltLength = buffer.get().toInt() and 0xFF
        val ivLength = buffer.get().toInt() and 0xFF
        if (iterations !in 10_000..1_000_000 || saltLength !in 8..64 || ivLength !in 12..16) {
            throw BackupFormatException("备份文件头已损坏")
        }
        if (buffer.remaining() <= saltLength + ivLength) throw BackupFormatException("备份文件不完整")
        val salt = ByteArray(saltLength).also(buffer::get)
        val iv = ByteArray(ivLength).also(buffer::get)
        val ciphertext = ByteArray(buffer.remaining()).also(buffer::get)
        val key = deriveKey(password, salt, iterations)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(ciphertext)
        } finally {
            key.fill(0)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

object BackupCodec {
    private const val FORMAT = "mumoney-backup"
    private const val FORMAT_VERSION = 1

    fun encode(snapshot: BackupSnapshot, password: String? = null): ByteArray {
        val json = encodeJson(snapshot).toByteArray(StandardCharsets.UTF_8)
        return if (password.isNullOrEmpty()) json else BackupCrypto.encrypt(json, password)
    }

    /** Throws [BackupFormatException] for invalid or unsupported files, and AEAD errors for a wrong password. */
    fun decode(data: ByteArray, password: String? = null): BackupSnapshot {
        val plain = if (BackupCrypto.isEncrypted(data)) {
            if (password.isNullOrEmpty()) throw BackupFormatException("这个备份需要密码才能打开")
            BackupCrypto.decrypt(data, password)
        } else {
            data
        }
        val text = String(plain, StandardCharsets.UTF_8)
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            throw BackupFormatException("这不是有效的 MuMoney 备份文件")
        }
        if (root.optString("format") != FORMAT) {
            throw BackupFormatException("这不是 MuMoney 备份文件")
        }
        val version = root.optInt("version", -1)
        if (version != FORMAT_VERSION) {
            throw BackupFormatException(
                if (version > FORMAT_VERSION) "这个备份来自更新版本的 MuMoney，当前版本暂不支持"
                else "备份文件版本无效",
            )
        }

        val ledgers = root.getJSONArray("ledgers").mapObjects { item ->
            val code = item.getString("currencyCode")
            val currency = Currency.entries.firstOrNull { it.code == code }
                ?: throw BackupFormatException("备份中包含不支持的币种：$code")
            Ledger(
                id = item.getLong("id"),
                name = item.getString("name").trim(),
                currency = currency,
                colorIndex = item.getInt("colorIndex"),
                createdAt = item.getLong("createdAt"),
            )
        }
        val categories = root.getJSONArray("categories").mapObjects { item ->
            Category(
                id = item.getLong("id"),
                name = item.getString("name").trim(),
                type = parseEntryType(item.getString("type")),
                emoji = item.optString("emoji", ""),
                tintIndex = item.getInt("tintIndex"),
                isSystem = item.optBoolean("isSystem", false),
                sortOrder = item.getInt("sortOrder"),
            )
        }
        val entries = root.getJSONArray("entries").mapObjects { item ->
            Entry(
                id = item.getLong("id"),
                ledgerId = item.getLong("ledgerId"),
                type = parseEntryType(item.getString("type")),
                amountCents = item.getLong("amountCents"),
                categoryId = item.getLong("categoryId"),
                note = item.optString("note", ""),
                occurredAt = item.getLong("occurredAt"),
                createdAt = item.getLong("createdAt"),
            )
        }
        val templates = root.optJSONArray("templates")?.mapObjects { item ->
            TransactionTemplate(
                id = item.getLong("id"),
                name = item.getString("name").trim(),
                ledgerId = item.getLong("ledgerId"),
                type = parseEntryType(item.getString("type")),
                amountCents = item.getLong("amountCents"),
                categoryId = item.getLong("categoryId"),
                note = item.optString("note", ""),
                frequency = parseFrequency(item.getString("frequency")),
                nextDueAt = if (item.isNull("nextDueAt")) null else item.optLong("nextDueAt").takeIf { it > 0L },
                anchorDay = if (item.isNull("anchorDay")) null else item.optInt("anchorDay").takeIf { it > 0 },
                anchorMonth = if (item.isNull("anchorMonth")) null else item.optInt("anchorMonth").takeIf { it > 0 },
                createdAt = item.optLong("createdAt", 0L),
            )
        }.orEmpty()

        validate(ledgers, categories, entries, templates)
        val appearance = AppearanceMode.entries.firstOrNull {
            it.name == root.optString("appearanceMode", AppearanceMode.SYSTEM.name)
        } ?: AppearanceMode.SYSTEM
        val activeLedgerId = if (root.isNull("activeLedgerId")) null else root.optLong("activeLedgerId").takeIf { it > 0L }
        return BackupSnapshot(
            exportedAt = root.optLong("exportedAt", 0L),
            appVersion = root.optString("appVersion", "1.0.0"),
            appearanceMode = appearance,
            activeLedgerId = activeLedgerId?.takeIf { id -> ledgers.any { it.id == id } },
            ledgers = ledgers,
            categories = categories,
            entries = entries,
            templates = templates,
        )
    }

    private fun encodeJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", FORMAT_VERSION)
        root.put("exportedAt", snapshot.exportedAt)
        root.put("appVersion", snapshot.appVersion)
        root.put("appearanceMode", snapshot.appearanceMode.name)
        root.put("activeLedgerId", snapshot.activeLedgerId ?: JSONObject.NULL)
        root.put(
            "ledgers",
            JSONArray().apply {
                snapshot.ledgers.forEach { ledger ->
                    put(
                        JSONObject()
                            .put("id", ledger.id)
                            .put("name", ledger.name)
                            .put("currencyCode", ledger.currency.code)
                            .put("colorIndex", ledger.colorIndex)
                            .put("createdAt", ledger.createdAt),
                    )
                }
            },
        )
        root.put(
            "categories",
            JSONArray().apply {
                snapshot.categories.forEach { category ->
                    put(
                        JSONObject()
                            .put("id", category.id)
                            .put("name", category.name)
                            .put("type", category.type.name)
                            .put("emoji", category.emoji)
                            .put("tintIndex", category.tintIndex)
                            .put("isSystem", category.isSystem)
                            .put("sortOrder", category.sortOrder),
                    )
                }
            },
        )
        root.put(
            "entries",
            JSONArray().apply {
                snapshot.entries.forEach { entry ->
                    put(
                        JSONObject()
                            .put("id", entry.id)
                            .put("ledgerId", entry.ledgerId)
                            .put("type", entry.type.name)
                            .put("amountCents", entry.amountCents)
                            .put("categoryId", entry.categoryId)
                            .put("note", entry.note)
                            .put("occurredAt", entry.occurredAt)
                            .put("createdAt", entry.createdAt),
                    )
                }
            },
        )
        root.put(
            "templates",
            JSONArray().apply {
                snapshot.templates.forEach { template ->
                    put(
                        JSONObject()
                            .put("id", template.id)
                            .put("name", template.name)
                            .put("ledgerId", template.ledgerId)
                            .put("type", template.type.name)
                            .put("amountCents", template.amountCents)
                            .put("categoryId", template.categoryId)
                            .put("note", template.note)
                            .put("frequency", template.frequency.name)
                            .put("nextDueAt", template.nextDueAt ?: JSONObject.NULL)
                            .put("anchorDay", template.anchorDay ?: JSONObject.NULL)
                            .put("anchorMonth", template.anchorMonth ?: JSONObject.NULL)
                            .put("createdAt", template.createdAt),
                    )
                }
            },
        )
        return root.toString(2)
    }

    private fun validate(
        ledgers: List<Ledger>,
        categories: List<Category>,
        entries: List<Entry>,
        templates: List<TransactionTemplate>,
    ) {
        if (ledgers.isEmpty()) throw BackupFormatException("备份中没有账本")
        if (categories.isEmpty()) throw BackupFormatException("备份中没有分类")
        if (ledgers.any { it.id <= 0L || it.name.isBlank() } || ledgers.map { it.id }.distinct().size != ledgers.size) {
            throw BackupFormatException("备份中的账本数据无效")
        }
        if (categories.any { it.id <= 0L || it.name.isBlank() } || categories.map { it.id }.distinct().size != categories.size) {
            throw BackupFormatException("备份中的分类数据无效")
        }
        if (entries.any { it.id <= 0L || it.amountCents <= 0L || it.occurredAt <= 0L } || entries.map { it.id }.distinct().size != entries.size) {
            throw BackupFormatException("备份中的账目数据无效")
        }
        val ledgerIds = ledgers.mapTo(mutableSetOf()) { it.id }
        val categoryIds = categories.mapTo(mutableSetOf()) { it.id }
        if (entries.any { it.ledgerId !in ledgerIds || it.categoryId !in categoryIds }) {
            throw BackupFormatException("备份中的账目引用了不存在的账本或分类")
        }
        if (templates.any { it.id <= 0L || it.name.isBlank() || it.amountCents <= 0L } || templates.map { it.id }.distinct().size != templates.size) {
            throw BackupFormatException("备份中的模板数据无效")
        }
        if (templates.any { it.ledgerId !in ledgerIds || it.categoryId !in categoryIds }) {
            throw BackupFormatException("备份中的模板引用了不存在的账本或分类")
        }
        if (templates.any { it.frequency != RecurrenceFrequency.NONE && it.nextDueAt == null }) {
            throw BackupFormatException("备份中的周期模板缺少下次记账日期")
        }
    }

    private fun parseEntryType(value: String): EntryType =
        EntryType.entries.firstOrNull { it.name == value }
            ?: throw BackupFormatException("备份中包含未知的收支类型：$value")

    private fun parseFrequency(value: String): RecurrenceFrequency =
        RecurrenceFrequency.entries.firstOrNull { it.name == value }
            ?: throw BackupFormatException("备份中包含未知的周期类型：$value")

    private inline fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
        List(length()) { index -> transform(getJSONObject(index)) }
}
