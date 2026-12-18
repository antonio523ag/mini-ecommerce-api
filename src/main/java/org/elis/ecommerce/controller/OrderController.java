package org.elis.ecommerce.controller;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.order.OrderResponse;
import org.elis.ecommerce.facade.OrderFacade;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CUSTOMER: checkout e storico dei propri ordini (/my).
 * ADMIN: tutti gli ordini.
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderFacade orderFacade;

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(Authentication authentication) {
        return orderFacade.checkout(authentication.getName());
    }

    @GetMapping("/my")
    public List<OrderResponse> getMyOrders(Authentication authentication) {
        return orderFacade.getMyOrders(authentication.getName());
    }

    /** 404 anche se l'ordine esiste ma appartiene a un altro utente. */
    @GetMapping("/my/{id}")
    public OrderResponse getMyOrder(Authentication authentication, @PathVariable Long id) {
        return orderFacade.getMyOrder(id, authentication.getName());
    }

    @GetMapping
    public List<OrderResponse> getAllOrders() {
        return orderFacade.getAllOrders();
    }

    @GetMapping("/{id}")
    public OrderResponse getOrder(@PathVariable Long id) {
        return orderFacade.getOrder(id);
    }
}
