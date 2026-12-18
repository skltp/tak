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
import se.skltp.tak.web.entity.TAKSettings;
import se.skltp.tak.web.repository.SettingsRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
public class SettingsServiceTests {

    SettingsService service;

    @Autowired
    SettingsRepository repository;

    @MockitoBean ConfigurationService configurationService;
    @MockitoBean AnvandareService anvandareService;

    @BeforeEach
    public void setUp() {
        service = new SettingsService(repository);
    }

    @Test
    public void testFindById() {
        Optional<TAKSettings> settings = service.findById(2L);
        assertTrue(settings.isPresent());
        assertEquals("alerter.mail.fromAddress", settings.get().getSettingName());
        assertEquals("pubAlert@server.com", settings.get().getSettingValue());
    }

    @Test
    public void testGetSettingValue() {
        String actual = service.getSettingValue("alerter.mail.fromAddress");
        assertEquals("pubAlert@server.com", actual);
    }
}
