package org.elis.ecommerce.mapper;

import org.elis.ecommerce.dto.order.OrderItemResponse;
import org.elis.ecommerce.dto.order.OrderResponse;
import org.elis.ecommerce.entity.Order;
import org.elis.ecommerce.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    @Mapping(target = "username", source = "user.username")
    OrderResponse toResponse(Order order);

    List<OrderResponse> toResponseList(List<Order> orders);

    @Mapping(target = "productId", source = "product.id")
    OrderItemResponse toItemResponse(OrderItem item);
}
