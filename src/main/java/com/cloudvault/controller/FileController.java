package com.cloudvault.controller;

import com.cloudvault.dto.FileResponse;
import com.cloudvault.dto.MessageResponse;
import com.cloudvault.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.cloudvault.security.UserPrincipal;

import java.util.List;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Validated
public class FileController {

    private final FileService fileService;

    @Operation(summary = "Upload a file to AWS S3")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileResponse> upload(@RequestParam("file") MultipartFile file,
                                               @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.upload(file, principal.getEmail()));
    }

    @Operation(summary = "List all files for the authenticated user")
    @GetMapping
    public ResponseEntity<List<FileResponse>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.list(principal.getEmail()));
    }

    @Operation(summary = "Get file metadata by id")
    @GetMapping("/{id}")
    public ResponseEntity<FileResponse> get(@PathVariable Long id,
                                            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.get(id, principal.getEmail()));
    }

    @Operation(summary = "Download a file by id")
    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> download(@PathVariable Long id,
                                           @AuthenticationPrincipal UserPrincipal principal) {
        return fileService.download(id, principal.getEmail());
    }

    @Operation(summary = "Delete a file by id")
    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> delete(@PathVariable Long id,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.delete(id, principal.getEmail()));
    }

    @Operation(summary = "Search files by original filename")
    @GetMapping("/search")
    public ResponseEntity<List<FileResponse>> search(@RequestParam("name") @NotBlank String name,
                                                     @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(fileService.search(name, principal.getEmail()));
    }
}
