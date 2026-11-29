package com.orbion.vpn.motor

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.Base64

/** Regras da licença sem nada do Android, para poderem ser testadas sozinhas. */
object LicencaRegras {
    private const val X = "yBHKjFLZZJzoY1l490yRD3ru9ROE03gS9C3XH0Gb0v4"
    private const val Y = "-sa1VYlT3Fvxhh9fJEaav3VO69vM5qiiJ3yE5io-AJw"
    private const val SEIS_HORAS = 6 * 3_600_000L
    private const val UM_DIA = 24 * 3_600_000L
    private const val QUINZE_MIN = 15 * 60_000L

    val NEGADAS = setOf("vencida", "bloqueada", "teste_acabou", "sem_licenca")

    /** De 6 em 6 horas; a cada 15 min no último dia (para pegar a renovação antes de desligar). */
    fun precisaConferir(agora: Long, ultima: Long, vence: Long): Boolean {
        val intervalo = if (vence > 1L && vence - agora < UM_DIA) QUINZE_MIN else SEIS_HORAS
        return ultima <= 0L || Math.abs(agora - ultima) >= intervalo
    }

    fun chaveDaFortaleza(): PublicKey {
        val parametros = AlgorithmParameters.getInstance("EC")
        parametros.init(ECGenParameterSpec("secp256r1"))
        val curva = parametros.getParameterSpec(ECParameterSpec::class.java)
        val d = Base64.getUrlDecoder()
        val ponto = ECPoint(BigInteger(1, d.decode(X)), BigInteger(1, d.decode(Y)))
        return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(ponto, curva))
    }

    /** [assinatura] em base64url, 64 bytes r||s (o formato do servidor). */
    fun confere(texto: String, assinatura: String, chave: PublicKey): Boolean = try {
        val bruto = Base64.getUrlDecoder().decode(assinatura.trimEnd('='))
        require(bruto.size == 64)
        val corpo = inteiroDer(bruto.copyOfRange(0, 32)) + inteiroDer(bruto.copyOfRange(32, 64))
        val der = byteArrayOf(0x30, corpo.size.toByte()) + corpo
        Signature.getInstance("SHA256withECDSA").run {
            initVerify(chave)
            update(texto.toByteArray(Charsets.UTF_8))
            verify(der)
        }
    } catch (_: Exception) {
        false
    }

    private fun inteiroDer(b: ByteArray): ByteArray {
        val v = BigInteger(1, b).toByteArray()
        return byteArrayOf(0x02, v.size.toByte()) + v
    }
}
