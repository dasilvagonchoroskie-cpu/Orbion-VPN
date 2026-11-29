import 'motor.dart';

/// Hora protegida pelo motor, usada pela licença no lugar da data do celular.
class RelogioSeguro {
  static DateTime? _base;
  static final Stopwatch _desde = Stopwatch();

  static DateTime agora() => _base?.add(_desde.elapsed) ?? DateTime.now();

  /// [servidor]: hora que acabou de chegar do servidor de licenças.
  static Future<void> atualizar({DateTime? servidor}) async {
    final ms = await Motor.horaSegura(servidor?.millisecondsSinceEpoch).timeout(const Duration(seconds: 4));
    if (ms == null) return;
    _base = DateTime.fromMillisecondsSinceEpoch(ms);
    _desde
      ..reset()
      ..start();
  }
}
