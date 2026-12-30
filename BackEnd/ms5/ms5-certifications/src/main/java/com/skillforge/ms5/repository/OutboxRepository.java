package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.OutboxMessage;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface OutboxRepository extends JpaRepository<OutboxMessage,UUID>{List<OutboxMessage> findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();}
