package com.badminton.shop.review.service;

import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.common.dto.PageResponse;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.review.dto.ReviewRequest;
import com.badminton.shop.review.dto.ReviewResponse;
import com.badminton.shop.review.entity.Review;
import com.badminton.shop.review.repository.ReviewRepository;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Đánh giá sản phẩm. Mỗi user chỉ đánh giá 1 sản phẩm 1 lần (unique DB + check ở service
 * để trả lỗi đẹp). rating_avg/rating_count của Product được tính lại ở tầng service trong
 * CÙNG transaction với thao tác ghi review — không dùng trigger DB để giữ logic ở một chỗ.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listByProductSlug(String slug, int page, int size) {
        Product product = findVisibleProductOrThrow(slug);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Review> result = reviewRepository.findByProductId(product.getId(), pageable);
        return PageResponse.from(result.map(ReviewResponse::from));
    }

    @Transactional
    public ReviewResponse create(Long userId, String slug, ReviewRequest request) {
        Product product = findVisibleProductOrThrow(slug);

        if (reviewRepository.existsByProductIdAndUserId(product.getId(), userId)) {
            throw AppException.conflict("Bạn đã đánh giá sản phẩm này rồi — hãy sửa đánh giá cũ");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));

        Review review = reviewRepository.save(Review.builder()
                .product(product)
                .user(user)
                .rating(request.rating())
                .comment(blankToNull(request.comment()))
                .build());

        recalculateRating(product);
        return ReviewResponse.from(review);
    }

    @Transactional
    public ReviewResponse update(Long userId, Long reviewId, ReviewRequest request) {
        Review review = findOwnedReviewOrThrow(userId, reviewId);

        review.setRating(request.rating());
        review.setComment(blankToNull(request.comment()));

        recalculateRating(review.getProduct());
        return ReviewResponse.from(review);
    }

    @Transactional
    public void delete(Long userId, Long reviewId) {
        Review review = findOwnedReviewOrThrow(userId, reviewId);
        Product product = review.getProduct();

        reviewRepository.delete(review);
        reviewRepository.flush();   // phải xóa thật trước khi tính lại AVG/COUNT
        recalculateRating(product);
    }

    /** Kiểm duyệt: STAFF/ADMIN xóa review vi phạm của bất kỳ ai (xem ADR-015). */
    @Transactional
    public void deleteByModerator(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đánh giá"));
        Product product = review.getProduct();

        reviewRepository.delete(review);
        reviewRepository.flush();
        recalculateRating(product);
    }

    /**
     * Ghi lại rating_avg (làm tròn 2 chữ số, khớp DECIMAL(3,2)) và rating_count.
     * Gọi sau MỌI thay đổi review, không chỉ lúc tạo mới.
     */
    private void recalculateRating(Product product) {
        Double average = reviewRepository.averageRatingByProductId(product.getId());
        long count = reviewRepository.countByProductId(product.getId());

        product.setRatingAvg(average == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP));
        product.setRatingCount((int) count);
    }

    /** Không cho đánh giá/xem đánh giá của sản phẩm đã bị ẩn (giống ProductService.getBySlug). */
    private Product findVisibleProductOrThrow(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sản phẩm: " + slug));
        if (product.getStatus() == ProductStatus.HIDDEN) {
            throw AppException.notFound("Không tìm thấy sản phẩm: " + slug);
        }
        return product;
    }

    private Review findOwnedReviewOrThrow(Long userId, Long reviewId) {
        return reviewRepository.findByIdAndUserId(reviewId, userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đánh giá của bạn"));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
