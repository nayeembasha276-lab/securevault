package com.securevault.repository;

import com.securevault.entity.Credential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CredentialRepository extends JpaRepository<Credential, Long> {

    List<Credential> findByUserId(Long userId);

    Optional<Credential> findByIdAndUserId(Long id, Long userId);

    List<Credential> findByUserIdAndCategory_Id(Long userId, Long categoryId);
}