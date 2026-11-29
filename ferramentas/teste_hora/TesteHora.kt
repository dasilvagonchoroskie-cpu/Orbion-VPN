import com.orbion.vpn.motor.HoraSegura
import kotlin.system.exitProcess

private var falhas = 0
private fun conf(nome: String, veio: Long, esperado: Long) {
    println((if (veio == esperado) "OK    " else "FALHA ") + nome + if (veio == esperado) "" else " veio=$veio esperado=$esperado")
    if (veio != esperado) falhas++
}

fun main() {
    val dia = 86_400_000L
    val hora = 3_600_000L
    val t = 1_800_000_000_000L
    val servidor = HoraSegura.doServidor(t, 10_000L, 5)

    conf("data atrasada nao volta o tempo", HoraSegura.avancar(servidor, t - 30 * dia, 10_000L + hora, 5).hora, t + hora)
    conf("data adiantada e ignorada com a hora do servidor", HoraSegura.avancar(servidor, t + 90 * dia, 10_000L + hora, 5).hora, t + hora)
    conf("celular dormindo: cronometro conta", HoraSegura.avancar(servidor, t, 10_000L + 3 * dia, 5).hora, t + 3 * dia)

    val atrasado = HoraSegura.avancar(servidor, t - 30 * dia, 5_000L, 6)
    conf("reiniciou com data atrasada", atrasado.hora, t + 5_000L)
    conf("depois do reinicio o tempo continua andando", HoraSegura.avancar(atrasado, t - 30 * dia, 5_000L + 2 * hora, 6).hora, t + 5_000L + 2 * hora)
    conf("reiniciou com data certa", HoraSegura.avancar(servidor, t + 10 * dia, 5_000L, 6).hora, t + 10 * dia)

    var m = servidor
    for (b in 6..25) {
        m = HoraSegura.avancar(m, t - 30 * dia, 1_000L, b)
        m = HoraSegura.avancar(m, t - 30 * dia, 1_000L + hora, b)
    }
    conf("20 reinicios com data atrasada ainda somam o tempo ligado", m.hora, t + 20 * (hora + 1_000L))

    conf("mesmo contador de boot, cronometro menor = reiniciou", HoraSegura.avancar(servidor, t - dia, 2_000L, 5).hora, t + 2_000L)
    conf("primeira vez usa a data do celular", HoraSegura.avancar(null, t, 100L, 1).hora, t)
    val semServidor = HoraSegura.avancar(null, t, 100L, 1)
    conf("sem servidor, data adiantada vale", HoraSegura.avancar(semServidor, t + dia, 200L, 1).hora, t + dia)
    conf("sem servidor, data atrasada nao volta", HoraSegura.avancar(semServidor, t - dia, 100L + hora, 1).hora, t + hora)
    val errada = HoraSegura.avancar(servidor, t + 90 * dia, 5_000L, 6)
    conf("servidor corrige data adiantada", HoraSegura.doServidor(t + dia, 6_000L, errada.boot).hora, t + dia)

    if (falhas > 0) exitProcess(1)
    println("TUDO CERTO")
}
