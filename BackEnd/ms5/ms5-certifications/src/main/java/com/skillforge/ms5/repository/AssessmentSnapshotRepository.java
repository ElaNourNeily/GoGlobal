package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.AssessmentSnapshot;import org.springframework.data.jpa.repository.JpaRepository;import java.util.UUID;
public interface AssessmentSnapshotRepository extends JpaRepository<AssessmentSnapshot,UUID>{
 @org.springframework.data.jpa.repository.Query("select a.resultId from AssessmentSnapshot a where a.userId = :user and a.valide = true order by a.receivedAt desc") java.util.List<UUID> findResultIds(@org.springframework.data.repository.query.Param("user") UUID user);
}
