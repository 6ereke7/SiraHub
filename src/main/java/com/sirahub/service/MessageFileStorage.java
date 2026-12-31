package com.sirahub.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Files and pictures sent in a chat. They are kept in the folder "messages"
 * of the private upload folder, under a random name, and only the two members
 * of the conversation can open them (MessageServlet checks that).
 *
 * A picture (JPEG or PNG) is read and stored again as a clean JPEG, like the
 * photos of posts. Other files must be PDF, Word, Excel, PowerPoint or plain
 * text, and their content must match: a renamed program is refused. They are
 * always sent to the browser as a download, never shown inside SiraHub.
 */
public final class MessageFileStorage {

    /** Largest file, in bytes. */
    public static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    private static final String FOLDER = "messages";
    private static final int MAX_NAME = 150;

    private static final byte[] JPEG_MARK = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MARK = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] PDF_MARK = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] ZIP_MARK = {'P', 'K', 3, 4};

    private static final Map<String, String> TYPES = Map.of(
            "jpg", "image/jpeg",
            "pdf", "application/pdf",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "txt", "text/plain; charset=UTF-8");

    private static final Pattern STORED_NAME = Pattern.compile("[0-9a-f]{32}\\.(jpg|pdf|docx|xlsx|pptx|txt)");
    private static final Pattern UNSAFE_NAME = Pattern.compile("[\\p{Cntrl}\\\\/:*?\"<>|]");
    private static final Logger LOG = Logger.getLogger(MessageFileStorage.class.getName());

    private MessageFileStorage() {
    }

    /** A stored file: its random name, the sender's file name, Image or File, and its size in bytes. */
    public record Stored(String storedName, String name, String type, int size) {
    }

    /**
     * Checks a file and stores it.
     *
     * @param data the file
     * @param fileName the name the sender's file had
     */
    public static Stored store(InputStream data, String fileName) throws ValidationException, IOException {
        byte[] content = data.readNBytes(MAX_FILE_BYTES + 1);
        if (content.length == 0) {
            throw refused("error.message.file.empty");
        }
        if (content.length > MAX_FILE_BYTES) {
            throw refused("error.message.file.size");
        }
        String name = cleanName(fileName);
        if (PostMediaStorage.startsWith(content, JPEG_MARK) || PostMediaStorage.startsWith(content, PNG_MARK)) {
            if (content.length > PostMediaStorage.MAX_PHOTO_BYTES) {
                throw refused("error.message.image.size");
            }
            try {
                String stored = PostMediaStorage.storePhotoIn(content, FOLDER);
                Path file = find(stored);
                return new Stored(stored, name, "Image", file == null ? 0 : (int) Files.size(file));
            } catch (ValidationException e) {
                throw refused("error.message.image.content");
            }
        }
        String extension = extension(name);
        if (!isDocument(content, extension)) {
            throw refused("error.message.file.type");
        }
        String stored = PostMediaStorage.randomName(extension);
        Path folder = Files.createDirectories(PostMediaStorage.folder(FOLDER));
        Path unfinished = folder.resolve(stored + ".part");
        try {
            try (OutputStream out = Files.newOutputStream(unfinished)) {
                out.write(content);
            }
            Files.move(unfinished, folder.resolve(stored), StandardCopyOption.ATOMIC_MOVE);
            return new Stored(stored, name, "File", content.length);
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /** Returns the stored file, or null if it does not exist. */
    public static Path find(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return null;
        }
        Path file = PostMediaStorage.folder(FOLDER).resolve(storedName);
        return Files.isRegularFile(file) ? file : null;
    }

    /** The content type of a stored file. */
    public static String contentType(String storedName) {
        String extension = storedName.substring(storedName.lastIndexOf('.') + 1);
        return TYPES.getOrDefault(extension, "application/octet-stream");
    }

    /** Deletes a stored file that nothing uses (a message that could not be saved). */
    static void delete(String storedName) {
        Path file = find(storedName);
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "An unused chat file could not be deleted: " + storedName, e);
        }
    }

    /** The file name without folders or characters that file systems refuse, at most 150 characters. */
    static String cleanName(String fileName) {
        String name = fileName == null ? "" : fileName;
        name = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        name = UNSAFE_NAME.matcher(name).replaceAll("_").strip();
        if (name.codePointCount(0, name.length()) > MAX_NAME) {
            String extension = extension(name);
            int keep = MAX_NAME - extension.length() - 1;
            name = name.substring(0, name.offsetByCodePoints(0, Math.max(1, keep))) + (extension.isEmpty() ? "" : "." + extension);
        }
        return name.isEmpty() || name.startsWith(".") ? "file" + name : name;
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** The content is the kind of document its name says. */
    private static boolean isDocument(byte[] content, String extension) {
        return switch (extension) {
            case "pdf" -> PostMediaStorage.startsWith(content, PDF_MARK);
            case "docx", "xlsx", "pptx" -> PostMediaStorage.startsWith(content, ZIP_MARK) && hasOfficeParts(content);
            case "txt" -> isText(content);
            default -> false;
        };
    }

    /** Office files are ZIP archives that name "[Content_Types].xml". */
    private static boolean hasOfficeParts(byte[] content) {
        byte[] mark = "[Content_Types].xml".getBytes(StandardCharsets.US_ASCII);
        int limit = Math.min(content.length, 64 * 1024) - mark.length;
        for (int i = 0; i <= limit; i++) {
            int j = 0;
            while (j < mark.length && content[i + j] == mark[j]) {
                j++;
            }
            if (j == mark.length) {
                return true;
            }
        }
        return false;
    }

    /** Plain UTF-8 text without zero bytes. */
    private static boolean isText(byte[] content) {
        for (byte b : content) {
            if (b == 0) {
                return false;
            }
        }
        try {
            StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(content));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    private static ValidationException refused(String message) {
        return new ValidationException(Map.of("file", message));
    }
}
