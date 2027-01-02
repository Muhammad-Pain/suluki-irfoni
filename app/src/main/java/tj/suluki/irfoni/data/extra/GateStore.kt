package tj.suluki.irfoni.data.extra

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.math.BigInteger
import java.security.MessageDigest

/**
 * The hidden door. Until the phone is registered the app is only «Тасбеҳи зинда»; the star in its corner, touched 21 times,
 * asks for the ID of the phone, and then «Сулуки Ирфонӣ» opens. This keeps the app modest; it is not a lock against experts.
 */
class GateStore(context: Context) {
    // not in the backup of the phone: after a new installation the door is closed again
    private val file = File(context.applicationContext.noBackupFilesDir, "gate")

    /** Eight digits that belong to this phone and stay the same after a new installation. */
    @SuppressLint("HardwareIds")
    val id: String = run {
        val raw = Settings.Secure.getString(context.applicationContext.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val sum = MessageDigest.getInstance("SHA-256").digest("tasbeh:$raw".toByteArray())
        BigInteger(1, sum).mod(BigInteger.valueOf(100_000_000L)).toString().padStart(8, '0')
    }

    private val _open = MutableStateFlow(runCatching { file.readText().trim() == id }.getOrDefault(false))
    val open: StateFlow<Boolean> = _open.asStateFlow()

    /** Registers the phone when [typed] is its ID. */
    fun register(typed: String): Boolean {
        if (digits(typed) != id) return false
        runCatching { file.writeText(id) }
        _open.value = true
        return true
    }

    /** Only the tasbih is left again; nothing that was counted is lost. */
    fun hide() {
        file.delete()
        _open.value = false
    }

    companion object {
        fun digits(s: String): String = s.mapNotNull { it.digitToIntOrNull() }.joinToString("")
        fun spaced(id: String): String = id.chunked(4).joinToString(" ")
    }
}
