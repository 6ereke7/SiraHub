package com.sirahub.service;

import com.sirahub.util.AppSettings;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Keeps the CV files in a private folder outside the web application (NFR-07).
 *
 * Every file gets a random name, and only that name is stored in the database.
 * No address leads to the folder: files are sent by servlets, after they have
 * checked who is asking.
 *
 * The folder is the setting upload.dir. Without it, files go to the folder
 * sirahub-uploads in the home folder of the user who runs Tomcat.
 */
public final class CvStorage {

    /** 5 MB (NFR-07). Also written in the messages in src/main/resources/i18n and in upload.js. */
    static final int MAX_BYTES = 5 * 1024 * 1024;

    /** The allowed file types with the type that browsers are told. */
    private static final Map<String, String> TYPES = Map.of(
            "pdf", "application/pdf",
            "doc", "application/msword",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private static final Pattern STORED_NAME = Pattern.compile("[0-9a-f]{32}\\.(pdf|docx?)");
    private static final byte[] PDF_MARK = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] OLD_OFFICE_MARK = HexFormat.of().parseHex("d0cf11e0a1b11ae1");
    /** The main part of a .doc file. Old Excel and PowerPoint files have other parts. */
    private static final byte[] WORD_PART = "WordDocument".getBytes(StandardCharsets.UTF_16LE);

    private static final Logger LOG = Logger.getLogger(CvStorage.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();

    private CvStorage() {
    }

    /**
     * Checks an uploaded file and stores it.
     *
     * @param originalName the name on the seeker's computer, used only for its ending
     * @return the random name of the stored file
     * @throws ValidationException if the file is not allowed
     */
    static String store(String originalName, InputStream data) throws ValidationException, IOException {
        String type = extension(originalName);
        if (!TYPES.containsKey(type)) {
            throw refused("error.cv.type");
        }
        byte[] content = data.readNBytes(MAX_BYTES + 1);
        if (content.length > MAX_BYTES) {
            throw refused("error.cv.size");
        }

        byte[] random = new byte[16];
        RANDOM.nextBytes(random);
        String name = HexFormat.of().formatHex(random) + "." + type;
        Path folder = Files.createDirectories(folder());
        // The file gets its final name only when it is complete and checked.
        Path unchecked = folder.resolve(name + ".part");
        try {
            Files.write(unchecked, content);
            if (!isReally(type, content, unchecked)) {
                throw refused("error.cv.content");
            }
            Files.move(unchecked, folder.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            return name;
        } finally {
            Files.deleteIfExists(unchecked);
        }
    }

    /** Returns the stored file, or null if it does not exist. */
    public static Path find(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return null;
        }
        Path file = folder().resolve(storedName);
        return Files.isRegularFile(file) ? file : null;
    }

    /** Deletes a file that nothing in the database uses any more. */
    static void delete(String storedName) {
        Path file = find(storedName);
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Nobody can open it any more, so the user's change is still complete.
            LOG.log(Level.WARNING, "An unused CV file could not be deleted: " + storedName, e);
        }
    }

    /** The content type of a stored file. */
    public static String contentType(String storedName) {
        return TYPES.get(extension(storedName));
    }

    /** The ending of a file name in small letters, for example "pdf", or "". */
    public static String extension(String fileName) {
        int dot = fileName == null ? -1 : fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static Path folder() {
        String setting = AppSettings.get("upload.dir");
        Path folder = setting.isEmpty()
                ? Path.of(System.getProperty("user.home"), "sirahub-uploads") : Path.of(setting);
        return folder.toAbsolutePath().normalize();
    }

    /** True if the content is what the ending of the name says. */
    private static boolean isReally(String type, byte[] content, Path file) throws IOException {
        return switch (type) {
            // PDF readers accept a few other bytes before the mark.
            case "pdf" -> contains(content, PDF_MARK, 1024);
            case "doc" -> contains(content, OLD_OFFICE_MARK, OLD_OFFICE_MARK.length)
                    && contains(content, WORD_PART, content.length);
            default -> isWordFile(file);
        };
    }

    /**
     * A .docx file is a ZIP file with fixed parts. Only the list of its parts
     * is read, so a file that would unpack to a huge size does no harm.
     */
    private static boolean isWordFile(Path file) throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            List<String> parts = zip.stream().map(ZipEntry::getName).toList();
            boolean hasProgram = parts.stream()
                    .anyMatch(part -> part.toLowerCase(Locale.ROOT).endsWith("vbaproject.bin"));
            return parts.contains("[Content_Types].xml") && parts.contains("word/document.xml") && !hasProgram;
        } catch (ZipException e) {
            return false;
        }
    }

    /** True if the part is completely inside the first bytes of the content. */
    private static boolean contains(byte[] content, byte[] part, int firstBytes) {
        int end = Math.min(content.length, firstBytes);
        for (int i = 0; i + part.length <= end; i++) {
            if (content[i] == part[0] && Arrays.equals(content, i, i + part.length, part, 0, part.length)) {
                return true;
            }
        }
        return false;
    }

    private static ValidationException refused(String message) {
        return new ValidationException(Map.of("cv", message));
    }
}
