package com.medical.health.utils;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

/**
 * Generates human-readable document numbers such as {@code PO-20260719-4F2A1B}.
 *
 * <p>The random suffix keeps generation lock-free; the caller supplies an existence check so a
 * collision is retried rather than violating the unique constraint. The database constraint stays
 * the real guarantee — this only avoids the common case.</p>
 */
@Component
public class DocumentNumberGenerator {

    private static final DateTimeFormatter DATE_PART = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int MAX_ATTEMPTS = 5;
    private static final int SUFFIX_LENGTH = 6;

    /**
     * @param prefix   short document type prefix, e.g. {@code PO} or {@code TRF}
     * @param exists   returns {@code true} when the candidate number is already taken
     * @return a document number not currently present according to {@code exists}
     * @throws IllegalStateException if a free number could not be found within the retry budget
     */
    public String generate(String prefix, Predicate<String> exists) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = "%s-%s-%s".formatted(
                    prefix,
                    LocalDate.now().format(DATE_PART),
                    randomSuffix());
            if (!exists.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique %s number".formatted(prefix));
    }

    private String randomSuffix() {
        return java.util.UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, SUFFIX_LENGTH)
                .toUpperCase();
    }
}
