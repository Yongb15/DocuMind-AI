package com.documind.domain;

import java.util.Locale;
import java.util.Optional;

public enum FileType {
    PDF("pdf"),
    TXT("txt");

    private final String extension;

    FileType(String extension) {
        this.extension = extension;
    }

    public String getExtension() {
        return extension;
    }

    /** 파일명의 확장자로 형식을 찾는다. 대소문자는 구분하지 않는다(.PDF 허용). */
    public static Optional<FileType> fromFileName(String fileName) {
        if (fileName == null) {
            return Optional.empty();
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return Optional.empty();
        }
        String extension = fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        for (FileType type : values()) {
            if (type.extension.equals(extension)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
