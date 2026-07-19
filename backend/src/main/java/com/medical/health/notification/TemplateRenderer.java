package com.medical.health.notification;

import com.medical.health.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Substitutes {@code {{placeholder}}} variables in notification templates.
 *
 * <p>A missing variable is an error rather than a blank or a left-over placeholder: sending a
 * patient "Dear {{patientName}}" is worse than failing loudly and letting the message be fixed.</p>
 */
@Component
public class TemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*}}");

    /**
     * @param template template text, may be {@code null} for channels without a subject
     * @param variables values to substitute, keyed by placeholder name
     * @return the rendered text, or {@code null} when {@code template} is {@code null}
     * @throws BadRequestException if the template references a variable that was not supplied
     */
    public String render(String template, Map<String, String> variables) {
        if (template == null) {
            return null;
        }
        Map<String, String> safeVariables = variables == null ? Map.of() : variables;

        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder rendered = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = safeVariables.get(name);
            if (value == null) {
                throw new BadRequestException("Missing value for template variable '%s'".formatted(name));
            }
            matcher.appendReplacement(rendered, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(rendered);
        return rendered.toString();
    }

    /**
     * Extracts the placeholder names a template expects, in order of first appearance.
     */
    public Set<String> extractVariables(String... templates) {
        Set<String> names = new LinkedHashSet<>();
        for (String template : templates) {
            if (template == null) {
                continue;
            }
            Matcher matcher = PLACEHOLDER.matcher(template);
            while (matcher.find()) {
                names.add(matcher.group(1));
            }
        }
        return names;
    }
}
