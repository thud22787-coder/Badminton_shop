package com.badminton.shop.order.service;

import com.badminton.shop.cart.entity.Cart;
import com.badminton.shop.cart.entity.CartItem;
import com.badminton.shop.cart.repository.CartItemRepository;
import com.badminton.shop.cart.repository.CartRepository;
import com.badminton.shop.catalog.entity.Brand;
import com.badminton.shop.catalog.entity.Category;
import com.badminton.shop.catalog.entity.Product;
import com.badminton.shop.catalog.entity.ProductStatus;
import com.badminton.shop.catalog.entity.ProductVariant;
import com.badminton.shop.catalog.repository.BrandRepository;
import com.badminton.shop.catalog.repository.CategoryRepository;
import com.badminton.shop.catalog.repository.ProductRepository;
import com.badminton.shop.catalog.repository.ProductVariantRepository;
import com.badminton.shop.common.exception.AppException;
import com.badminton.shop.common.exception.ErrorCode;
import com.badminton.shop.order.dto.CheckoutRequest;
import com.badminton.shop.order.dto.OrderDetailResponse;
import com.badminton.shop.order.entity.OrderStatus;
import com.badminton.shop.order.repository.OrderRepository;
import com.badminton.shop.payment.entity.PaymentMethod;
import com.badminton.shop.user.entity.Address;
import com.badminton.shop.user.entity.Role;
import com.badminton.shop.user.entity.User;
import com.badminton.shop.user.repository.AddressRepository;
import com.badminton.shop.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checkout là chỗ đắt tiền nhất: sai thì bán vượt kho hoặc tính sai tiền.
 * Chạy trên MySQL thật (Docker, cổng 3307) vì thứ cần kiểm chính là hành vi GIAO DỊCH —
 * mock repository không bắt được rollback thật.
 *
 * CỐ Ý KHÔNG dùng @Transactional ở tầng test: nếu test mở sẵn 1 transaction thì
 * checkout() sẽ join vào đó thay vì chạy transaction riêng, và khi checkout ném lỗi thì
 * rollback KHÔNG thực sự xảy ra ở DB — test "rollback khi hết hàng giữa chừng" sẽ luôn sai.
 * Đổi lại, dữ liệu test phải tự dọn trong @AfterEach.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderServiceCheckoutTest {

    @Autowired private OrderService orderService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductVariantRepository variantRepository;

    private User user;
    private Address address;
    private Product product;
    private Brand brand;
    private Category category;
    private final List<ProductVariant> createdVariants = new ArrayList<>();

    @BeforeEach
    void setUp() {
        String unique = UUID.randomUUID().toString().substring(0, 8);

        user = userRepository.save(User.builder()
                .email("checkout-test-" + unique + "@example.com")
                .passwordHash("$2a$10$khong-phai-hash-that-chi-dung-cho-test")
                .fullName("Checkout Test")
                .role(Role.CUSTOMER)
                .active(true)
                .build());

        address = addressRepository.save(Address.builder()
                .user(user).recipientName("Nguoi Nhan").phone("0900000000")
                .province("Ha Noi").district("Cau Giay").ward("Dich Vong").street("1 Test")
                .isDefault(true)
                .build());

        brand = brandRepository.save(Brand.builder()
                .name("Brand " + unique).slug("brand-" + unique).build());
        category = categoryRepository.save(Category.builder()
                .name("Cat " + unique).slug("cat-" + unique).build());

        product = productRepository.save(Product.builder()
                .brand(brand).category(category)
                .name("Vot Test " + unique).slug("vot-test-" + unique)
                .basePrice(new BigDecimal("1000000"))
                .status(ProductStatus.ACTIVE)
                .build());
    }

    /** Dọn theo đúng thứ tự khóa ngoại: orders -> cart -> variants -> product -> brand/category -> address/user. */
    @AfterEach
    void tearDown() {
        orderRepository.deleteAll(orderRepository.findByUserId(user.getId(), PageRequest.of(0, 100)).getContent());
        cartRepository.findByUserId(user.getId()).ifPresent(cartRepository::delete);
        variantRepository.deleteAll(createdVariants);
        productRepository.delete(product);
        brandRepository.delete(brand);
        categoryRepository.delete(category);
        addressRepository.delete(address);
        userRepository.delete(user);
        createdVariants.clear();
    }

    private ProductVariant giveVariant(String skuSuffix, int stock, BigDecimal priceOverride) {
        ProductVariant variant = variantRepository.save(ProductVariant.builder()
                .product(product)
                .sku("SKU-" + skuSuffix + "-" + UUID.randomUUID().toString().substring(0, 6))
                .variantName("Bien the " + skuSuffix)
                .priceOverride(priceOverride)
                .stockQuantity(stock)
                .build());
        createdVariants.add(variant);
        return variant;
    }

    private Cart giveCart() {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> cartRepository.save(Cart.builder().user(user).build()));
    }

    /**
     * Thêm 1 dòng vào giỏ. Ghi thẳng qua CartItemRepository chứ KHÔNG qua cart.getItems():
     * test không chạy trong transaction nào (xem javadoc của class) nên chạm vào collection
     * LAZY sẽ ném LazyInitializationException — open-in-view đang tắt, đúng như production.
     */
    private void giveCartWith(ProductVariant variant, int quantity) {
        cartItemRepository.save(CartItem.builder()
                .cart(giveCart()).variant(variant).quantity(quantity).build());
    }

    private int stockOf(ProductVariant variant) {
        return variantRepository.findById(variant.getId()).orElseThrow().getStockQuantity();
    }

    private CheckoutRequest codRequest() {
        return new CheckoutRequest(address.getId(), PaymentMethod.COD, null);
    }

    @Test
    @DisplayName("Checkout thành công: trừ đúng tồn kho, snapshot giá, xóa sạch giỏ hàng")
    void checkoutThanhCongThiTruKhoVaSnapshotGia() {
        ProductVariant variant = giveVariant("OK", 10, null);
        giveCartWith(variant, 3);

        OrderDetailResponse order = orderService.checkout(user.getId(), codRequest(), "127.0.0.1");

        assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.orderCode()).startsWith("BMT-");
        assertThat(order.items()).hasSize(1);
        // Giá snapshot = giá hiệu lực lúc mua (basePrice vì không có override/sale)
        assertThat(order.items().get(0).unitPrice()).isEqualByComparingTo("1000000");
        assertThat(order.items().get(0).lineTotal()).isEqualByComparingTo("3000000");
        assertThat(order.subtotalAmount()).isEqualByComparingTo("3000000");

        assertThat(stockOf(variant)).as("tồn kho phải bị trừ đúng số lượng đã mua").isEqualTo(7);
        assertThat(cartItemRepository.findByCartIdAndVariantId(giveCart().getId(), variant.getId()))
                .as("dòng hàng phải bị xóa khỏi giỏ sau khi đặt hàng").isEmpty();
    }

    @Test
    @DisplayName("Đơn từ 2 triệu được miễn phí ship, dưới ngưỡng thì thu 30k")
    void phiShipTinhTheoNguongMienPhi() {
        ProductVariant duoiNguong = giveVariant("CHEAP", 10, new BigDecimal("500000"));
        giveCartWith(duoiNguong, 1);

        OrderDetailResponse donNho = orderService.checkout(user.getId(), codRequest(), "127.0.0.1");
        assertThat(donNho.shippingFee()).isEqualByComparingTo("30000");
        assertThat(donNho.totalAmount()).isEqualByComparingTo("530000");

        // Dùng variant KHÁC cho đơn thứ hai: cart_items có unique (cart_id, variant_id).
        ProductVariant datNguong = giveVariant("BIG", 10, new BigDecimal("500000"));
        giveCartWith(datNguong, 4);   // 4 x 500k = 2 triệu -> đạt ngưỡng miễn phí ship

        OrderDetailResponse donLon = orderService.checkout(user.getId(), codRequest(), "127.0.0.1");
        assertThat(donLon.shippingFee()).isEqualByComparingTo("0");
        assertThat(donLon.totalAmount()).isEqualByComparingTo("2000000");
    }

    @Test
    @DisplayName("Hết hàng GIỮA CHỪNG vòng lặp: rollback toàn bộ, không trừ kho món nào")
    void hetHangGiuaChungThiRollbackToanBo() {
        ProductVariant duHang = giveVariant("ENOUGH", 10, null);
        ProductVariant thieuHang = giveVariant("SHORT", 1, null);
        giveCartWith(duHang, 2);
        giveCartWith(thieuHang, 5);   // yêu cầu 5 nhưng kho chỉ còn 1

        assertThatThrownBy(() -> orderService.checkout(user.getId(), codRequest(), "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.BUSINESS_RULE);

        // Đây chính là lý do checkout() cần 1 transaction bao trọn cả vòng lặp: món đầu tiên
        // ĐÃ bị trừ kho trước khi món thứ hai phát hiện thiếu hàng.
        assertThat(stockOf(duHang)).as("món đủ hàng KHÔNG được trừ kho khi cả đơn thất bại").isEqualTo(10);
        assertThat(stockOf(thieuHang)).isEqualTo(1);
        assertThat(orderRepository.findByUserId(user.getId(), PageRequest.of(0, 10)).getTotalElements())
                .as("không được để lại đơn hàng dở dang").isZero();
    }

    @Test
    @DisplayName("Giỏ hàng rỗng thì không tạo được đơn")
    void gioHangRongThiKhongDatDuocHang() {
        cartRepository.save(Cart.builder().user(user).build());

        assertThatThrownBy(() -> orderService.checkout(user.getId(), codRequest(), "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Giỏ hàng trống");
    }

    @Test
    @DisplayName("Sản phẩm bị admin ẩn sau khi bỏ vào giỏ thì không checkout được")
    void sanPhamBiAnThiKhongCheckoutDuoc() {
        ProductVariant variant = giveVariant("HIDDEN", 10, null);
        giveCartWith(variant, 1);

        product.setStatus(ProductStatus.HIDDEN);   // admin ẩn sản phẩm sau khi khách đã bỏ vào giỏ
        productRepository.saveAndFlush(product);

        assertThatThrownBy(() -> orderService.checkout(user.getId(), codRequest(), "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("không còn được bán");

        assertThat(stockOf(variant)).as("đơn thất bại thì không được trừ kho").isEqualTo(10);
    }
}
