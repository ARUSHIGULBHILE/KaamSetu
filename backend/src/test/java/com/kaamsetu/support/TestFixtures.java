package com.kaamsetu.support;

import com.kaamsetu.job.Job;
import com.kaamsetu.job.JobCategory;
import com.kaamsetu.job.WageType;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;

import java.time.LocalDate;

// Small helpers that build valid test objects, so each test only changes what it needs.
public final class TestFixtures {

    private TestFixtures() {
    }

    public static User user(String phone, Role role) {
        User user = new User();
        user.setName("Test " + role.name());
        user.setPhone(phone);
        user.setPasswordHash("hashed-password");
        user.setRole(role);
        user.setDistrict("Pune");
        user.setTaluka("Haveli");
        user.setVillage("Wagholi");
        user.setAgeConfirmed(true);
        return user;
    }

    public static Job job(Long employerId) {
        Job job = new Job();
        job.setEmployerId(employerId);
        job.setTitle("Harvest help needed");
        job.setDescription("Sugarcane harvesting, 2 days");
        job.setCategory(JobCategory.HARVESTING);
        job.setWage(500);
        job.setWageType(WageType.PER_DAY);
        job.setDistrict("Pune");
        job.setTaluka("Haveli");
        job.setVillage("Wagholi");
        job.setJobDate(LocalDate.now().plusDays(5));
        job.setWorkersRequired(3);
        return job;
    }
}
