package com.skillforge.ms5.domain;
import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="assessment_snapshots") public class AssessmentSnapshot{
 @Id @Column(name="result_id") private UUID resultId;@Column(name="user_id") private UUID userId;@Column(name="event_id",nullable=false,unique=true,length=100) private String eventId;@Column(nullable=false) private boolean valide;@Column(name="recu_le",nullable=false) private Instant receivedAt;
 protected AssessmentSnapshot(){}public AssessmentSnapshot(UUID resultId,UUID userId,String eventId,boolean valid){this.resultId=resultId;this.userId=userId;this.eventId=eventId;this.valide=valid;this.receivedAt=Instant.now();}
}
