package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.ActionStatus;
import dev.dipak.feedback.domain.PendingAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingActionRepository extends JpaRepository<PendingAction, Long> {
    List<PendingAction> findByBusinessIdAndStatusOrderByIdDesc(Long businessId, ActionStatus status);

    List<PendingAction> findByBusinessIdOrderByIdDesc(Long businessId);

    Optional<PendingAction> findByIdAndBusinessId(Long id, Long businessId);

    /** Used to avoid queueing the same proposal twice when the model repeats itself. */
    Optional<PendingAction> findFirstByBusinessIdAndToolAndArgumentsAndStatus(
            Long businessId, String tool, String arguments, ActionStatus status);
}
