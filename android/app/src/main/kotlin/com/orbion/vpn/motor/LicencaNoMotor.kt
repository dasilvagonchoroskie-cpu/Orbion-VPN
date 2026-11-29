package com.orbion.vpn.motor

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * O motor pergunta à Central de Licenças mesmo com a tela fechada. O próprio
 * Orbion fica fora do túnel, então o pedido vai direto (HTTPS), como o da
 * tela. Sem internet ou com resposta estranha, nada muda.
 */
object LicencaNoMotor {
    private const val ENDERECO = "https://fortaleza-licencas.fortalezadigitalsecurity.workers.dev/v2/status"

    /** Chamar só em linha de fundo. */
    fun conferir(context: Context) {
        val prefs = Preferencias(context)
        val aparelho = prefs.licencaAparelho
        if (aparelho.isEmpty()) return // a tela ainda não informou o código
        val agora = prefs.horaSegura()
        if (!LicencaRegras.precisaConferir(agora, prefs.licencaConferida, prefs.licencaVence)) return
        prefs.licencaConferida = agora
        prefs.licencaResultado = try {
            aplicar(prefs, aparelho, perguntar(context, aparelho))
        } catch (_: Exception) {
            "sem resposta do servidor"
        }
        if (prefs.licencaVencida) {
            OrbionVpnService.ativo?.pedirDesligar(OrbionVpnService.MSG_LICENCA, erro = OrbionVpnService.MSG_LICENCA)
        }
    }

    private fun perguntar(context: Context, aparelho: String): JSONObject {
        val versao = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
        val corpo = JSONObject()
            .put("app_id", "orbion").put("aparelho", aparelho).put("versao", versao)
            .put("modelo", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
        val c = URL(ENDERECO).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 12_000
            c.readTimeout = 20_000
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.outputStream.use { it.write(corpo.toString().toByteArray(Charsets.UTF_8)) }
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }

    private fun aplicar(prefs: Preferencias, aparelho: String, r: JSONObject): String {
        if (r.optString("servico") != "fortaleza-licencas" || !r.optBoolean("ok")) return "resposta não aceita"
        milis(r.optString("agora"))?.let { prefs.horaSegura(it) }
        if (!r.optBoolean("liberado")) {
            val situacao = r.optString("situacao").ifEmpty { "sem_licenca" }
            if (situacao !in LicencaRegras.NEGADAS) return "resposta não aceita"
            prefs.licencaVence = 1L
            return "negada: $situacao"
        }
        val l = r.optJSONObject("licenca") ?: return "liberação sem dados"
        val campos = listOf("app_id", "aparelho", "ate", "plano", "vence").map { l.optString(it) }
        val texto = (listOf("FDS2") + campos).joinToString("|")
        if (campos[0] != "orbion" || campos[1] != aparelho ||
            !LicencaRegras.confere(texto, l.optString("assinatura"), LicencaRegras.chaveDaFortaleza())
        ) return "assinatura não confere"
        prefs.licencaVence = if (campos[4] == "sempre") 0L else milis(campos[4]) ?: return "data não entendida"
        return "liberada"
    }

    /** Mesmo entendimento de data do Dart: sem fuso = hora do aparelho. */
    private fun milis(texto: String): Long? {
        val t = texto.trim().replace(' ', 'T')
        return runCatching { OffsetDateTime.parse(t).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDate.parse(t).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
    }
}
