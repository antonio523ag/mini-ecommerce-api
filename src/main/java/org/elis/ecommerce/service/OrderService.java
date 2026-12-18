package org.elis.ecommerce.service;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.entity.Cart;
import org.elis.ecommerce.entity.CartItem;
import org.elis.ecommerce.entity.Coupon;
import org.elis.ecommerce.entity.Order;
import org.elis.ecommerce.entity.OrderItem;
import org.elis.ecommerce.entity.OrderStatus;
import org.elis.ecommerce.entity.Product;
import org.elis.ecommerce.exception.EmptyCartException;
import org.elis.ecommerce.exception.OutOfStockException;
import org.elis.ecommerce.exception.ResourceNotFoundException;
import org.elis.ecommerce.repository.OrderRepository;
import org.elis.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final CartService cartService;
    private final CouponService couponService;
    private final PricingService pricingService;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final Clock clock;

    /**
     * Checkout transazionale:
     * <ol>
     *   <li>carrello vuoto -> {@link EmptyCartException}</li>
     *   <li>se c'e' un coupon lo rivalida (puo' essere scaduto nel frattempo)</li>
     *   <li>per ogni riga rilegge il prodotto con lock, verifica e scala la giacenza;
     *       se insufficiente -> {@link OutOfStockException} e ROLLBACK di tutte le scalature gia' fatte</li>
     *   <li>crea Order + OrderItem congelando nome e prezzo unitario</li>
     *   <li>svuota il carrello</li>
     * </ol>
     */
    @Transactional
    public Order checkout(String username) {
        Cart cart = cartService.getCartForUser(username);
        if (cart.isEmpty()) {
            throw new EmptyCartException();
        }

        Coupon coupon = cart.getAppliedCoupon();
        if (coupon != null) {
            BigDecimal subtotal = pricingService.calculateSubtotal(cart.getItems());
            couponService.validateCoupon(coupon.getCode(), subtotal);
        }
        PriceBreakdown pricing = pricingService.calculate(cart.getItems(), coupon);

        Order order = Order.builder()
                .user(cart.getUser())
                .createdAt(LocalDateTime.now(clock))
                .status(OrderStatus.CONFIRMED)
                .subtotal(pricing.subtotal())
                .discountAmount(pricing.discount())
                .shippingCost(pricing.shippingCost())
                .total(pricing.total())
                .couponCode(pricing.couponApplied() ? coupon.getCode() : null)
                .build();

        for (CartItem item : cart.getItems()) {
            Long productId = item.getProduct().getId();
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Prodotto", productId));

            int requested = item.getQuantity();
            if (!product.isAvailable() || product.getStockQuantity() < requested) {
                throw new OutOfStockException(product.getId(), product.getName(),
                        requested, product.isAvailable() ? product.getStockQuantity() : 0);
            }
            product.setStockQuantity(product.getStockQuantity() - requested);
            productRepository.save(product);

            order.addItem(OrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(product.getPrice())
                    .quantity(requested)
                    .lineTotal(pricingService.calculateLineTotal(product.getPrice(), requested))
                    .build());
        }

        Order saved = orderRepository.save(order);
        cartService.clearCart(cart);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Order> findOrdersForUser(String username) {
        return orderRepository.findOrderHistoryByUsername(username);
    }

    @Transactional(readOnly = true)
    public Order findOrderForUser(Long orderId, String username) {
        return orderRepository.findByIdAndUsername(orderId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Ordine", orderId));
    }

    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Order findById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Ordine", orderId));
    }
}
