import com.orbion.vpn.motor.LicencaRegras
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

fun main() {
    val par = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
    val texto = "FDS2|orbion|ABCD|2026-12-01|prazo|2026-12-30"
    repeat(200) {
        val bruto = Signature.getInstance("SHA256withECDSAinP1363Format").run {
            initSign(par.private); update(texto.toByteArray()); sign()
        }
        val a = Base64.getUrlEncoder().withoutPadding().encodeToString(bruto)
        check(LicencaRegras.confere(texto, a, par.public)) { "assinatura boa recusada" }
        check(!LicencaRegras.confere(texto + "9", a, par.public)) { "texto alterado aceito" }
        check(!LicencaRegras.confere(texto, a, LicencaRegras.chaveDaFortaleza())) { "chave errada aceita" }
    }
    val h = 3_600_000L
    val agora = 1_000 * h
    check(LicencaRegras.precisaConferir(agora, 0L, 0L))
    check(!LicencaRegras.precisaConferir(agora, agora - h, 0L))
    check(LicencaRegras.precisaConferir(agora, agora - 6 * h, 0L))
    check(LicencaRegras.precisaConferir(agora, agora - h, agora + 2 * h))
    check(!LicencaRegras.precisaConferir(agora, agora - h, agora + 48 * h))
    println("licenca: testes ok")
}
