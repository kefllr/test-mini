package test.apiauth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import test.apiauth.model.ProcessingLog;

import java.util.UUID;

public interface ProcessingLogRepository extends JpaRepository<ProcessingLog, UUID> {
}

