package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.FollowUpTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FollowUpTaskRepository extends JpaRepository<FollowUpTask, Long> {
    List<FollowUpTask> findByBusinessId(Long businessId);
}
