class Config {
  // Chrome on the same laptop: http://localhost:8080
  // Android emulator:          http://10.0.2.2:8080
  // Real phone:                http://<laptop-wifi-ip>:8080
  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'http://localhost:8080',
  );
  static const useFake = bool.fromEnvironment('USE_FAKE', defaultValue: true);

  // Replace with the real support number the team agrees on.
  static const supportPhone = String.fromEnvironment(
    'SUPPORT_PHONE',
    defaultValue: '9000000000',
  );
}