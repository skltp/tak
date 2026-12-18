/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import se.skltp.tak.web.entity.Locktb;
import se.skltp.tak.web.repository.LockRepository;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
public class LockServiceTests {

    LockService service;

    @Autowired
    LockRepository repository;

    @MockitoBean ConfigurationService configurationService;
    @MockitoBean AnvandareService anvandareService;

    @BeforeEach
    public void setUp() {
        service = new LockService(repository);
    }

    @Test
    public void testRetrieveLock() {
        Locktb locktb = service.retrieveLock();
        assertNotNull(locktb);
        assertEquals(1, locktb.getLocked());
    }

    @Test
    public void testRetrieveLockTwice() {
        Locktb locktb = service.retrieveLock();
        assertNotNull(locktb);
        assertEquals(1, locktb.getLocked());
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            service.retrieveLock();
        });
    }

    @Test
    public void testRetrieveReleaseRetrieveLock() {
        Locktb locktb = service.retrieveLock();
        assertNotNull(locktb);

        service.releaseLock(locktb);
        Locktb locktb2 = service.retrieveLock();
        assertNotNull(locktb2);
    }
}
