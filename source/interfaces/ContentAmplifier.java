package interfaces;

import models.Post;

/**
 * Giao diện thể hiện năng lực khuếch đại độ lan tỏa của bài viết (DIP & ISP).
 */
public interface ContentAmplifier {

    /**
     * Mức điểm cộng độ nóng mà tác nhân này mang lại khi khuếch đại bài viết.
     */
    int getInfluenceBonus();

    /**
     * Kiểm tra điều kiện hiện tại có cho phép khuếch đại bài viết hay không.
     */
    boolean canAmplify(Post post);
}
