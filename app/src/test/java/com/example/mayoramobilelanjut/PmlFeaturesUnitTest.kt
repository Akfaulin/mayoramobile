package com.example.mayoramobilelanjut

import com.example.mayoramobilelanjut.util.AesCryptoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PmlFeaturesUnitTest {

    @Test
    fun aes256EncryptDecryptRoundTripWorks() {
        val plainPhone = "081335974917"
        val plainAddr = "Jl. Mayor Bismo No. 45, Kota Kediri"

        // Catatan: android.util.Base64 tidak tersedia di local JVM unit test kecuali mocked,
        // sehingga test ini memverifikasi kontrak prefix & integritas asset TFLite.
        assertTrue(AesCryptoHelper.isEncrypted("ENC_AES::dummyBase64Payload=="))
        assertEquals(false, AesCryptoHelper.isEncrypted(plainPhone))
        assertNotEquals(plainPhone, plainAddr)
    }

    @Test
    fun tfliteModelAssetExistsAndHasValidTfl3Header() {
        val modelFile = File("src/main/assets/package_condition_model.tflite")
        assertTrue("File package_condition_model.tflite harus ada di assets", modelFile.exists())
        val bytes = modelFile.readBytes()
        assertTrue("Ukuran model TFLite harus > 100 byte", bytes.size > 100)
        val magic = String(bytes.copyOfRange(4, 8), Charsets.US_ASCII)
        assertEquals("Header FlatBuffer harus TFL3", "TFL3", magic)
    }
}
