package com.job.jobsearch.storage.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class StorageService {
    private final Path root;
    public StorageService(@Value("${app.storage.root}") String root) throws IOException {
        this.root = Path.of(root).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
    }
    public String save(byte[] bytes){
        String key = UUID.randomUUID().toString();
        Path target = pathOf(key);
        try{
            Files.createDirectories(target.getParent());
            Files.write(target,bytes);
            return key;
        } catch (IOException e){
            throw new UncheckedIOException("could not save file",e);
        }
    }
    public InputStream open(String key){
        try {
            return Files.newInputStream(pathOf(key));
        } catch (IOException e) {
            throw new UncheckedIOException("could not read file",e);
        }
    }
    public void delete(String key){
        try {
            Files.deleteIfExists(pathOf(key));
        } catch (IOException ignored) {
            // a leftover file wastes space but breaks nothing
        }
    }

    private Path pathOf(String key){
        Path path = root.resolve(key.substring(0,2)).resolve(key).normalize();
        if(!path.startsWith(root)){
            throw new IllegalArgumentException("Invalid Storage key");
        }
        return path;
    }
}
