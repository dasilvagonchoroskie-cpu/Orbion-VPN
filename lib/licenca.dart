import 'package:fortaleza_licenca/fortaleza_licenca.dart';

import 'motor.dart';

/// Versão mostrada na Central, ao lado da licença deste aparelho.
const versaoOrbion = '6.4.0';

final licenca = ControleLicenca(const ConfiguracaoLicenca(
  appId: 'orbion',
  nomeApp: 'Orbion VPN',
  versaoApp: versaoOrbion,
));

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

/// Repassa o vencimento ao motor sempre que a licença mudar.
void ligarLicencaAoMotor() {
  licenca.addListener(() async {
    final v = venceParaOMotor(licenca);
    if (v == null || v == _enviado) return;
    _enviado = v;
    try {
      await Motor.informarLicenca(v);
    } catch (_) {
      _enviado = null; // tenta de novo na próxima mudança
    }
  });
}
