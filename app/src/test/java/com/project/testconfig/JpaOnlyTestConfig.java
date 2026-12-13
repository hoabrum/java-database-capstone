package com.project.testconfig;

import com.project.back_end.models.Doctor;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PrescriptionRepository;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Minimal configuration for repository tests: JPA only (no Mongo, no web layer). It lives outside
 * com.project.back_end so the application's @ComponentScan never picks it up.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackageClasses = Doctor.class)
@EnableJpaRepositories(basePackageClasses = DoctorRepository.class,
        excludeFilters = @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = PrescriptionRepository.class))
public class JpaOnlyTestConfig {
}
