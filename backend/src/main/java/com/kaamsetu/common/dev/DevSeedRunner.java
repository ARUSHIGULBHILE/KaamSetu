package com.kaamsetu.common.dev;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Inserts repeatable local-only sample data (is_test=true) when profile=local and app.seed=true.
@Component
@Profile("local & !prod")
@ConditionalOnProperty(name = "app.seed", havingValue = "true")
public class DevSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedRunner.class);

    private static final String DEFAULT_TEST_PASSWORD = "TestUser@123";
    private static final String FIRST_WORKER_PHONE = "9000000001";
    private static final String LAST_WORKER_PHONE = "9000000010";
    private static final String FIRST_EMPLOYER_PHONE = "9000000011";
    private static final String LAST_EMPLOYER_PHONE = "9000000015";

    private static final List<SeedUser> SEED_USERS = List.of(
            // 10 workers (9000000001 - 9000000010)
            new SeedUser("Ramesh Shinde", "9000000001", "WORKER", "Pune", "Baramati", "Malegaon Bk",
                    "18.151200", "74.577700", "HARVESTING,SOWING", 500, true, "mr"),
            new SeedUser("Suresh Pawar", "9000000002", "WORKER", "Pune", "Shirur", "Ranjangaon",
                    "18.753400", "74.242100", "PLOWING,FARMING", 550, true, "mr"),
            new SeedUser("Kavita Jadhav", "9000000003", "WORKER", "Nashik", "Niphad", "Pimpalgaon",
                    "20.167800", "73.989500", "WEEDING,PLANTING", 450, true, "mr"),
            new SeedUser("Mangal Gaikwad", "9000000004", "WORKER", "Nashik", "Sinnar", "Musalgaon",
                    "19.845200", "74.001200", "HARVESTING,PACKING", 450, true, "mr"),
            new SeedUser("Vitthal Kadam", "9000000005", "WORKER", "Ahilyanagar", "Sangamner", "Ghargaon",
                    "19.568100", "74.211500", "IRRIGATION,SPRAYING", 600, true, "mr"),
            new SeedUser("Anil Kale", "9000000006", "WORKER", "Ahilyanagar", "Rahata", "Loni",
                    "19.580400", "74.462200", "TRANSPORT,PACKING", 650, true, "en"),
            new SeedUser("Sunita Deshmukh", "9000000007", "WORKER", "Satara", "Karad", "Ogalewadi",
                    "17.289100", "74.181600", "SOWING,WEEDING", 450, true, "mr"),
            new SeedUser("Prakash More", "9000000008", "WORKER", "Satara", "Phaltan", "Lonand",
                    "18.023500", "74.188900", "LIVESTOCK,FARMING", 500, true, "mr"),
            new SeedUser("Nitin Chavan", "9000000009", "WORKER", "Kolhapur", "Kagal", "Murgud",
                    "16.404100", "74.212400", "SPRAYING,HARVESTING", 600, true, "mr"),
            new SeedUser("Rekha Kulkarni", "9000000010", "WORKER", "Solapur", "Pandharpur", "Karkamb",
                    "17.856200", "75.291300", "PLANTING,OTHER", 450, false, "en"),
            // 5 employers (9000000011 - 9000000015)
            new SeedUser("Dattatray Thorat", "9000000011", "EMPLOYER", "Pune", "Baramati", "Malegaon Bk",
                    "18.151800", "74.579000", null, null, false, "mr"),
            new SeedUser("Rajendra Patil", "9000000012", "EMPLOYER", "Nashik", "Niphad", "Pimpalgaon",
                    "20.169000", "73.991000", null, null, false, "mr"),
            new SeedUser("Shrikant Bhosale", "9000000013", "EMPLOYER", "Ahilyanagar", "Sangamner", "Ghargaon",
                    "19.570000", "74.213000", null, null, false, "mr"),
            new SeedUser("Mahesh Joshi", "9000000014", "EMPLOYER", "Satara", "Karad", "Ogalewadi",
                    "17.291000", "74.183000", null, null, false, "en"),
            new SeedUser("Balasaheb Sawant", "9000000015", "EMPLOYER", "Kolhapur", "Kagal", "Murgud",
                    "16.406000", "74.214000", null, null, false, "mr")
    );

    private static final List<SeedJob> SEED_JOBS = List.of(
            new SeedJob("9000000011", "Sugarcane Harvesting Crew", "Cut and bundle mature sugarcane in 4-acre plot.", "HARVESTING", 600, "PER_DAY", "Pune", "Baramati", "Malegaon Bk", 1, 1, "ASSIGNED"),
            new SeedJob("9000000011", "Kharif Soybean Sowing", "Line sowing of soybean seeds after pre-monsoon shower.", "SOWING", 500, "PER_DAY", "Pune", "Baramati", "Malegaon Bk", 2, 4, "OPEN"),
            new SeedJob("9000000011", "Drip Irrigation Line Setup", "Lay and test drip irrigation laterals across vegetable field.", "IRRIGATION", 550, "PER_DAY", "Pune", "Shirur", "Ranjangaon", 3, 2, "OPEN"),
            new SeedJob("9000000011", "Onion Nursery Weeding", "Manual weeding in raised onion nursery beds.", "WEEDING", 450, "PER_DAY", "Pune", "Daund", "Kedgaon", 4, 3, "OPEN"),
            new SeedJob("9000000012", "Grape Vineyard Pruning Support", "Assist with farm preparation and canopy cleanup.", "FARMING", 550, "PER_DAY", "Nashik", "Niphad", "Pimpalgaon", 5, 3, "OPEN"),
            new SeedJob("9000000012", "Tractor Field Plowing Helper", "Assist plow operator and clear field bunds.", "PLOWING", 650, "PER_DAY", "Nashik", "Niphad", "Pimpalgaon", 6, 2, "OPEN"),
            new SeedJob("9000000012", "Tomato Sapling Planting", "Transplant tomato seedlings onto mulched beds.", "PLANTING", 500, "PER_DAY", "Nashik", "Sinnar", "Musalgaon", 7, 5, "OPEN"),
            new SeedJob("9000000012", "Orchard Organic Spraying", "Prepare and spray neem solution in pomegranate orchard.", "SPRAYING", 600, "PER_DAY", "Nashik", "Dindori", "Vani", 8, 2, "OPEN"),
            new SeedJob("9000000013", "Dairy Shed Fodder & Milking Help", "Morning fodder cutting and shed cleaning.", "LIVESTOCK", 500, "PER_DAY", "Ahilyanagar", "Sangamner", "Ghargaon", 9, 2, "OPEN"),
            new SeedJob("9000000013", "Onion Crate Grading & Packing", "Sort cured onions and pack into 50kg mesh bags.", "PACKING", 1200, "FIXED", "Ahilyanagar", "Sangamner", "Ghargaon", 10, 4, "OPEN"),
            new SeedJob("9000000013", "Mandi Produce Loading & Transport", "Load packed crates onto tempo for morning mandi.", "TRANSPORT", 800, "FIXED", "Ahilyanagar", "Rahata", "Loni", 11, 3, "OPEN"),
            new SeedJob("9000000013", "Farm Fence Repair & Maintenance", "Install wooden posts and tighten barbed wire fencing.", "OTHER", 900, "FIXED", "Ahilyanagar", "Shrirampur", "Belapur", 12, 2, "OPEN"),
            new SeedJob("9000000014", "Turmeric Plot Harvesting", "Dig and collect turmeric rhizomes carefully.", "HARVESTING", 550, "PER_DAY", "Satara", "Karad", "Ogalewadi", 13, 4, "OPEN"),
            new SeedJob("9000000014", "Jowar Seed Sowing", "Seed drill helper for 3-acre dryland jowar plot.", "SOWING", 500, "PER_DAY", "Satara", "Karad", "Ogalewadi", 14, 2, "OPEN"),
            new SeedJob("9000000014", "Canal Watering Turn Management", "Monitor night canal irrigation turn across blocks.", "IRRIGATION", 600, "PER_DAY", "Satara", "Phaltan", "Lonand", 15, 2, "OPEN"),
            new SeedJob("9000000014", "Cotton Field Inter-row Weeding", "Manual weeding between cotton rows.", "WEEDING", 450, "PER_DAY", "Satara", "Phaltan", "Lonand", 16, 4, "OPEN"),
            new SeedJob("9000000015", "Paddy Bund Repair & Farming", "Strengthen field bunds before transplanting.", "FARMING", 520, "PER_DAY", "Kolhapur", "Kagal", "Murgud", 17, 3, "OPEN"),
            new SeedJob("9000000015", "Rice Seedling Transplanting", "Transplant paddy saplings in puddled plot.", "PLANTING", 550, "PER_DAY", "Kolhapur", "Kagal", "Murgud", 18, 6, "OPEN"),
            new SeedJob("9000000015", "Jaggery Unit Cane Packing", "Stack and pack jaggery blocks in cartons.", "PACKING", 1000, "FIXED", "Kolhapur", "Shirol", "Jaysingpur", 19, 3, "OPEN"),
            new SeedJob("9000000015", "Borewell Shed Cleanup & Other Work", "General farmyard clearing and storage stacking.", "OTHER", 500, "PER_DAY", "Solapur", "Pandharpur", "Karkamb", 20, 2, "OPEN")
    );

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DevSeedRunner(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            Environment environment) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!isLocalSeedAllowed()) {
            log.warn("DevSeedRunner refused to run: requires 'local' profile, app.seed=true, and no prod profile");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        seedInviteCodes(now);
        boolean usersInserted = seedUsers(now);
        boolean jobsInserted = seedJobs();
        boolean appsInserted = seedApplications(now);

        if (usersInserted || jobsInserted || appsInserted) {
            log.info("DevSeedRunner completed local seed data setup");
        } else {
            log.info("DevSeedRunner skipped: local seed data already exists");
        }
    }

    private boolean isLocalSeedAllowed() {
        boolean hasProdProfile = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(profile -> profile.toLowerCase(Locale.ROOT).contains("prod"));
        if (hasProdProfile) {
            return false;
        }
        boolean isLocalProfile = environment.acceptsProfiles(Profiles.of("local"));
        boolean seedEnabled = Boolean.parseBoolean(environment.getProperty("app.seed", "false"));
        return isLocalProfile && seedEnabled;
    }

    private void seedInviteCodes(LocalDateTime now) {
        insertInviteCodeIfMissing("PILOT-TEST", 100, Timestamp.valueOf(now.plusDays(90)));
        insertInviteCodeIfMissing("EXPIRED-TEST", 10, Timestamp.valueOf(now.minusDays(7)));
    }

    private void insertInviteCodeIfMissing(String code, int maxUses, Timestamp expiresAt) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM invite_codes WHERE code = ?",
                Integer.class,
                code
        );
        if (count != null && count > 0) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO invite_codes (code, max_uses, used_count, expires_at) VALUES (?, ?, 0, ?)",
                code, maxUses, expiresAt
        );
    }

    private boolean seedUsers(LocalDateTime now) {
        Integer existing = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE phone BETWEEN ? AND ?",
                Integer.class,
                FIRST_WORKER_PHONE,
                LAST_EMPLOYER_PHONE
        );
        if (existing != null && existing > 0) {
            return false;
        }

        String encodedPassword = passwordEncoder.encode(DEFAULT_TEST_PASSWORD);
        Timestamp consentTime = Timestamp.valueOf(now);

        for (SeedUser user : SEED_USERS) {
            jdbcTemplate.update(
                    """
                    INSERT INTO users (
                        name, phone, email, password_hash, role,
                        district, taluka, village, latitude, longitude,
                        skills, expected_wage, is_available, preferred_language,
                        is_blocked, is_test, must_change_password, age_confirmed,
                        consent_accepted_at, consent_version
                    ) VALUES (?, ?, NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, FALSE, TRUE, FALSE, TRUE, ?, 'v1')
                    """,
                    user.name(),
                    user.phone(),
                    encodedPassword,
                    user.role(),
                    user.district(),
                    user.taluka(),
                    user.village(),
                    new BigDecimal(user.lat()),
                    new BigDecimal(user.lon()),
                    user.skills(),
                    user.expectedWage(),
                    user.isAvailable(),
                    user.preferredLanguage(),
                    consentTime
            );
        }
        return true;
    }

    private boolean seedJobs() {
        Integer existingJobs = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                  FROM jobs j
                  JOIN users u ON j.employer_id = u.id
                 WHERE u.phone BETWEEN ? AND ?
                """,
                Integer.class,
                FIRST_EMPLOYER_PHONE,
                LAST_EMPLOYER_PHONE
        );
        if (existingJobs != null && existingJobs > 0) {
            return false;
        }

        Map<String, Long> employerIdsByPhone = loadUserIdsByPhoneRange(FIRST_EMPLOYER_PHONE, LAST_EMPLOYER_PHONE);
        LocalDate today = LocalDate.now();

        for (SeedJob job : SEED_JOBS) {
            Long employerId = employerIdsByPhone.get(job.employerPhone());
            if (employerId == null) {
                continue;
            }
            jdbcTemplate.update(
                    """
                    INSERT INTO jobs (
                        employer_id, title, description, category, wage, wage_type,
                        district, taluka, village, job_date, workers_required, status
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    employerId,
                    job.title(),
                    job.description(),
                    job.category(),
                    job.wage(),
                    job.wageType(),
                    job.district(),
                    job.taluka(),
                    job.village(),
                    Date.valueOf(today.plusDays(job.daysFromToday())),
                    job.workersRequired(),
                    job.status()
            );
        }
        return true;
    }

    private boolean seedApplications(LocalDateTime now) {
        Integer existingApps = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                  FROM applications a
                  JOIN users u ON a.worker_id = u.id
                 WHERE u.phone BETWEEN ? AND ?
                """,
                Integer.class,
                FIRST_WORKER_PHONE,
                LAST_WORKER_PHONE
        );
        if (existingApps != null && existingApps > 0) {
            return false;
        }

        Map<String, Long> workerIdsByPhone = loadUserIdsByPhoneRange(FIRST_WORKER_PHONE, LAST_WORKER_PHONE);
        List<Long> seededJobIds = jdbcTemplate.queryForList(
                """
                SELECT j.id
                  FROM jobs j
                  JOIN users u ON j.employer_id = u.id
                 WHERE u.phone BETWEEN ? AND ?
                 ORDER BY j.id ASC
                """,
                Long.class,
                FIRST_EMPLOYER_PHONE,
                LAST_EMPLOYER_PHONE
        );

        if (seededJobIds.size() < 5 || workerIdsByPhone.size() < 6) {
            return false;
        }

        Timestamp appliedAt = Timestamp.valueOf(now);
        // Job 0 has workers_required=1 and status=ASSIGNED; match with 1 ACCEPTED application.
        insertApplication(seededJobIds.get(0), workerIdsByPhone.get("9000000001"), "ACCEPTED", appliedAt);
        // Remaining OPEN jobs receive PENDING, ACCEPTED (within workers_required), REJECTED, and WITHDRAWN samples.
        insertApplication(seededJobIds.get(1), workerIdsByPhone.get("9000000002"), "PENDING", appliedAt);
        insertApplication(seededJobIds.get(1), workerIdsByPhone.get("9000000003"), "ACCEPTED", appliedAt);
        insertApplication(seededJobIds.get(2), workerIdsByPhone.get("9000000004"), "REJECTED", appliedAt);
        insertApplication(seededJobIds.get(3), workerIdsByPhone.get("9000000005"), "WITHDRAWN", appliedAt);
        insertApplication(seededJobIds.get(4), workerIdsByPhone.get("9000000006"), "PENDING", appliedAt);
        return true;
    }

    private void insertApplication(Long jobId, Long workerId, String status, Timestamp appliedAt) {
        if (jobId == null || workerId == null) {
            return;
        }
        jdbcTemplate.update(
                "INSERT INTO applications (job_id, worker_id, status, applied_at) VALUES (?, ?, ?, ?)",
                jobId, workerId, status, appliedAt
        );
    }

    private Map<String, Long> loadUserIdsByPhoneRange(String startPhone, String endPhone) {
        Map<String, Long> ids = new LinkedHashMap<>();
        jdbcTemplate.query(
                "SELECT phone, id FROM users WHERE phone BETWEEN ? AND ?",
                rs -> {
                    ids.put(rs.getString("phone"), rs.getLong("id"));
                },
                startPhone,
                endPhone
        );
        return ids;
    }

    private record SeedUser(
            String name,
            String phone,
            String role,
            String district,
            String taluka,
            String village,
            String lat,
            String lon,
            String skills,
            Integer expectedWage,
            boolean isAvailable,
            String preferredLanguage
    ) {
    }

    private record SeedJob(
            String employerPhone,
            String title,
            String description,
            String category,
            int wage,
            String wageType,
            String district,
            String taluka,
            String village,
            int daysFromToday,
            int workersRequired,
            String status
    ) {
    }
}
