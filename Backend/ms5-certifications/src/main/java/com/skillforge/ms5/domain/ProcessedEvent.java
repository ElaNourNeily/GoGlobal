package com.skillforge.ms5.domain;
import jakarta.persistence.*;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="processed_events") public class ProcessedEvent{
 @Id @Column(name="event_id",length=100) private String eventId; @Column(name="event_type",nullable=false,length=100) private String eventType; @Column(name="traite_le",nullable=false) private Instant processedAt;
 protected ProcessedEvent(){} public ProcessedEvent(String id,String type){eventId=id;eventType=type;processedAt=Instant.now();}public String getEventId(){return eventId;}
}
