package com.mumoney.app.data

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    @Test
    fun encryptedBackup_roundTripsUtf8Content() {
        val plain = "{\"note\":\"午餐与咖啡 ☕\",\"amount\":12345}".toByteArray(StandardCharsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(plain, "correct horse")

        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertFalse(plain.contentEquals(encrypted))
        assertArrayEquals(plain, BackupCrypto.decrypt(encrypted, "correct horse"))
    }

    @Test
    fun wrongPassword_cannotDecryptBackup() {
        val encrypted = BackupCrypto.encrypt("private ledger".toByteArray(), "right-password")

        assertThrows(GeneralSecurityException::class.java) {
            BackupCrypto.decrypt(encrypted, "wrong-password")
        }
    }

    @Test
    fun encryption_usesFreshSaltAndIvForEachExport() {
        val plain = "same content".toByteArray()

        val first = BackupCrypto.encrypt(plain, "password")
        val second = BackupCrypto.encrypt(plain, "password")

        assertFalse(first.contentEquals(second))
        assertArrayEquals(plain, BackupCrypto.decrypt(first, "password"))
        assertArrayEquals(plain, BackupCrypto.decrypt(second, "password"))
    }

    @Test
    fun plainJson_isNotMistakenForEncryptedBackup() {
        assertFalse(BackupCrypto.isEncrypted("{\"format\":\"mumoney-backup\"}".toByteArray()))
    }
}
