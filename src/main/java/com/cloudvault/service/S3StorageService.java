package com.cloudvault.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.ServerSideEncryption;

import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageService {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucket;

    public void upload(MultipartFile file, String s3Key) {
        try {
            String contentType = file.getContentType() == null
                    ? "application/octet-stream"
                    : file.getContentType();
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(s3Key)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .serverSideEncryption(ServerSideEncryption.AES256)
                    .build();

            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            log.info("Uploaded file to S3 bucket={} key={}", bucket, s3Key);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read uploaded file", ex);
        }
    }

    public ResponseBytes<GetObjectResponse> download(String s3Key) {
        return s3Client.getObjectAsBytes(builder -> builder.bucket(bucket).key(s3Key));
    }

    public void delete(String s3Key) {
        s3Client.deleteObject(builder -> builder.bucket(bucket).key(s3Key));
        log.info("Deleted file from S3 bucket={} key={}", bucket, s3Key);
    }
}
