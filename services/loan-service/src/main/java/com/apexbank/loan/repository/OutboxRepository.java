package com.apexbank.loan.repository;
import com.apexbank.loan.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface OutboxRepository extends JpaRepository<OutboxEvent,UUID>{}
