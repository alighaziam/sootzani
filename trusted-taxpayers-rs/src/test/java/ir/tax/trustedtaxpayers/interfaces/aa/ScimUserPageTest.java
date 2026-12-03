package ir.tax.trustedtaxpayers.interfaces.aa;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScimUserPageTest {

    @Test
    void convertsScimOneBasedStartIndexToZeroBasedPage() {
        ScimUserPage page = new ScimUserPage(List.of(), 41, 20, 83L);

        assertEquals(2, page.page(20));
    }

    @Test
    void firstScimPageMapsToZero() {
        ScimUserPage page = new ScimUserPage(List.of(), 1, 10, 25L);

        assertEquals(0, page.page(10));
    }
}
