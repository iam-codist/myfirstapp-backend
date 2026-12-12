package com.myfirstapp.backend.repository;

import com.myfirstapp.backend.entity.AdminSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AdminSessionRepository extends JpaRepository<AdminSession, UUID> {
}