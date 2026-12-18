package org.elis.ecommerce.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.dto.product.ProductRequest;
import org.elis.ecommerce.dto.product.ProductResponse;
import org.elis.ecommerce.dto.product.StockUpdateRequest;
import org.elis.ecommerce.facade.ProductFacade;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET pubblici (catalogo). POST/PUT/PATCH/DELETE solo ROLE_ADMIN (vedi SecurityConfig).
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductFacade productFacade;

    /** Catalogo dei prodotti attivi. Con ?onlyAvailable=true esclude quelli con giacenza 0. */
    @GetMapping
    public List<ProductResponse> getCatalog(@RequestParam(defaultValue = "false") boolean onlyAvailable) {
        return productFacade.getCatalog(onlyAvailable);
    }

    @GetMapping("/search")
    public List<ProductResponse> search(@RequestParam String name) {
        return productFacade.search(name);
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productFacade.getProduct(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productFacade.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productFacade.update(id, request);
    }

    @PatchMapping("/{id}/stock")
    public ProductResponse updateStock(@PathVariable Long id, @Valid @RequestBody StockUpdateRequest request) {
        return productFacade.updateStock(id, request.stockQuantity());
    }

    /** Cancellazione logica (active=false). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) {
        productFacade.deactivate(id);
    }
}
