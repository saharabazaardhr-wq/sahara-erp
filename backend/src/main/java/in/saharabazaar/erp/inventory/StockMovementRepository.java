package in.saharabazaar.erp.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    /**
     * Available-to-sell from the inv.v_available_to_sell view (§4.6):
     * on_hand less reserved/quarantine, summed across matching rows.
     */
    @Query(value = """
            select coalesce(sum(available_to_sell),0) as availableToSell,
                   coalesce(sum(on_hand),0)           as onHand,
                   coalesce(sum(reserved),0)          as reserved
            from inv.v_available_to_sell
            where company_id = :companyId
              and product_id = :productId
              and ( :storeId is null or store_id = :storeId )
            """, nativeQuery = true)
    AvailabilityProjection availability(@Param("companyId") UUID companyId,
                                        @Param("productId") UUID productId,
                                        @Param("storeId") UUID storeId);

    interface AvailabilityProjection {
        java.math.BigDecimal getAvailableToSell();
        java.math.BigDecimal getOnHand();
        java.math.BigDecimal getReserved();
    }
}
