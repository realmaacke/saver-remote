package com.example.saver.saver_web.services;

import com.example.saver.saver_web.dto.ProjectDTOS;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class FileService {

    public ProjectDTOS.SanitizedContent DiscoverObjects(Path objectPath, String hash) throws IOException {
        List<ProjectDTOS.RawContent> describes = new ArrayList<>();
        List<ProjectDTOS.RawContent> trees = new ArrayList<>();
        List<ProjectDTOS.RawContent> blobs = new ArrayList<>();
        Set<String> claimed = new HashSet<>();
        Set<String> seen = new HashSet<>();

        String cursor = hash;
        while (cursor != null) {
            ProjectDTOS.RawContent describe = this.readContent(objectPath, cursor, null);
            describes.add(describe);

            String treeIdentifier = "tree ";
            String parentIdentifier = "parent ";
            String treeHash = null;
            String parent = null;

            for (String line : describe.content().split("\\R")) {
                if (line.startsWith(treeIdentifier)) {
                    treeHash = line.substring(treeIdentifier.length());
                } else if (line.startsWith(parentIdentifier)) {
                    parent = line.substring(parentIdentifier.length());
                }
            }
            this.TraverseTree(objectPath, treeHash, "", trees, blobs, claimed, seen);
            cursor = parent;
        }
        return new ProjectDTOS.SanitizedContent(describes, trees, blobs);
    }

    public void TraverseTree(
            Path objectPath, String treeHash, String prefix,
            List<ProjectDTOS.RawContent> trees,
            List<ProjectDTOS.RawContent> blobs,
            Set<String> claimed, Set<String> seen
    ) throws IOException {
        if (!seen.add(prefix + treeHash)) return;

        ProjectDTOS.RawContent tree = this.readContent(objectPath, treeHash, null);
        trees.add(tree);

        for (String line : tree.content().split("\\R")) {
            if (line.isBlank()) continue;

            int first = line.indexOf(' ');
            int last = line.lastIndexOf(' ');
            String mode = line.substring(0, first);
            String path = prefix + line.substring(first + 1, last);
            String entryHash = line.substring(last + 1);

            if (mode.equals("040000")) {
                this.TraverseTree(objectPath, entryHash, path + "/", trees, blobs, claimed, seen);
            } else if (claimed.add(path)) {
                blobs.add(this.readContent(objectPath, entryHash, mode));
            }
        }
    }

    public ProjectDTOS.RawContent readContent(Path objectPath, String hash, String mode) throws IOException {
        Path file = objectPath
                .resolve(hash.substring(0, 2))
                .resolve(hash.substring(2))
                .normalize();

        if (!Files.exists(file)) {
            throw new IllegalArgumentException("chapter hash invalid: " + file);
        }

        String ctx = Files.readString(file);
        int nul = ctx.indexOf('\0');
        return new ProjectDTOS.RawContent(
                hash,
                ctx.substring(nul + 1),
                ctx.substring(0, ctx.indexOf(' ')),
                mode
        );
    }


}
