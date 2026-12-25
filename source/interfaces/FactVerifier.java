package interfaces;

import enums.PostStatus;
import models.Post;

/**
 * Giao diện định danh năng lực thẩm định và kiểm chứng thông tin của chuyên gia (DIP & ISP).
 */
public interface FactVerifier {

    /**
     * Định danh duy nhất của chuyên gia kiểm chứng.
     */
    String getVerifierId();

    /**
     * Tên tổ chức kiểm chứng mà chuyên gia trực thuộc.
     */
    String getOrganization();

    /**
     * Thẩm định một bài viết và trả về trạng thái kiểm chứng đề xuất.
     */
    PostStatus verify(Post post);
}
