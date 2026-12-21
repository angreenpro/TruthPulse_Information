package UI;

import enums.CommentStance;
import enums.InteractionType;
import enums.PostStatus;
import enums.ReactionType;
import java.util.Objects;

/**
 * Bản ghi bất biến chứa ảnh chụp một sự kiện mô phỏng để phát lại từng bước trên Swing UI.
 */
public record SimulationEvent(
        Type type,
        String postId,
        String username,
        String userRole,
        ReactionType reaction,
        InteractionType interaction,
        CommentStance stance,
        int effectiveVirality,
        PostStatus status,
        double suspicionScore,
        int reportCount,
        String message
) {
    public enum Type {
        PUBLISHED,
        REACTED,
        DISPUTED,
        VERIFIED
    }

    public SimulationEvent {
        Objects.requireNonNull(type, "Type khong duoc null");
        message = (message == null) ? "" : message;
    }
}
