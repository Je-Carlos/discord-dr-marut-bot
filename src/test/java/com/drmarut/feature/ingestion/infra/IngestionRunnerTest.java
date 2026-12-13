package com.drmarut.feature.ingestion.infra;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class IngestionRunnerTest {

    @Test
    void gitHeadReturnsCommitShaForRepositoryRoot() {
        assertThat(IngestionRunner.gitHead(Path.of("."))).matches("[0-9a-f]{40}");
    }

    @Test
    void gitHeadReturnsUnknownForNonRepositoryRootInsideARepository() {
        // target/ is inside this git working tree but is not a repository root:
        // resolving its SHA would mis-attribute the parent repo's HEAD.
        assertThat(IngestionRunner.gitHead(Path.of("target"))).isEqualTo("unknown");
    }
}
