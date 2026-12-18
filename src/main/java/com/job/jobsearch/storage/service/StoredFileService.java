package com.job.jobsearch.storage.service;

import com.job.jobsearch.common.exception.BadRequestException;
import com.job.jobsearch.storage.entity.StoredFileEntity;
import com.job.jobsearch.storage.repository.StoredFileRepository;
import com.job.jobsearch.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;

@Service
@RequiredArgsConstructor
public class StoredFileService {

    private  final StorageService storageService;
    private final StoredFileRepository storedFileRepository;
    private  final UserRepository userRepository;
    public record FileDownload(InputStream stream, String contentType, long size, String fileName) {}

    public static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read the file");
        }
    }

    // disk + stored_file row. If the transaction later rolls back, the disk file is removed automatically.
    @Transactional
    public StoredFileEntity store(Long ownerId, byte[] bytes, String originalName, String contentType) {
        String key = storageService.save(bytes);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    storageService.delete(key);
                }
            }
        });

        StoredFileEntity file = new StoredFileEntity();
        file.setOwner(userRepository.getReferenceById(ownerId));
        file.setStorageKey(key);
        file.setOriginalName(cleanName(originalName));
        file.setContentType(contentType);
        file.setSizeBytes(bytes.length);
        return storedFileRepository.save(file);
    }

    // stored_file row now, disk file only once the delete is really committed
    @Transactional
    public void delete(StoredFileEntity file) {
        String key = file.getStorageKey();
        storedFileRepository.delete(file);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storageService.delete(key);
            }
        });
    }

    private static String cleanName(String name) {
        if (name == null || name.isBlank()) return "file";
        String base = Paths.get(name.replace('\\', '/')).getFileName().toString();
        return base.length() > 255 ? base.substring(base.length() - 255) : base;
    }


    public FileDownload open(StoredFileEntity file) {
        return new FileDownload(storageService.open(file.getStorageKey()), file.getContentType(),
                file.getSizeBytes(), file.getOriginalName());
    }
}
