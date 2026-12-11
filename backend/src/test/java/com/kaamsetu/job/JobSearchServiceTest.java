package com.kaamsetu.job;

import com.kaamsetu.application.ApplicationRepository;
import com.kaamsetu.application.ApplicationStatus;
import com.kaamsetu.common.ApiException;
import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobSearchServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private JobService jobService;

    @Test
    @SuppressWarnings("unchecked")
    void searchUsesDefaultPageSizeAndMapsResults() {
        Job job = new Job();
        job.setEmployerId(5L);
        job.setTitle("Harvesting work");
        job.setCategory(JobCategory.HARVESTING);
        job.setWage(500);
        job.setWageType(WageType.PER_DAY);
        job.setDistrict("Pune");
        job.setTaluka("Haveli");
        job.setVillage("Wagholi");
        job.setJobDate(LocalDate.now().plusDays(2));
        job.setWorkersRequired(2);

        when(jobRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(job)));
        when(userRepository.findById(5L)).thenReturn(Optional.empty());
        when(applicationRepository.countByJobIdAndStatus(any(), eq(ApplicationStatus.ACCEPTED))).thenReturn(0L);

        PagedResponse<JobResponse> result = jobService.search(null, null, null, null, null, null, 0, 20);

        assertThat(result.content()).hasSize(1);
        assertThat(result.number()).isEqualTo(0);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(jobRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchCapsSizeAt50() {
        when(jobRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        jobService.search("HARVESTING", "Pune", null, null, null, null, 1, 200);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(jobRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void searchWithInvalidCategoryThrowsValidationFailed() {
        assertThatThrownBy(() -> jobService.search("BANANA", null, null, null, null, null, 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_FAILED);
    }
}
