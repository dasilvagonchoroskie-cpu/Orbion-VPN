import 'dart:async';

import 'package:flutter/widgets.dart';
import 'package:fortaleza_licenca/fortaleza_licenca.dart';

import 'motor.dart';
import 'relogio.dart';

/// Versão mostrada na Central, ao lado da licença deste aparelho.
const versaoOrbion = '6.4.2';

final licenca = ControleLicenca(
  const ConfiguracaoLicenca(
    appId: 'orbion',
    nomeApp: 'Orbion VPN',
    versaoApp: versaoOrbion,
  ),
  relogio: RelogioSeguro.agora,
);

/// O que o motor da VPN deve saber: null = ainda não dá para afirmar nada,
/// 0 = sem prazo, 1 = vencida, outro = data do vencimento.
int? venceParaOMotor(ControleLicenca c) {
  const negadas = {'vencida', 'bloqueada', 'teste_acabou', 'sem_licenca'};
  if (c.bloqueioPendente || (c.estado == EstadoLicenca.bloqueado && negadas.contains(c.situacao))) return 1;
  final l = c.liberacao;
  if (l == null) return null;
  return l.vitalicia ? 0 : l.venceData?.millisecondsSinceEpoch;
}

int? _enviado;
int _serieEnviada = 0;

/// Repassa a hora do servidor e o vencimento ao motor sempre que mudarem, e
/// confere o prazo com o app aberto.
void ligarLicencaAoMotor() {
  licenca.addListener(() async {
    final serie = licenca.serieHoraServidor;
    if (serie != _serieEnviada) {
      _serieEnviada = serie;
      try {
        // Primeiro acerta a hora; só depois informa o vencimento.
        await RelogioSeguro.atualizar(servidor: licenca.horaDoServidor);
      } catch (_) {
        // A próxima resposta do servidor tenta de novo.
      }
    }
    final v = venceParaOMotor(licenca);
    if (v == null || v == _enviado) return;
    _enviado = v;
    try {
      await Motor.informarLicenca(v, licenca.codigoAparelho);
    } catch (_) {
      _enviado = null; // tenta de novo na próxima mudança
    }
  });

  Future<void> conferir() async {
    try {
      await RelogioSeguro.atualizar();
    } catch (_) {
      // Segue com a última hora conhecida.
    }
    await licenca.conferirPrazo();
  }

  Timer.periodic(const Duration(seconds: 20), (_) => conferir());
  // Ao voltar para o app, pergunta à Central e repassa de novo ao motor, que
  // pode ter mudado o vencimento sozinho enquanto a tela estava parada.
  AppLifecycleListener(onResume: () async {
    await conferir();
    _enviado = null;
    await licenca.conferirAgora(silencioso: true);
  });
}
