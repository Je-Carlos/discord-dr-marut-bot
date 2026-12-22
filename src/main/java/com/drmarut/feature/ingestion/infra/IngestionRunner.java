package com.drmarut.feature.ingestion.infra;

import com.drmarut.feature.ingestion.application.RuleIngestionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Runs PF2e conditions ingestion once when the {@code ingestion} profile is active. */
@Component
@Profile("ingestion")
public class IngestionRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(IngestionRunner.class);

    private final IngestionProperties properties;
    private final Pf2eFoundryImporter importer;
    private final RuleIngestionService ingestionService;

    public IngestionRunner(IngestionProperties properties, Pf2eFoundryImporter importer,
                           RuleIngestionService ingestionService) {
        this.properties = properties;
        this.importer = importer;
        this.ingestionService = ingestionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        Path root = Path.of(StringUtils.hasText(properties.pf2eRoot()) ? properties.pf2eRoot() : "pf2e-data");
        Path conditions = root.resolve("packs/pf2e/conditions");
        String version = gitHead(root);
        int count = ingestionService.runImport(importer, conditions, version);
        log.info("PF2e ingestion finished: {} condition entries imported from {}@{}",
                count, conditions, version);
    }

    static String gitHead(Path repoRoot) {
        // `git -C <dir>` walks up to a parent repository; only trust the SHA when
        // <dir> itself is the working-tree root, otherwise provenance would be wrong.
        String topLevel = gitFirstLine(repoRoot, "rev-parse", "--show-toplevel");
        if (topLevel == null || !samePath(Path.of(topLevel), repoRoot)) {
            log.warn("No git repository rooted at {}, using 'unknown'", repoRoot);
            return "unknown";
        }
        String head = gitFirstLine(repoRoot, "rev-parse", "HEAD");
        if (head == null || !head.matches("[0-9a-f]{7,64}")) {
            log.warn("Could not resolve git HEAD for {}, using 'unknown'", repoRoot);
            return "unknown";
        }
        return head;
    }

    private static boolean samePath(Path a, Path b) {
        try {
            return a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize());
        } catch (Exception e) {
            return false;
        }
    }

    private static String gitFirstLine(Path repoRoot, String... args) {
        try {
            ProcessBuilder builder = new ProcessBuilder("git", "-C", repoRoot.toString());
            builder.command().addAll(java.util.List.of(args));
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process process = builder.start();
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0) {
                return null;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                return line == null ? null : line.strip();
            }
        } catch (Exception e) {
            return null;
        }
    }
}
