package com.cloudvault.service;

import com.cloudvault.dto.FileResponse;
import com.cloudvault.dto.MessageResponse;
import com.cloudvault.entity.FileMetadata;
import com.cloudvault.entity.User;
import com.cloudvault.exception.FileStorageException;
import com.cloudvault.exception.ResourceNotFoundException;
import com.cloudvault.repository.FileMetadataRepository;
import com.cloudvault.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileMetadataRepository fileMetadataRepository;
    private final UserRepository userRepository;
    private final S3StorageService s3StorageService;

    @Transactional
    public FileResponse upload(MultipartFile file, String userEmail) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("Uploaded file must not be empty");
        }

        User user = getUser(userEmail);
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        String storedName = UUID.randomUUID() + "-" + originalName;
        String s3Key = "users/%d/%s".formatted(user.getId(), storedName);
        String contentType = file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : file.getContentType();

        s3StorageService.upload(file, s3Key);

        FileMetadata metadata = FileMetadata.builder()
                .fileName(storedName)
                .originalName(originalName)
                .contentType(contentType)
                .fileSize(file.getSize())
                .s3Key(s3Key)
                .user(user)
                .build();

        FileMetadata saved = fileMetadataRepository.save(metadata);
        log.info("Stored metadata for file id={} userId={}", saved.getId(), user.getId());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FileResponse> list(String userEmail) {
        User user = getUser(userEmail);
        return fileMetadataRepository.findByUserOrderByUploadedAtDesc(user).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FileResponse get(Long id, String userEmail) {
        return toResponse(getOwnedFile(id, userEmail));
    }

    @Transactional(readOnly = true)
    public List<FileResponse> search(String name, String userEmail) {
        User user = getUser(userEmail);
        String searchTerm = name == null ? "" : name.trim();
        return fileMetadataRepository.findByUserAndOriginalNameContainingIgnoreCaseOrderByUploadedAtDesc(user, searchTerm)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> download(Long id, String userEmail) {
        FileMetadata metadata = getOwnedFile(id, userEmail);
        ResponseBytes<GetObjectResponse> objectBytes = s3StorageService.download(metadata.getS3Key());

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(metadata.getOriginalName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(metadata.getContentType()))
                .contentLength(objectBytes.asByteArray().length)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(objectBytes.asByteArray());
    }

    @Transactional
    public MessageResponse delete(Long id, String userEmail) {
        FileMetadata metadata = getOwnedFile(id, userEmail);
        s3StorageService.delete(metadata.getS3Key());
        fileMetadataRepository.delete(metadata);
        log.info("Deleted file id={} for userId={}", id, metadata.getUser().getId());
        return new MessageResponse("File deleted successfully");
    }

    private FileMetadata getOwnedFile(Long id, String userEmail) {
        User user = getUser(userEmail);
        return fileMetadataRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("File not found"));
    }

    private User getUser(String userEmail) {
        return userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private FileResponse toResponse(FileMetadata file) {
        return new FileResponse(
                file.getId(),
                file.getFileName(),
                file.getOriginalName(),
                file.getContentType(),
                file.getFileSize(),
                file.getUploadedAt()
        );
    }
}
