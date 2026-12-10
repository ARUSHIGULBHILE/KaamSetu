class Job {
  final int id, employerId, wage, workersRequired, acceptedCount;
  final String employerName, title, description, category, wageType, status;
  final String district, taluka, village;
  final DateTime jobDate;

  const Job({
    required this.id,
    required this.employerId,
    required this.employerName,
    required this.title,
    required this.description,
    required this.category,
    required this.wage,
    required this.wageType,
    required this.district,
    required this.taluka,
    required this.village,
    required this.jobDate,
    required this.workersRequired,
    required this.acceptedCount,
    required this.status,
  });

  factory Job.fromJson(Map<String, dynamic> j) => Job(
        id: j['id'],
        employerId: j['employerId'] ?? 0,
        employerName: j['employerName'] ?? '',
        title: j['title'] ?? '',
        description: j['description'] ?? '',
        category: j['category'] ?? 'other',
        wage: j['wage'] ?? 0,
        wageType: j['wageType'] ?? 'PER_DAY',
        district: j['district'] ?? '',
        taluka: j['taluka'] ?? '',
        village: j['village'] ?? '',
        jobDate: DateTime.parse(j['jobDate']),
        workersRequired: j['workersRequired'] ?? 1,
        acceptedCount: j['acceptedCount'] ?? 0,
        status: j['status'] ?? 'OPEN',
      );

  bool get isOpen => status == 'OPEN';
}