package com.example.saver.saver_web.dto;

import java.util.List;

public class ProjectDTOS {
    public record RawContent(
            String hash,
            String content,
            String type,
            String mode
    ) {
        public RawContent(String hash, String content, String type) {
            this(hash, content, type, null);
        }
    }

    public record SanitizedContent(
            List<RawContent> describe,
            List<RawContent> tree,
            List<RawContent> blob
    ) {}
}
