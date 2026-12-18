package org.elis.ecommerce.service;

import lombok.RequiredArgsConstructor;
import org.elis.ecommerce.entity.Product;
import org.elis.ecommerce.exception.DuplicateResourceException;
import org.elis.ecommerce.exception.ResourceNotFoundException;
import org.elis.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<Product> findAllActive() {
        return productRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Product> findAvailable() {
        return productRepository.findAvailableProducts();
    }

    @Transactional(readOnly = true)
    public List<Product> searchByName(String name) {
        return productRepository.searchActiveByName(name == null ? "" : name.trim());
    }

    /** Prodotto visibile nel catalogo (solo se attivo). */
    @Transactional(readOnly = true)
    public Product findActiveById(Long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prodotto", id));
    }

    /** Qualsiasi prodotto, anche disattivo (uso amministrativo). */
    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Prodotto", id));
    }

    public Product create(Product product) {
        if (productRepository.existsBySku(product.getSku())) {
            throw new DuplicateResourceException("Esiste gia' un prodotto con SKU " + product.getSku());
        }
        product.setId(null);
        return productRepository.save(product);
    }

    /**
     * Verifica che lo SKU non sia usato da un prodotto diverso da quello indicato.
     * Va chiamato PRIMA di modificare l'entity, altrimenti l'auto-flush di Hibernate
     * violerebbe il vincolo di unicita' prima del controllo.
     */
    @Transactional(readOnly = true)
    public void ensureSkuAvailable(String sku, Long productId) {
        if (sku != null && productRepository.existsBySkuAndIdNot(sku, productId)) {
            throw new DuplicateResourceException("Esiste gia' un prodotto con SKU " + sku);
        }
    }

    /** Salva un prodotto gia' modificato (es. dal mapper). */
    public Product update(Product product) {
        return productRepository.save(product);
    }

    public Product updateStock(Long id, int newStockQuantity) {
        if (newStockQuantity < 0) {
            throw new IllegalArgumentException("La giacenza non puo' essere negativa");
        }
        Product product = findById(id);
        product.setStockQuantity(newStockQuantity);
        return productRepository.save(product);
    }

    /** Cancellazione logica: il prodotto resta per lo storico ordini ma esce dal catalogo. */
    public void deactivate(Long id) {
        Product product = findById(id);
        product.setActive(false);
        productRepository.save(product);
    }
}
