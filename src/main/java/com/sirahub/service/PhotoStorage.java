package com.sirahub.service;

import com.sirahub.util.AppSettings;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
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
 * Keeps profile photos in the folder "photos" inside the private upload
 * folder, outside the web application, like the CVs (NFR-07).
 *
 * Only JPEG and PNG pictures of at most 2 MB are accepted. The server reads
 * every picture and saves a new square JPEG of it. So a file that only looks
 * like a picture is refused, and nothing hidden in the original, such as the
 * place where a photo was taken, is kept.
 */
public final class PhotoStorage {

    /** 2 MB. Also written in the messages in src/main/resources/i18n. */
    static final int MAX_BYTES = 2 * 1024 * 1024;

    /** Larger pictures would need too much memory to read. */
    private static final int MAX_SIDE = 6000;
    private static final int MIN_SIDE = 100;
    /** Cover pictures: 4 times as wide as high, at most this wide. */
    private static final int COVER_RATIO = 4;
    private static final int COVER_WIDTH = 1584;
    private static final String COVERS = "covers";
    /** The saved photo is a square of this size at most. */
    private static final int SIZE = 400;

    private static final byte[] JPEG_MARK = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MARK = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private static final Pattern STORED_NAME = Pattern.compile("[0-9a-f]{32}\\.jpg");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOG = Logger.getLogger(PhotoStorage.class.getName());

    private PhotoStorage() {
    }

    /**
     * Checks a picture and stores a cleaned copy.
     *
     * @return the random name of the stored file
     * @throws ValidationException if the picture is not allowed
     */
    static String store(InputStream data) throws ValidationException, IOException {
        return store(data, "photos", "photo");
    }

    /**
     * Checks a cover picture and stores a cleaned copy: the middle of the
     * picture in the shape of the cover (4 by 1), at most 1584 pixels wide.
     */
    static String storeCover(InputStream data) throws ValidationException, IOException {
        return store(data, COVERS, "cover");
    }

    /** Returns the stored cover file, or null if it does not exist. */
    public static Path findCover(String storedName) {
        return find(COVERS, storedName);
    }

    /** Deletes a cover file that nothing in the database uses any more. */
    static void deleteCover(String storedName) {
        delete(COVERS, storedName);
    }

    private static String store(InputStream data, String folderName, String field)
            throws ValidationException, IOException {
        byte[] content = data.readNBytes(MAX_BYTES + 1);
        if (content.length == 0) {
            throw refused(field, "error.photo.choose");
        }
        if (content.length > MAX_BYTES) {
            throw refused(field, "error.photo.size");
        }
        String format = startsWith(content, JPEG_MARK) ? "jpeg" : startsWith(content, PNG_MARK) ? "png" : null;
        if (format == null) {
            throw refused(field, "error.photo.type");
        }
        BufferedImage picture = read(content, format, field);

        byte[] random = new byte[16];
        RANDOM.nextBytes(random);
        String name = HexFormat.of().formatHex(random) + ".jpg";
        Path folder = Files.createDirectories(folder(folderName));
        // The file gets its final name only when it is complete.
        Path unfinished = folder.resolve(name + ".part");
        try {
            writeJpeg(COVERS.equals(folderName) ? wide(picture) : square(picture), unfinished);
            Files.move(unfinished, folder.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            return name;
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /** Returns the stored file, or null if it does not exist. */
    public static Path find(String storedName) {
        return find("photos", storedName);
    }

    private static Path find(String folderName, String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return null;
        }
        Path file = folder(folderName).resolve(storedName);
        return Files.isRegularFile(file) ? file : null;
    }

    /** Deletes a file that nothing in the database uses any more. */
    static void delete(String storedName) {
        delete("photos", storedName);
    }

    private static void delete(String folderName, String storedName) {
        Path file = find(folderName, storedName);
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // Nobody can open it any more, so the user's change is still complete.
            LOG.log(Level.WARNING, "An unused photo file could not be deleted: " + storedName, e);
        }
    }

    /** Reads the picture after checking its size, so a small file cannot claim a huge picture. */
    private static BufferedImage read(byte[] content, String format, String field) throws ValidationException {
        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(format);
        if (!readers.hasNext()) {
            throw refused(field, "error.photo.type");
        }
        ImageReader reader = readers.next();
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            reader.setInput(input, true, true);
            int width = reader.getWidth(0);
            int height = reader.getHeight(0);
            if (width > MAX_SIDE || height > MAX_SIDE) {
                throw refused(field, "error.photo.dimensions");
            }
            if (width < MIN_SIDE || height < MIN_SIDE) {
                throw refused(field, "error.photo.small");
            }
            BufferedImage picture = reader.read(0);
            if (picture == null) {
                throw refused(field, "error.photo.content");
            }
            return picture;
        } catch (IOException | RuntimeException e) {
            // A damaged picture, or a kind that Java cannot read, such as a CMYK JPEG.
            throw refused(field, "error.photo.content");
        } finally {
            reader.dispose();
        }
    }

    /** The middle square of the picture, on white for transparent pictures. */
    private static BufferedImage square(BufferedImage picture) {
        int side = Math.min(picture.getWidth(), picture.getHeight());
        int size = Math.min(side, SIZE);
        int x = (picture.getWidth() - side) / 2;
        int y = (picture.getHeight() - side) / 2;
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, size, size);
            graphics.drawImage(picture, 0, 0, size, size, x, y, x + side, y + side, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    /** The middle of the picture in the shape of a cover, on white for transparent pictures. */
    private static BufferedImage wide(BufferedImage picture) {
        int width = picture.getWidth();
        int height = Math.min(picture.getHeight(), width / COVER_RATIO);
        width = height * COVER_RATIO;
        int x = (picture.getWidth() - width) / 2;
        int y = (picture.getHeight() - height) / 2;
        int outWidth = Math.min(width, COVER_WIDTH);
        int outHeight = Math.max(1, outWidth / COVER_RATIO);
        BufferedImage result = new BufferedImage(outWidth, outHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, outWidth, outHeight);
            graphics.drawImage(picture, 0, 0, outWidth, outHeight, x, y, x + width, y + height, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private static void writeJpeg(BufferedImage picture, Path file) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam settings = writer.getDefaultWriteParam();
        settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        settings.setCompressionQuality(0.88f);
        try (ImageOutputStream output = ImageIO.createImageOutputStream(file.toFile())) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(picture, null, null), settings);
        } finally {
            writer.dispose();
        }
    }

    private static boolean startsWith(byte[] content, byte[] mark) {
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

    private static Path folder(String folderName) {
        String setting = AppSettings.get("upload.dir");
        Path uploads = setting.isEmpty()
                ? Path.of(System.getProperty("user.home"), "sirahub-uploads") : Path.of(setting);
        return uploads.resolve(folderName).toAbsolutePath().normalize();
    }

    private static ValidationException refused(String field, String message) {
        return new ValidationException(Map.of(field, message));
    }
}
