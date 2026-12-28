package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.ToolCallLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ToolCallLogRepository extends JpaRepository<ToolCallLog, Long> {
    List<ToolCallLog> findByBusinessIdOrderByIdAsc(Long businessId);
}
