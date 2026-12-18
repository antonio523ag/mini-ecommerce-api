package org.elis.ecommerce.facade;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.product.ProductRequest;
import org.elis.ecommerce.dto.product.ProductResponse;
import org.elis.ecommerce.entity.Product;
import org.elis.ecommerce.mapper.ProductMapper;
import org.elis.ecommerce.service.ProductService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional
public class ProductFacade {

    private final ProductService productService;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public List<ProductResponse> getCatalog(boolean onlyAvailable) {
        List<Product> products = onlyAvailable ? productService.findAvailable() : productService.findAllActive();
        return productMapper.toResponseList(products);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String name) {
        return productMapper.toResponseList(productService.searchByName(name));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return productMapper.toResponse(productService.findActiveById(id));
    }

    public ProductResponse create(ProductRequest request) {
        Product created = productService.create(productMapper.toEntity(request));
        return productMapper.toResponse(created);
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productService.findById(id);
        productService.ensureSkuAvailable(request.sku(), id);
        productMapper.updateEntity(request, product);
        return productMapper.toResponse(productService.update(product));
    }

    public ProductResponse updateStock(Long id, int stockQuantity) {
        return productMapper.toResponse(productService.updateStock(id, stockQuantity));
    }

    public void deactivate(Long id) {
        productService.deactivate(id);
    }
}
