package org.elis.ecommerce.repository;

import org.elis.ecommerce.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // ---------- Query derivate ----------

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByUserUsername(String username);

    // ---------- @Query JPQL ----------

    /** Storico ordini di un utente, dal piu' recente. */
    @Query("select o from Order o where o.user.username = :username order by o.createdAt desc")
    List<Order> findOrderHistoryByUsername(@Param("username") String username);

    /** Singolo ordine solo se appartiene all'utente indicato (evita di leggere ordini altrui). */
    @Query("select o from Order o where o.id = :id and o.user.username = :username")
    Optional<Order> findByIdAndUsername(@Param("id") Long id, @Param("username") String username);
}
