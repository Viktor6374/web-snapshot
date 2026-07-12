package com.github.viktor6374.websnapshot.snapshot.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ContentHashTest {

    @Test
    void sha256_returnsDeterministicHexDigest() {
        String first = ContentHash.sha256("<html>test</html>");
        String second = ContentHash.sha256("<html>test</html>");

        assertThat(first).isEqualTo(second);
        assertThat(first).hasSize(64);
    }

    @Test
    void sha256_differsForDifferentContent() {
        String first = ContentHash.sha256("<html>one</html>");
        String second = ContentHash.sha256("<html>two</html>");

        assertThat(first).isNotEqualTo(second);
    }
}
