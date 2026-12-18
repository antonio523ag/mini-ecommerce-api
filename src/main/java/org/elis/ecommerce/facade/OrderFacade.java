package org.elis.ecommerce.facade;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.order.OrderResponse;
import org.elis.ecommerce.mapper.OrderMapper;
import org.elis.ecommerce.service.OrderService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional
public class OrderFacade {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    /** Checkout + mapping nella stessa transazione: un'eccezione annulla tutto. */
    public OrderResponse checkout(String username) {
        return orderMapper.toResponse(orderService.checkout(username));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(String username) {
        return orderMapper.toResponseList(orderService.findOrdersForUser(username));
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Long id, String username) {
        return orderMapper.toResponse(orderService.findOrderForUser(id, username));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderMapper.toResponseList(orderService.findAll());
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return orderMapper.toResponse(orderService.findById(id));
    }
}
