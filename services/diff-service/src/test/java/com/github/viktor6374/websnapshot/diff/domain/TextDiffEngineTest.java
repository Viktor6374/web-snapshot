package com.github.viktor6374.websnapshot.diff.domain;

import com.github.viktor6374.websnapshot.messaging.api.dto.DiffChangeDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TextDiffEngineTest {

    @Test
    void computeChanges_returnsEmptyListForIdenticalContent() {
        List<DiffChangeDto> changes = TextDiffEngine.computeChanges(
                "<html>same</html>",
                "<html>same</html>"
        );

        assertThat(changes).isEmpty();
    }

    @Test
    void computeChanges_detectsAddedLine() {
        List<DiffChangeDto> changes = TextDiffEngine.computeChanges(
                "line1",
                "line1\nline2"
        );

        assertThat(changes).hasSize(1);
        assertThat(changes.getFirst().type()).isEqualTo("ADDED");
        assertThat(changes.getFirst().oldText()).isEmpty();
        assertThat(changes.getFirst().newText()).isEqualTo("line2");
    }

    @Test
    void computeChanges_detectsRemovedLine() {
        List<DiffChangeDto> changes = TextDiffEngine.computeChanges(
                "line1\nline2",
                "line1"
        );

        assertThat(changes).hasSize(1);
        assertThat(changes.getFirst().type()).isEqualTo("REMOVED");
        assertThat(changes.getFirst().oldText()).isEqualTo("line2");
        assertThat(changes.getFirst().newText()).isEmpty();
    }

    @Test
    void computeChanges_detectsChangedLine() {
        List<DiffChangeDto> changes = TextDiffEngine.computeChanges(
                "line1\nold",
                "line1\nnew"
        );

        assertThat(changes).hasSize(1);
        assertThat(changes.getFirst().type()).isEqualTo("CHANGED");
        assertThat(changes.getFirst().oldText()).isEqualTo("old");
        assertThat(changes.getFirst().newText()).isEqualTo("new");
    }

    @Test
    void computeChanges_detectsMultilineChangedBlock() {
        List<DiffChangeDto> changes = TextDiffEngine.computeChanges(
                "header\nold-block\nfooter",
                "header\nnew-block\nfooter"
        );

        assertThat(changes).hasSize(1);
        assertThat(changes.getFirst().type()).isEqualTo("CHANGED");
        assertThat(changes.getFirst().oldText()).isEqualTo("old-block");
        assertThat(changes.getFirst().newText()).isEqualTo("new-block");
    }
}
