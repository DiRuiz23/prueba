class EnvConfig {
  EnvConfig._();

  static const String baseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://banco-onboarding-api.onrender.com/api/v1',
  );

  static const Duration connectTimeout = Duration(seconds: 25);
  static const Duration receiveTimeout = Duration(seconds: 65);
  static const Duration sendTimeout = Duration(seconds: 25);

  static const String tokenStorageKey = 'apphasani_jwt_token';
  static const String emailStorageKey = 'apphasani_user_email';
}

