package in.saharabazaar.erp.catalogue;

import in.saharabazaar.erp.catalogue.dto.ProductResponse;
import in.saharabazaar.erp.common.MasterStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Unit test for the Product -> ProductResponse mapping (Testing: JUnit, Blueprint §16). */
class ProductResponseTest {

    @Test
    void mapsAllCoreFields() {
        Product p = new Product();
        p.setSku("SKU001");
        p.setName("Atta 5kg");
        p.setSellingPrice(new BigDecimal("250.00"));
        p.setStatus(MasterStatus.ACTIVE);
        p.setFoodFlag(true);

        ProductResponse r = ProductResponse.from(p);

        assertEquals("SKU001", r.sku());
        assertEquals("Atta 5kg", r.name());
        assertEquals(new BigDecimal("250.00"), r.sellingPrice());
        assertEquals(MasterStatus.ACTIVE, r.status());
        assertEquals(true, r.foodFlag());
    }
}
