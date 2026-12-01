package uz.taskmanager.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.taskmanager.entity.Task;
import uz.taskmanager.entity.TaskPriority;
import uz.taskmanager.entity.TaskStatus;

import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // Derived query: Spring metod nomidan SQL yasaydi
    Optional<Task> findByIdAndOwnerId(Long id, Long ownerId);

    // JPQL: entity va maydon nomlari bilan yoziladi (jadval nomlari emas)
    @Query("""
            SELECT t FROM Task t
            WHERE t.owner.id = :ownerId
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
            """)
    Page<Task> search(@Param("ownerId") Long ownerId,
                      @Param("status") TaskStatus status,
                      @Param("priority") TaskPriority priority,
                      Pageable pageable);

    /*
     * ADMIN uchun barcha tasklar.
     * @EntityGraph owner'ni shu so'rovning o'zida JOIN qilib oladi.
     * Busiz har bir task uchun owner alohida SELECT bilan yuklanardi -> N+1 muammosi.
     */
    @EntityGraph(attributePaths = "owner")
    @Query("""
            SELECT t FROM Task t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
            """)
    Page<Task> searchAll(@Param("status") TaskStatus status,
                         @Param("priority") TaskPriority priority,
                         Pageable pageable);
}
