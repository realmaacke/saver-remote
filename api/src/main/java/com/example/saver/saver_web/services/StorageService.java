package com.example.saver.saver_web.services;


import com.example.saver.saver_web.dto.FileDTO;
import com.example.saver.saver_web.dto.ProjectDTOS;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class StorageService {
    private final Path root;
    private final FileService fileService;

    public StorageService(@Value("${storage.path}") String path, FileService fileService) throws IOException {
        this.root = Path.of(path).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
        this.fileService = fileService;
    }

    public void CreateProjectFolder(
            String username,
            String projectName
    ) throws IOException {
        Path p = this.root.resolve(username).resolve(projectName);

        p = p.normalize();
        Files.createDirectories(p);
    }

    public FileDTO RetrieveFile(
            String username,
            String projectName,
            String[] subDirs,
            String fileName
    ) throws IOException {
        Path combined = this.root.resolve(username).resolve(projectName).resolve("./saver");

        for (String dir : subDirs) {
            combined = combined.resolve(dir);
        }
        combined = combined.normalize();

        if (!combined.startsWith(this.root)) {
            throw new IllegalArgumentException("Invalid path");
        }

        // hash: first two chars = folder, rest = filename
        Path file = combined.resolve(fileName.substring(0, 2)).resolve(fileName.substring(2));
        file = file.normalize();

        if (!file.startsWith(combined)) {
            throw new IllegalArgumentException("Invalid file");
        }

        return new FileDTO(
                fileName,
                Files.readAllBytes(file)
        );
    }

    public Path storeFile(
            String username,
            String projectName,
            String[] subDirs,
            String folderName,
            String fileName,
            byte[] content
    ) throws IOException {
        Path combined = this.root.resolve(username).resolve(projectName).resolve(".saver");

        for (String dir : subDirs) {
            combined = combined.resolve(dir);
        }

        combined = combined.normalize();

        if (!combined.startsWith(this.root)) {
            throw new IllegalArgumentException("Invalid path");
        }

        Files.createDirectories(combined);
        Path hashFolder = combined.resolve(folderName).normalize();
        Files.createDirectories(hashFolder);

        Path file = hashFolder.resolve(fileName).normalize();

        if (!file.startsWith(hashFolder)) {
            throw new IllegalArgumentException("Invalid path");
        }

        Files.write(file, content);

        return file;
    }

    public void StoreChapter(
        String username,
        String projectName,
        String latestDescribe,
        String chapter
    ) throws IOException {
        Path root = this.root
                .resolve(username)
                .resolve(projectName)
                .resolve(".saver");
        root = root.normalize();

        Path heads = root.resolve("refs").resolve("heads");
        heads = heads.normalize();

        Path chapterFile = heads.resolve(chapter);
        chapterFile = chapterFile.normalize();

        Files.createDirectories(root);
        Files.createDirectories(heads);

        Path HEAD = root.resolve("HEAD");
        HEAD = HEAD.normalize();

        String headContent = "ref: refs/heads/" + chapter;
        if (!Files.exists(HEAD)) {
            Files.writeString(HEAD, headContent);
        }

        Files.writeString(chapterFile, latestDescribe);

    }

    public String GetLatestHead(
            String username,
            String projectName
    ) throws IOException {
        Path projectDirectory = this.root.resolve(username).resolve(projectName);

        Path headFile = projectDirectory.resolve(".saver").resolve("HEAD").normalize();

        if (!headFile.startsWith(this.root) || !Files.exists(headFile)) {
            throw new IllegalArgumentException("Invalid path or file does not exist");
        }

        String ctx = Files.readString(headFile);
        String chapter = ctx.substring(ctx.lastIndexOf("/") + 1).trim();

        if (chapter.isEmpty()) return "";

        Path chapterFile = projectDirectory
                .resolve(".saver").resolve("refs")
                .resolve("heads").resolve(chapter).normalize();

        if (!chapterFile.startsWith(this.root)) {
            throw new IllegalArgumentException("Invalid path for head");
        }

        if (!Files.exists(chapterFile)) {
            throw new IllegalArgumentException("head does not exist");
        }

        String hash = Files.readString(chapterFile);
        return hash.trim();
    }

    public String GetChapterHash(
            String username,
            String projectName,
            String chapter
    ) throws IOException {
        Path projectDirectory = this.root.resolve(username).resolve(projectName).resolve(".saver");
        Path chapterFile = projectDirectory.resolve("refs").resolve("heads").resolve(chapter).normalize();

        if (!chapterFile.startsWith(this.root) || !Files.exists(chapterFile)) {
            throw new IllegalArgumentException("Invalid path or file does not exist");
        }

        String hash = Files.readString(chapterFile);
        return hash.trim();
    }

    public ProjectDTOS.SanitizedContent GetContentOfChapter(
            String username,
            String projectName,
            String chapter
    ) throws IOException
    {
        String chapterHash;
        try {
            chapterHash = this.GetChapterHash(username, projectName, chapter);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not find hash");
        }

        if (chapterHash.isEmpty()) {
            throw new IllegalArgumentException("Hash is empty");
        }

        Path objDir = this.root.resolve(username).resolve(projectName)
                .resolve(".saver").resolve("objects").normalize();

        return fileService.DiscoverObjects(objDir, chapterHash);
    }

}
