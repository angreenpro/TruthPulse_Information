package interfaces;

import enums.InteractionType;
import java.util.List;
import java.util.Map;
import models.engagement.Comment;
import models.engagement.Interaction;

/**
 * Giao diện cho các thực thể có khả năng tiếp nhận tương tác cảm xúc và bình luận.
 */
public interface Interactable {

    void addInteraction(Interaction interaction);

    void addComment(Comment comment);

    List<Interaction> getInteractions();

    List<Comment> getComments();

    Map<InteractionType, Long> getInteractionStats();
}
