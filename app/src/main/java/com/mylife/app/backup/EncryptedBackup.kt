package com.mylife.app.backup

import android.content.Context
import androidx.sqlite.db.SimpleSQLiteQuery
import com.mylife.app.data.AppDatabase
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** نسخة احتياطية مشفرة (AES-256-GCM) بكلمة سر من المستخدم. الاستعادة تحتاج إعادة تشغيل التطبيق. */
object EncryptedBackup {
    private val MAGIC = "MLB1".toByteArray()
    private fun key(pw: CharArray, salt: ByteArray) = SecretKeySpec(
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pw, salt, 120_000, 256)).encoded, "AES")

    fun export(ctx: Context, pw: CharArray, out: File) {
        AppDatabase.get(ctx).openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).use { it.moveToFirst() }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key(pw, salt), GCMParameterSpec(128, iv)) }
        out.outputStream().use { o ->
            o.write(MAGIC); o.write(salt); o.write(iv)
            CipherOutputStream(o, c).use { co -> ctx.getDatabasePath("mylife.db").inputStream().use { it.copyTo(co) } }
        }
    }

    /** يرمي استثناء لو كلمة السر خاطئة أو الملف تالف (GCM يتحقق من السلامة). */
    fun import(ctx: Context, pw: CharArray, input: File) {
        val tmp = File(ctx.cacheDir, "restore.db")
        input.inputStream().use { i ->
            val magic = ByteArray(4).also { i.read(it) }
            require(magic.contentEquals(MAGIC)) { "ملف غير صالح" }
            val salt = ByteArray(16).also { i.read(it) }; val iv = ByteArray(12).also { i.read(it) }
            val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key(pw, salt), GCMParameterSpec(128, iv)) }
            CipherInputStream(i, c).use { ci -> tmp.outputStream().use { ci.copyTo(it) } }
        }
        AppDatabase.get(ctx).close()
        val db = ctx.getDatabasePath("mylife.db")
        File(db.path + "-wal").delete(); File(db.path + "-shm").delete()
        tmp.copyTo(db, overwrite = true); tmp.delete()
    }
}
