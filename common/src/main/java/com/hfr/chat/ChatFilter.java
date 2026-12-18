package com.hfr.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Server chat substitutions loaded from one UTF-8 file. */
public final class ChatFilter {
    private static final int MAX_ENTRIES = 512;
    private static final String MASK = "***";

    private final Path file;
    private volatile Snapshot active;

    public ChatFilter(Path file) {
        this.file = file;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                ChatFilter.class.getResourceAsStream("/assets/hfr/chat-filter-defaults.txt"), StandardCharsets.UTF_8))) {
            active = read(reader);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read bundled chat filter entries", failure);
        }
    }

    public synchronized void reload() throws IOException {
        if (Files.notExists(file)) save(active);
        else active = readFile();
    }

    public List<String> entries() {
        List<String> entries = new ArrayList<>();
        for (String term : active.entries.keySet()) entries.add(term.trim());
        return entries;
    }

    public synchronized void change(String entry, boolean add) throws IOException {
        String term = entry.trim().toLowerCase(Locale.ROOT);
        validate(term);
        Snapshot current = Files.notExists(file) ? active : readFile();
        Map<String, String> entries = new LinkedHashMap<>(current.entries);
        List<String> lines = new ArrayList<>(current.lines);
        String existing = findEntry(entries, term);
        if (add) {
            if (existing != null) throw new IllegalArgumentException("That chat filter entry already exists.");
            if (entries.size() >= MAX_ENTRIES) throw new IllegalArgumentException("Chat filter entry limit reached.");
            entries.put(term, MASK);
            lines.add(term);
        } else {
            if (existing == null) throw new IllegalArgumentException("No such chat filter entry.");
            entries.remove(existing);
            lines.removeIf(line -> !line.trim().startsWith("#") && entryTerm(line).equals(existing));
        }
        Snapshot next = new Snapshot(entries, lines);
        save(next);
        active = next;
    }

    public boolean matches(String message) {
        Pattern pattern = active.pattern;
        return pattern != null && pattern.matcher(message).find();
    }

    public String filter(String message) {
        Snapshot snapshot = active;
        if (snapshot.pattern == null) return message;
        Matcher matcher = snapshot.pattern.matcher(message);
        if (!matcher.find()) return message;
        StringBuffer result = new StringBuffer();
        do {
            for (int index = 0; index < snapshot.replacements.size(); index++) {
                if (matcher.start(index + 1) < 0) continue;
                matcher.appendReplacement(result, Matcher.quoteReplacement(snapshot.replacements.get(index)));
                break;
            }
        } while (matcher.find());
        return matcher.appendTail(result).toString();
    }

    private Snapshot readFile() throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return read(reader);
        }
    }

    private static Snapshot read(BufferedReader reader) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        List<String> lines = new ArrayList<>();
        Set<String> terms = new HashSet<>();
        String line;
        int number = 0;
        while ((line = reader.readLine()) != null) {
            if (++number == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
            lines.add(line);
            if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
            int tab = line.indexOf('\t');
            String term = entryTerm(line);
            String replacement = tab < 0 ? MASK : line.substring(tab + 1);
            try {
                validate(term);
                if (!terms.add(term.trim())) throw new IllegalArgumentException("Duplicate entry.");
                if (terms.size() > MAX_ENTRIES) throw new IllegalArgumentException("Chat filter entry limit reached.");
                entries.put(term, replacement);
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Line " + number + ": " + invalid.getMessage(), invalid);
            }
        }
        return new Snapshot(entries, lines);
    }

    private static String entryTerm(String line) {
        int tab = line.indexOf('\t');
        return (tab < 0 ? line : line.substring(0, tab)).toLowerCase(Locale.ROOT);
    }

    private static String findEntry(Map<String, String> entries, String term) {
        for (String key : entries.keySet()) {
            if (key.trim().equals(term)) return key;
        }
        return null;
    }

    private static void validate(String term) {
        if (term.trim().isEmpty() || term.length() > 100 || term.startsWith("#")
                || term.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Use 1 to 100 characters without control characters or a leading #.");
        }
    }

    private void save(Snapshot snapshot) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "chat-filter-", ".tmp");
        try {
            Files.write(temporary, snapshot.lines, StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static final class Snapshot {
        final Map<String, String> entries;
        final List<String> lines;
        final Pattern pattern;
        final List<String> replacements = new ArrayList<>();

        Snapshot(Map<String, String> entries, List<String> lines) {
            this.entries = entries;
            this.lines = lines;
            List<String> ordered = new ArrayList<>(entries.keySet());
            ordered.sort((left, right) -> Integer.compare(right.length(), left.length()));
            List<String> alternatives = new ArrayList<>();
            for (String term : ordered) {
                alternatives.add("(" + regexify(term) + ")");
                replacements.add(entries.get(term));
            }
            pattern = alternatives.isEmpty() ? null : Pattern.compile(
                    String.join("|", alternatives), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        }
    }

    private static String regexify(String string) {

        StringBuilder pattern = new StringBuilder();
        boolean first = true;

        for (int c : string.codePoints().toArray()) {

            if (!first && Character.isLetterOrDigit(c) && c != 'Г' && c != 'μ' && c != 'Ω' && c != 'θ' && c != 'ฯ')
                pattern.append("[ \\.\\-_@$!#:;&\\(\\)\\-¶,\\.\\?+×÷=%/*€£￦¥¿¡^\\[\\]<>~`§μ¬Г´·\\{\\}©|¤Ωθฯ]{0,3}+");

            first = false;

            if(c == 'a') {
                pattern.append("[aäáàâåǎ]");
            } else if(c == 'c') {
                pattern.append("[cĉčćç]");
            } else if(c == 'e') {
                pattern.append("[eëéèêě]");
            } else if(c == 'i') {
                pattern.append("[iịǐíìîï]");
            } else if(c == 'j') {
                pattern.append("[jĵǰ]");
            } else if(c == 'm') {
                pattern.append("[mṃ]");
            } else if(c == 'n') {
                pattern.append("[nňṇńņ]");
            } else if(c == 'o') {
                pattern.append("[oöóòôǒọ]");
            } else if(c == 's') {
                pattern.append("[sŝšṣśşŝ]");
            } else if(c == 'u') {
                pattern.append("[uüúùûůǔụ]");
            } else {
                pattern.append(Pattern.quote(new String(Character.toChars(c))));
            }
        }

        return pattern.toString();
    }
}
