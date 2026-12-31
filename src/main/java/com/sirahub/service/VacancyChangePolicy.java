package com.sirahub.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Decides which changes to an approved vacancy need a new approval.
 *
 * Major: the type, category, salary, deadline or number of openings changes,
 * or the meaning of a text may change. Minor: only spaces, capital letters or a
 * clearly harmless spelling mistake change. Punctuation can change the meaning
 * ("No experience required", "No, experience required"), so it is major,
 * except a full stop at the very end. Everything that is not certainly minor
 * is major.
 */
final class VacancyChangePolicy {

    /** Every change of these fields is major. */
    private static final List<String> FACTS =
            List.of("type", "category", "salaryMin", "salaryMax", "deadline", "openings");

    private static final List<String> TEXTS = List.of("title", "location", "description", "responsibilities",
            "requirements", "experience", "education");

    private static final int MAX_CORRECTED_WORDS = 3;

    /** A dash or dot at the start of a line of a list. */
    private static final Pattern BULLET = Pattern.compile("(?m)^\\s*[•·*-]\\s+");

    /** A space before a mark, as in "skills , and". Not after a number: 10 ,000. */
    private static final Pattern SPACE_BEFORE_MARK =
            Pattern.compile("(?<![\\p{N}\\s])\\s+(?=[,;:!?)።፣፤፥፦]|\\.(?:\\s|$))");

    /** No space after a mark, as in "skills,and". Not before a number: 10,000. */
    private static final Pattern NO_SPACE_AFTER_MARK = Pattern.compile("(?<=[,;!?።፣፤፥፦])(?=\\p{L})");

    /** The full stop at the very end. Anywhere else it separates sentences: "No. Experience required". */
    private static final Pattern LAST_STOP = Pattern.compile("(?<=[\\p{L}\\p{N})])[.።]$");

    /** A word with the marks around it. */
    private static final Pattern WORD = Pattern.compile("([^\\p{L}]*)([\\p{L}\\p{M}]+)([^\\p{L}]*)");

    /** Amharic letters with the same sound, which are written in either way. */
    private static final String SAME_SOUND_FROM = "ሠሡሢሣሤሥሦሐሑሒሓሔሕሖኀኁኂኃኄኅኆዐዑዒዓዔዕዖፀፁፂፃፄፅፆ";
    private static final String SAME_SOUND_TO = "ሰሱሲሳሴስሶሀሁሂሃሄህሆሀሁሂሃሄህሆአኡኢኣኤእኦጸጹጺጻጼጽጾ";

    private static final Set<String> KNOWN_WORDS = readKnownWords();

    private VacancyChangePolicy() {
    }

    /** Returns the names of the fields with a major change. Both maps hold the form fields. */
    static List<String> majorChanges(Map<String, String> saved, Map<String, String> changed) {
        List<String> major = new ArrayList<>();
        for (String field : FACTS) {
            if (!Objects.equals(saved.get(field), changed.get(field))) {
                major.add(field);
            }
        }
        for (String field : TEXTS) {
            if (!isMinor(saved.get(field), changed.get(field))) {
                major.add(field);
            }
        }
        return major;
    }

    private static boolean isMinor(String before, String after) {
        if (Objects.equals(before, after)) {
            return true;
        }
        if (before == null || after == null) {
            return false;
        }
        // Bullets are only decoration while the lines stay the same. Otherwise they can split one thing into two.
        boolean withBullets = lines(before) != lines(after);
        List<String> oldWords = words(before, withBullets);
        List<String> newWords = words(after, withBullets);
        if (oldWords.size() != newWords.size()) {
            return false;
        }
        int corrected = 0;
        for (int i = 0; i < oldWords.size(); i++) {
            String oldWord = oldWords.get(i);
            String newWord = newWords.get(i);
            if (!oldWord.equals(newWord)) {
                corrected++;
                if (corrected > MAX_CORRECTED_WORDS || !isSpellingCorrection(oldWord, newWord)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The words of a text with their punctuation marks. Only the way the text
     * is set is left out: spaces, capital letters and the style of quotation
     * marks and dashes.
     */
    private static List<String> words(String text, boolean withBullets) {
        String plain = Normalizer.normalize(text, Normalizer.Form.NFC)
                .replace("፡፡", "።")
                .replaceAll("[‘’]", "'").replaceAll("[“”]", "\"")
                .replaceAll("[‐‑–—]", "-");
        plain = BULLET.matcher(plain).replaceAll(withBullets ? "• " : "");
        plain = SPACE_BEFORE_MARK.matcher(plain).replaceAll("");
        plain = NO_SPACE_AFTER_MARK.matcher(plain).replaceAll(" ");
        plain = LAST_STOP.matcher(plain.strip()).replaceAll("");
        return List.of(plain.toLowerCase(Locale.ROOT).strip().split("\\s+"));
    }

    private static long lines(String text) {
        return text.lines().filter(line -> !line.isBlank()).count();
    }

    private static boolean isSpellingCorrection(String oldWord, String newWord) {
        Matcher oldParts = WORD.matcher(oldWord);
        Matcher newParts = WORD.matcher(newWord);
        if (!oldParts.matches() || !newParts.matches()
                || !oldParts.group(1).equals(newParts.group(1)) || !oldParts.group(3).equals(newParts.group(3))) {
            return false;
        }
        String before = oldParts.group(2);
        String after = newParts.group(2);
        if (sameSound(before).equals(sameSound(after))) {
            return true;
        }
        // The first and last letter must stay, because they often carry the meaning: typical and atypical.
        return KNOWN_WORDS.contains(after) && !KNOWN_WORDS.contains(before)
                && before.charAt(0) == after.charAt(0)
                && before.charAt(before.length() - 1) == after.charAt(after.length() - 1)
                && differsByOneLetter(before, after);
    }

    private static String sameSound(String word) {
        StringBuilder result = new StringBuilder(word);
        for (int i = 0; i < result.length(); i++) {
            int index = SAME_SOUND_FROM.indexOf(result.charAt(i));
            if (index >= 0) {
                result.setCharAt(i, SAME_SOUND_TO.charAt(index));
            }
        }
        return result.toString();
    }

    /** One wrong, missing or extra letter, or two neighbours in the wrong order. */
    private static boolean differsByOneLetter(String a, String b) {
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) {
            i++;
        }
        String restA = a.substring(i);
        String restB = b.substring(i);
        if (restA.length() != restB.length()) {
            return restA.length() == restB.length() + 1 && restA.substring(1).equals(restB)
                    || restB.length() == restA.length() + 1 && restB.substring(1).equals(restA);
        }
        return restA.substring(1).equals(restB.substring(1))
                || restA.charAt(0) == restB.charAt(1) && restA.charAt(1) == restB.charAt(0)
                        && restA.substring(2).equals(restB.substring(2));
    }

    private static Set<String> readKnownWords() {
        try (InputStream in = VacancyChangePolicy.class.getResourceAsStream("/vacancy-words.txt")) {
            if (in == null) {
                throw new IllegalStateException("vacancy-words.txt is missing.");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return reader.lines().map(String::strip)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
