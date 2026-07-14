package com.cloudvault.repository;

import com.cloudvault.entity.FileMetadata;
import com.cloudvault.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {

    List<FileMetadata> findByUserOrderByUploadedAtDesc(User user);

    List<FileMetadata> findByUserAndOriginalNameContainingIgnoreCaseOrderByUploadedAtDesc(User user, String originalName);

    Optional<FileMetadata> findByIdAndUser(Long id, User user);
}
