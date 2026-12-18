package org.elis.ecommerce.mapper;

import org.elis.ecommerce.dto.product.ProductRequest;
import org.elis.ecommerce.dto.product.ProductResponse;
import org.elis.ecommerce.entity.Product;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {

    ProductResponse toResponse(Product product);

    List<ProductResponse> toResponseList(List<Product> products);

    /** Nuovo prodotto: id generato dal DB, active=true se non specificato. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", source = "active", defaultValue = "true")
    Product toEntity(ProductRequest request);

    /** Aggiornamento in-place: i campi null della request non sovrascrivono quelli esistenti. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    void updateEntity(ProductRequest request, @MappingTarget Product product);
}
