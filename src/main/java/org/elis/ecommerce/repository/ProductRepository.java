package org.elis.ecommerce.repository;

import jakarta.persistence.LockModeType;
import org.elis.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // ---------- Query derivate ----------

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    Optional<Product> findByIdAndActiveTrue(Long id);

    List<Product> findByActiveTrueOrderByNameAsc();

    // ---------- @Query JPQL ----------

    /** Prodotti attivi con giacenza > 0 (acquistabili subito). */
    @Query("select p from Product p where p.active = true and p.stockQuantity > 0 order by p.name asc")
    List<Product> findAvailableProducts();

    /** Ricerca case-insensitive sul nome tra i soli prodotti attivi. */
    @Query("select p from Product p where p.active = true and lower(p.name) like lower(concat('%', :name, '%')) order by p.name asc")
    List<Product> searchActiveByName(@Param("name") String name);

    /** Lettura con lock pessimistico usata dal checkout per scalare la giacenza in sicurezza. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);
}
