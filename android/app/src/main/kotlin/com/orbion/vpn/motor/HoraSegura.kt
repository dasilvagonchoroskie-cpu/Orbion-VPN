package com.orbion.vpn.motor

/**
 * Hora que não anda para trás quando alguém mexe na data do celular.
 * Só contas, sem nada do Android, para poder ser testado sozinho.
 *
 * - Com a hora do servidor e sem reiniciar: vale o cronômetro interno; a data
 *   do celular é ignorada.
 * - Sem confirmação do servidor: vale o que estiver mais à frente.
 * - Depois de reiniciar: nunca menos que a última hora guardada mais o tempo
 *   ligado. O tempo desligado, sem internet, não dá para saber.
 */
object HoraSegura {
    data class Marca(val hora: Long, val cronometro: Long, val boot: Int, val doServidor: Boolean)

    fun avancar(anterior: Marca?, parede: Long, cronometro: Long, boot: Int): Marca {
        if (anterior == null) return Marca(parede, cronometro, boot, false)
        if (boot == anterior.boot && cronometro >= anterior.cronometro) {
            val contada = anterior.hora + (cronometro - anterior.cronometro)
            val hora = if (anterior.doServidor) contada else maxOf(contada, parede)
            return Marca(hora, cronometro, boot, anterior.doServidor)
        }
        return Marca(maxOf(parede, anterior.hora + cronometro), cronometro, boot, false)
    }

    fun doServidor(hora: Long, cronometro: Long, boot: Int) = Marca(hora, cronometro, boot, true)
}
