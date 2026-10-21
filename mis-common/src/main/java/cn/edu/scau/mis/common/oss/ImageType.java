package cn.edu.scau.mis.common.oss;

import java.nio.charset.StandardCharsets;

public enum ImageType {

    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    GIF("image/gif", "gif"),
    WEBP("image/webp", "webp");

    private final String contentType;
    private final String extension;

    ImageType(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String getContentType() {
        return contentType;
    }

    public String getExtension() {
        return extension;
    }

    public static ImageType detect(byte[] header, int length) {
        if (length >= 3
                && unsigned(header[0]) == 0xFF
                && unsigned(header[1]) == 0xD8
                && unsigned(header[2]) == 0xFF) {
            return JPEG;
        }
        if (length >= 8
                && unsigned(header[0]) == 0x89
                && matches(header, 1, "PNG\r\n\u001a\n")) {
            return PNG;
        }
        if (length >= 6 && matches(header, 0, "GIF87a")) {
            return GIF;
        }
        if (length >= 6 && matches(header, 0, "GIF89a")) {
            return GIF;
        }
        if (length >= 12 && matches(header, 0, "RIFF") && matches(header, 8, "WEBP")) {
            return WEBP;
        }
        return null;
    }

    public static boolean isSupportedFileName(String fileName) {
        return fileName != null
                && fileName.matches("(?i).+\\.(jpe?g|png|gif|webp)$");
    }

    private static boolean matches(byte[] source, int offset, String expected) {
        byte[] bytes = expected.getBytes(StandardCharsets.US_ASCII);
        for (int i = 0; i < bytes.length; i++) {
            if (source[offset + i] != bytes[i]) {
                return false;
            }
        }
        return true;
    }

    private static int unsigned(byte value) {
        return value & 0xFF;
    }
}
