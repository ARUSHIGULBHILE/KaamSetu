class User {
  final int id;
  final String name, role, district, taluka, village;
  final List<String> skills;
  final int? expectedWage;
  final bool isAvailable;
  final double ratingAvg;
  final int ratingCount;
  final String? phone;
  final String preferredLanguage;
  final bool mustChangePassword;

  const User({
    required this.id,
    required this.name,
    required this.role,
    required this.district,
    required this.taluka,
    required this.village,
    this.skills = const [],
    this.expectedWage,
    this.isAvailable = true,
    this.ratingAvg = 0,
    this.ratingCount = 0,
    this.phone,
    this.preferredLanguage = 'mr',
    this.mustChangePassword = false,
  });

  factory User.fromJson(Map<String, dynamic> j) => User(
        id: j['id'],
        name: j['name'] ?? '',
        role: j['role'] ?? 'WORKER',
        district: j['district'] ?? '',
        taluka: j['taluka'] ?? '',
        village: j['village'] ?? '',
        skills: List<String>.from(j['skills'] ?? const []),
        expectedWage: j['expectedWage'],
        isAvailable: j['isAvailable'] ?? true,
        ratingAvg: (j['ratingAvg'] ?? 0).toDouble(),
        ratingCount: j['ratingCount'] ?? 0,
        phone: j['phone'],
        preferredLanguage: j['preferredLanguage'] ?? 'mr',
        mustChangePassword: j['mustChangePassword'] ?? false,
      );
}