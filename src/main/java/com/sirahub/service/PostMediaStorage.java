package com.sirahub.service;

import com.sirahub.util.AppSettings;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

/**
 * Keeps the photos and videos of posts in the folder "posts" inside the
 * private upload folder, outside the web application, like CVs and profile
 * photos (NFR-07). Files are only served through PostServlet, after checking
 * that the reader may see the post.
 *
 * Photos: JPEG or PNG of at most 5 MB. The server reads the picture and saves
 * a new JPEG of at most 1600 pixels on the longest side, so nothing hidden in
 * the original (such as the place where it was taken) is kept.
 *
 * Videos: MP4 or WebM of at most 20 MB, recognised by their first bytes, not
 * by the name the browser sends. They are stored unchanged.
 */
public final class PostMediaStorage {

    /** 5 MB. Also written in the messages in src/main/resources/i18n. */
    static final int MAX_PHOTO_BYTES = 5 * 1024 * 1024;
    /** 20 MB. Also written in the messages, and the upload limit of PostServlet is a little above it. */
    public static final long MAX_VIDEO_BYTES = 20L * 1024 * 1024;

    private static final int MAX_SIDE = 8000;
    private static final int MIN_SIDE = 50;
    private static final int LONGEST = 1600;

    private static final byte[] JPEG_MARK = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MARK = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] WEBM_MARK = {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3};

    private static final Pattern STORED_NAME = Pattern.compile("[0-9a-f]{32}\\.(jpg|mp4|webm)");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOG = Logger.getLogger(PostMediaStorage.class.getName());

    private PostMediaStorage() {
    }

    /** Checks a photo and stores a cleaned copy. Returns the random name of the stored file. */
    static String storePhoto(InputStream data) throws ValidationException, IOException {
        return storePhotoIn(data, "posts");
    }

    /** The same for another folder of the upload folder (chat pictures are in "messages"). */
    static String storePhotoIn(InputStream data, String folderName) throws ValidationException, IOException {
        byte[] content = data.readNBytes(MAX_PHOTO_BYTES + 1);
        return storePhotoIn(content, folderName);
    }

    /** Checks a photo already read and stores a cleaned copy in the folder. */
    static String storePhotoIn(byte[] content, String folderName) throws ValidationException, IOException {
        if (content.length == 0) {
            throw refused("error.post.media.empty");
        }
        if (content.length > MAX_PHOTO_BYTES) {
            throw refused("error.post.photo.size");
        }
        String format = startsWith(content, JPEG_MARK) ? "jpeg" : startsWith(content, PNG_MARK) ? "png" : null;
        if (format == null) {
            throw refused("error.post.photo.type");
        }
        BufferedImage picture = fit(read(content, format));
        String name = randomName("jpg");
        Path folder = Files.createDirectories(folder(folderName));
        Path unfinished = folder.resolve(name + ".part");
        try {
            writeJpeg(picture, unfinished);
            Files.move(unfinished, folder.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            return name;
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /** Checks a video and stores it. Returns the random name of the stored file. */
    static String storeVideo(InputStream data) throws ValidationException, IOException {
        byte[] start = data.readNBytes(12);
        if (start.length == 0) {
            throw refused("error.post.media.empty");
        }
        String extension = isMp4(start) ? "mp4" : startsWith(start, WEBM_MARK) ? "webm" : null;
        if (extension == null) {
            throw refused("error.post.video.type");
        }
        String name = randomName(extension);
        Path folder = Files.createDirectories(folder("posts"));
        Path unfinished = folder.resolve(name + ".part");
        try {
            long size = start.length;
            try (OutputStream out = Files.newOutputStream(unfinished)) {
                out.write(start);
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = data.read(buffer)) > 0) {
                    size += read;
                    if (size > MAX_VIDEO_BYTES) {
                        throw refused("error.post.video.size");
                    }
                    out.write(buffer, 0, read);
                }
            }
            Files.move(unfinished, folder.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            return name;
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /** Returns the stored file, or null if it does not exist. */
    public static Path find(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return null;
        }
        Path file = folder("posts").resolve(storedName);
        return Files.isRegularFile(file) ? file : null;
    }

    /** A stored photo of another folder of the upload folder (event banners are in "events"), or null. */
    public static Path findIn(String storedName, String folderName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches() || !storedName.endsWith(".jpg")) {
            return null;
        }
        Path file = folder(folderName).resolve(storedName);
        return Files.isRegularFile(file) ? file : null;
    }

    /** Deletes a photo of another folder that nothing uses any more. */
    static void deleteIn(String storedName, String folderName) {
        Path file = findIn(storedName, folderName);
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOG.log(java.util.logging.Level.WARNING, "Could not delete a stored file: " + storedName, e);
        }
    }

    /** The content type of a stored file. */
    public static String contentType(String storedName) {
        if (storedName.endsWith(".mp4")) {
            return "video/mp4";
        }
        return storedName.endsWith(".webm") ? "video/webm" : "image/jpeg";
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
            // Nobody can open it any more, so the member's change is still complete.
            LOG.log(Level.WARNING, "An unused post file could not be deleted: " + storedName, e);
        }
    }

    /** An MP4 (ISO base media) file starts with the size of its first box and the word "ftyp". */
    private static boolean isMp4(byte[] start) {
        return start.length >= 8 && start[4] == 'f' && start[5] == 't' && start[6] == 'y' && start[7] == 'p';
    }

    private static BufferedImage read(byte[] content, String format) throws ValidationException {
        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(format);
        if (!readers.hasNext()) {
            throw refused("error.post.photo.type");
        }
        ImageReader reader = readers.next();
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width > MAX_SIDE || height > MAX_SIDE || width < MIN_SIDE || height < MIN_SIDE) {
                throw refused("error.post.photo.dimensions");
            }
            BufferedImage picture = reader.read(0);
            if (picture == null) {
                throw refused("error.post.photo.content");
            }
            return picture;
        } catch (IOException | RuntimeException e) {
            // A damaged picture, or a kind that Java cannot read, such as a CMYK JPEG.
            throw refused("error.post.photo.content");
        } finally {
            reader.dispose();
        }
    }

    /** The whole picture, at most LONGEST pixels on its longest side, on white for transparent pictures. */
    private static BufferedImage fit(BufferedImage picture) {
        int w = picture.getWidth();
        int h = picture.getHeight();
        double scale = Math.min(1.0, (double) LONGEST / Math.max(w, h));
        int width = Math.max(1, (int) Math.round(w * scale));
        int height = Math.max(1, (int) Math.round(h * scale));
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(picture, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private static void writeJpeg(BufferedImage picture, Path file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(0.86f);
        try (ImageOutputStream output = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(picture, null, null), settings);
        } finally {
            writer.dispose();
        }
    }

    static String randomName(String extension) {
        byte[] random = new byte[16];
        RANDOM.nextBytes(random);
        return HexFormat.of().formatHex(random) + "." + extension;
    }

    static boolean startsWith(byte[] content, byte[] mark) {
        if (content.length < mark.length) {
            return false;
        }
        for (int i = 0; i < mark.length; i++) {
            if (content[i] != mark[i]) {
                return false;
            }
        }
        return true;
    }

    /** A folder of the private upload folder. */
    static Path folder(String name) {
        String setting = AppSettings.get("upload.dir");
        Path uploads = setting.isEmpty()
                ? Path.of(System.getProperty("user.home"), "sirahub-uploads") : Path.of(setting);
        return uploads.resolve(name).toAbsolutePath().normalize();
    }

    private static ValidationException refused(String message) {
        return new ValidationException(Map.of("media", message));
    }
}
