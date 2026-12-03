package ir.tax.trustedtaxpayers.interfaces.rest;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TaxpayerTaxProductControllerSecurityTest {

    @Test
    void allTaxpayerTaxProductOperationsRequireAdministratorAuthority() {
        PreAuthorize authorization = TaxpayerTaxProductController.class.getAnnotation(PreAuthorize.class);

        assertNotNull(authorization, "Controller must declare an authorization rule");
        assertEquals("hasAuthority('ADMIN')", authorization.value());
    }
}
