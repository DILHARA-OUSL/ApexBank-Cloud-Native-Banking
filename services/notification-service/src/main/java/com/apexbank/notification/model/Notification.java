package com.apexbank.notification.model;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="notifications",uniqueConstraints=@UniqueConstraint(columnNames={"event_id","user_id"}))
public class Notification {
 @Id private UUID id;
 @Column(name="event_id",nullable=false) private UUID eventId;
 @Column(name="user_id",nullable=false) private UUID userId;
 @Column(nullable=false) private String eventType;
 @Column(nullable=false,length=500) private String message;
 @Column(nullable=false) private Instant createdAt;
 protected Notification(){}
 public Notification(UUID event,UUID user,String type,String text){id=UUID.randomUUID();eventId=event;userId=user;eventType=type;message=text;createdAt=Instant.now();}
 public UUID getId(){return id;} public UUID getEventId(){return eventId;} public UUID getUserId(){return userId;} public String getEventType(){return eventType;} public String getMessage(){return message;} public Instant getCreatedAt(){return createdAt;}
}
