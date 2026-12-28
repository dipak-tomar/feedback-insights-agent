package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.ActionStatus;
import dev.dipak.feedback.domain.PendingAction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PendingActionRepository extends JpaRepository<PendingAction, Long> {
    List<PendingAction> findByBusinessIdAndStatusOrderByIdDesc(Long businessId, ActionStatus status);

    List<PendingAction> findByBusinessIdOrderByIdDesc(Long businessId);

    Optional<PendingAction> findByIdAndBusinessId(Long id, Long businessId);

    /** Row lock (SELECT ... FOR UPDATE) so two managers cannot decide the same action at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from PendingAction a where a.id = :id and a.businessId = :businessId")
    Optional<PendingAction> lockByIdAndBusinessId(@Param("id") Long id, @Param("businessId") Long businessId);

    /** Used to avoid queueing the same proposal twice when the model repeats itself. */
    Optional<PendingAction> findFirstByBusinessIdAndToolAndArgumentsAndStatus(
            Long businessId, String tool, String arguments, ActionStatus status);
}
