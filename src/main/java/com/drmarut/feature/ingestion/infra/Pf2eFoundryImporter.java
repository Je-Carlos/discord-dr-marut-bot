package com.drmarut.feature.ingestion.infra;

import com.drmarut.feature.ingestion.domain.GameSystem;
import com.drmarut.feature.ingestion.domain.ImportedRuleEntry;
import com.drmarut.feature.ingestion.domain.RuleSourceImporter;
import com.drmarut.feature.rulesearch.domain.QueryNormalizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Imports PF2e Foundry compendium entries: one JSON file per entry under
 * {@code packs/pf2e/<pack>/}. First slice: the {@code conditions} pack only.
 */
@Component
public class Pf2eFoundryImporter implements RuleSourceImporter {

    private static final Logger log = LoggerFactory.getLogger(Pf2eFoundryImporter.class);

    private static final Pattern LABELED_LINK = Pattern.compile("@[A-Za-z]+\\[[^\\]]+\\]\\{([^}]+)}");
    private static final Pattern TYPED_LINK = Pattern.compile("@([A-Za-z]+)\\[([^\\]]+)]");

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Path languageFile;

    @Autowired
    public Pf2eFoundryImporter(IngestionProperties properties) {
        Path root = Path.of(StringUtils.hasText(properties.pf2eRoot()) ? properties.pf2eRoot() : "pf2e-data");
        this.languageFile = root.resolve("static/lang/en.json");
    }

    Pf2eFoundryImporter(Path languageFile) {
        this.languageFile = languageFile;
    }

    @Override
    public String gameSystem() {
        return GameSystem.PF2E.name();
    }

    @Override
    public String sourceName() {
        return "foundryvtt/pf2e";
    }

    @Override
    public List<ImportedRuleEntry> importFrom(Path sourceDirectory, String sourceVersion) {
        if (sourceDirectory == null || !Files.isDirectory(sourceDirectory)) {
            throw new IllegalArgumentException("PF2E source directory not found: " + sourceDirectory);
        }
        JsonNode languageRoot = loadLanguageFile();
        try (Stream<Path> files = Files.list(sourceDirectory)) {
            List<Path> entries = files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
            if (entries.isEmpty()) {
                throw new IllegalStateException("no PF2E entries found in " + sourceDirectory);
            }
            return entries.stream().map(file -> toEntry(file, sourceVersion, languageRoot)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to list PF2E pack directory: " + sourceDirectory, e);
        }
    }

    private ImportedRuleEntry toEntry(Path file, String sourceVersion, JsonNode languageRoot) {
        try {
            String raw = Files.readString(file);
            JsonNode root = objectMapper.readTree(raw);
            JsonNode system = root.path("system");
            String title = root.path("name").asText(file.getFileName().toString());
            String entryType = root.path("type").asText("condition");
            String slug = file.getFileName().toString().replaceFirst("\\.json$", "");
            String descriptionHtml = system.path("description").path("value").asText("");
            String publication = system.path("publication").path("title").asText("").trim();
            String citation = (publication.isBlank() ? "PF2E" : publication)
                    + " — " + sourceName() + " @" + sourceVersion;
            return new ImportedRuleEntry(
                    gameSystem(),
                    entryType,
                    entryType + "/" + slug,
                    title,
                    QueryNormalizer.normalize(title),
                    List.of(),
                    cleanSummary(descriptionHtml, languageRoot),
                    raw,
                    citation);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to parse PF2E entry: " + file, e);
        }
    }

    private JsonNode loadLanguageFile() {
        if (languageFile == null || !Files.isRegularFile(languageFile)) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(languageFile.toFile());
        } catch (IOException e) {
            log.warn("Could not read PF2E language file {}, continuing without @Localize resolution",
                    languageFile, e);
            return objectMapper.createObjectNode();
        }
    }

    // Foundry markup -> plain text. @UUID[...] keeps the name segment, @UUID[...]{label} keeps
    // the label, @Check[flat|...] becomes "flat check", @Localize[key] resolves from en.json,
    // unknown markup types are dropped rather than leaked into the summary.
    static String cleanSummary(String html, JsonNode languageRoot) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String text = LABELED_LINK.matcher(html).replaceAll(match -> match.group(1));
        text = TYPED_LINK.matcher(text).replaceAll(match -> switch (match.group(1)) {
            case "UUID" -> {
                String target = match.group(2);
                yield target.substring(target.lastIndexOf('.') + 1);
            }
            case "Check" -> match.group(2).startsWith("flat|") ? "flat check" : "check";
            case "Localize" -> resolveLocalize(languageRoot, match.group(2));
            default -> "";
        });
        return text.replace("</p>", " ")
                .replace("<br>", " ")
                .replace("<br/>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&amp;", "&")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String resolveLocalize(JsonNode languageRoot, String key) {
        JsonNode node = languageRoot;
        for (String segment : key.split("\\.")) {
            node = node == null ? null : node.get(segment);
            if (node == null) {
                return "";
            }
        }
        return node.isTextual() ? node.asText("") : "";
    }
}
