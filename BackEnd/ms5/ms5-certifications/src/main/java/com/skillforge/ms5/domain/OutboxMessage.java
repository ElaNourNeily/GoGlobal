package com.skillforge.ms5.domain;
import jakarta.persistence.*;
import java.time.Instant;import java.util.UUID;
@Entity @Table(name="event_outbox",indexes=@Index(name="idx_outbox_pending",columnList="published_le"))
public class OutboxMessage{
 @Id private UUID id; @Column(name="event_type",nullable=false,length=100) private String eventType; @Lob @Column(nullable=false,columnDefinition="LONGTEXT") private String payload; @Column(name="cree_le",nullable=false) private Instant createdAt; @Column(name="published_le") private Instant publishedAt;
 protected OutboxMessage(){} public OutboxMessage(String type,String payload){id=UUID.randomUUID();eventType=type;this.payload=payload;createdAt=Instant.now();}
 public UUID getId(){return id;}public String getEventType(){return eventType;}public String getPayload(){return payload;}public Instant getCreatedAt(){return createdAt;}public Instant getPublishedAt(){return publishedAt;}public void markPublished(){publishedAt=Instant.now();}
}
