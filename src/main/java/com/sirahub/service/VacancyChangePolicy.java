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
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Decides which changes to an approved vacancy need a new approval.
 *
 * Major: the type, category, salary, deadline or number of openings changes,
 * or the meaning of a text may change. Minor: only spaces, capital letters,
 * punctuation or a clearly harmless spelling mistake change. Everything that
 * is not certainly minor is major.
 */
final class VacancyChangePolicy {

    /** Every change of these fields is major. */
    private static final List<String> FACTS =
            List.of("type", "category", "salaryMin", "salaryMax", "deadline", "openings");

    private static final List<String> TEXTS = List.of("title", "location", "description", "responsibilities",
            "requirements", "experience", "education");

    private static final int MAX_CORRECTED_WORDS = 3;

    /**
     * Punctuation that only separates words. A point before a letter or digit
     * (.NET, 1.5), signs in numbers (10,000 or 2-5) and a dash after a letter
     * (grade B-) are kept. So are other signs, as in C++, C#, 50% and "and/or".
     */
    private static final Pattern PUNCTUATION = Pattern.compile(
            "\\.(?![\\p{L}\\p{N}])"
            + "|[,:](?!\\p{N})|(?<!\\p{N})[,:]"
            + "|\\p{Pd}(?=\\p{L})|(?<!\\S)\\p{Pd}(?!\\S)"
            + "|(?<!\\p{N})['\"]|[;!?()\\[\\]*•·…\\p{Pi}\\p{Pf}፡።፣፤፥፦፧፨]");

    private static final Pattern LETTERS = Pattern.compile("[\\p{L}\\p{M}]+");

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
        List<String> oldWords = words(before);
        List<String> newWords = words(after);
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

    private static List<String> words(String text) {
        String plain = PUNCTUATION.matcher(Normalizer.normalize(text, Normalizer.Form.NFC)).replaceAll(" ");
        return List.of(plain.toLowerCase(Locale.ROOT).strip().split("\\s+"));
    }

    private static boolean isSpellingCorrection(String before, String after) {
        if (!LETTERS.matcher(before).matches() || !LETTERS.matcher(after).matches()) {
            return false;
        }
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
