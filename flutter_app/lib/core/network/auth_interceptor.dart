import 'dart:async';
import 'package:dio/dio.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import '../config/env_config.dart';

class AuthInterceptor extends Interceptor {
  final FlutterSecureStorage secureStorage;
  String? _tokenMemoria;
  final StreamController<String> _sessionExpiredController =
      StreamController<String>.broadcast();

  Stream<String> get onSessionExpired => _sessionExpiredController.stream;

  AuthInterceptor({required this.secureStorage});

  void actualizarToken(String? token) {
    _tokenMemoria = (token != null && token.isNotEmpty) ? token : null;
  }

  @override
  Future<void> onRequest(
    RequestOptions options,
    RequestInterceptorHandler handler,
  ) async {
    final bool isPublicRoute = options.path.contains('/auth/login') ||
        options.path.contains('/auth/verificar-2fa') ||
        options.path.contains('/clientes/disponibilidad') ||
        options.path.contains('/clientes/verificar-correo') ||
        options.path.contains('/catalogos') ||
        (options.path == '/clientes' && options.method.toUpperCase() == 'POST');

    if (!isPublicRoute) {
      String? token = _tokenMemoria;
      if (token == null || token.isEmpty) {
        try {
          token = await secureStorage.read(key: EnvConfig.tokenStorageKey);
          if (token != null && token.isNotEmpty) {
            _tokenMemoria = token;
          }
        } catch (_) {}
      }
      if (token != null && token.isNotEmpty) {
        options.headers['Authorization'] = 'Bearer $token';
      }
    }

    handler.next(options);
  }

  @override
  Future<void> onError(
    DioException err,
    ErrorInterceptorHandler handler,
  ) async {
    final status = err.response?.statusCode;
    final path = err.requestOptions.path;
    final isAuthRoute = path.contains('/auth/');
    final preserveSessionOn403 = status == 403 &&
        (path.contains('/pago-servicio') ||
            path.contains('/cuentas/mias') ||
            path.contains('/seguridad/totp'));

    if ((status == 401 || (status == 403 && !preserveSessionOn403)) && !isAuthRoute) {
      _tokenMemoria = null;
      try {
        await secureStorage.delete(key: EnvConfig.tokenStorageKey);
        await secureStorage.delete(key: EnvConfig.emailStorageKey);
      } catch (_) {}
      _sessionExpiredController.add(
        'Tu sesión ha expirado o fue cerrada porque iniciaste sesión en otro dispositivo.',
      );
    }

    handler.next(err);
  }

  void dispose() {
    _sessionExpiredController.close();
  }
}

