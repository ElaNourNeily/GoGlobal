package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.AssessmentSnapshot;import org.springframework.data.jpa.repository.JpaRepository;import java.util.UUID;
public interface AssessmentSnapshotRepository extends JpaRepository<AssessmentSnapshot,UUID>{}
