class Config {
  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://192.168.1.10:8080',
  );
  static const useFake = bool.fromEnvironment('USE_FAKE', defaultValue: true);
}