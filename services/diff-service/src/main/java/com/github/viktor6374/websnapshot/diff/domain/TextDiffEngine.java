package com.github.viktor6374.websnapshot.diff.domain;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.AbstractDelta;
import com.github.difflib.patch.DeltaType;
import com.github.difflib.patch.Patch;
import com.github.viktor6374.websnapshot.messaging.api.dto.DiffChangeDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class TextDiffEngine {

    private TextDiffEngine() {
    }

    public static List<DiffChangeDto> computeChanges(String leftContent, String rightContent) {
        String left = leftContent == null ? "" : leftContent;
        String right = rightContent == null ? "" : rightContent;

        if (left.equals(right)) {
            return List.of();
        }

        List<String> leftLines = splitLines(left);
        List<String> rightLines = splitLines(right);
        Patch<String> patch = DiffUtils.diff(leftLines, rightLines);

        List<DiffChangeDto> changes = new ArrayList<>();
        for (AbstractDelta<String> delta : patch.getDeltas()) {
            changes.add(toChangeDto(delta));
        }
        return changes;
    }

    private static List<String> splitLines(String content) {
        return Arrays.asList(content.split("\n", -1));
    }

    private static DiffChangeDto toChangeDto(AbstractDelta<String> delta) {
        String oldText = String.join("\n", delta.getSource().getLines());
        String newText = String.join("\n", delta.getTarget().getLines());

        ChangeType changeType = switch (delta.getType()) {
            case INSERT -> ChangeType.ADDED;
            case DELETE -> ChangeType.REMOVED;
            case CHANGE -> ChangeType.CHANGED;
            case EQUAL -> throw new IllegalStateException("Unexpected EQUAL delta in patch");
        };

        return new DiffChangeDto(changeType.name(), oldText, newText);
    }
}
