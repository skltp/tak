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
import se.skltp.tak.core.entity.Tjanstekontrakt;
import se.skltp.tak.web.dto.FilterCondition;
import se.skltp.tak.web.dto.ListFilter;
import se.skltp.tak.web.dto.PagedEntityList;
import se.skltp.tak.web.repository.QueryGenerator;
import se.skltp.tak.web.repository.QueryGeneratorImpl;
import se.skltp.tak.web.repository.TjanstekontraktRepository;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
public class TjanstekontraktServiceTests {

    TjanstekontraktService service;

    @Autowired
    TjanstekontraktRepository repository;

    @MockitoBean ConfigurationService configurationService;
    @MockitoBean AnvandareService anvandareService;

    @BeforeEach
    public void setUp() {
        QueryGenerator<Tjanstekontrakt> queryGenerator = new QueryGeneratorImpl<>();
        service = new TjanstekontraktService(repository, queryGenerator);
    }

    @Test
    public void testGetTjanstekontraktByNamnrymdNotFound() {
        Tjanstekontrakt result = service.getTjanstekontraktByNamnrymd("wrong");
        assertNull(result);
    }

    @Test
    public void testGetTjanstekontraktByNamnrymdFound() {
        Tjanstekontrakt result = service.getTjanstekontraktByNamnrymd("urn:riv:itintegration:engagementindex:FindContentResponder:1");
        assertNotNull(result);
        assertEquals(14L, result.getId());
        assertEquals(false, result.getDeleted());
    }

    @Test
    public void testUnfilteredList() {
        PagedEntityList<Tjanstekontrakt> result = service.getEntityList(0, 100, new ArrayList<>(),
            null, false, false);
        assertNotNull(result);
        assertEquals(9, result.getContent().size());
    }

    @Test
    public void testFilterListNamnrymdContainsCaseInsensitive() {
        List<ListFilter> filters = new ArrayList<>();
        filters.add(new ListFilter("namnrymd", FilterCondition.CONTAINS, "servicecontract"));
        PagedEntityList<Tjanstekontrakt> result = service.getEntityList(0, 100, filters, null, false, false);
        assertNotNull(result);
        assertEquals(2, result.getContent().size());
    }

    @Test
    public void testFilterListBeskrivningBegins() {
        List<ListFilter> filters = new ArrayList<>();
        filters.add(new ListFilter("beskrivning", FilterCondition.STARTS_WITH, "U"));
        PagedEntityList<Tjanstekontrakt> result = service.getEntityList(0, 100, filters, null, false, false);
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
    }

    @Test
    public void testFilterListMajorVersionEquals() {
        List<ListFilter> filters = new ArrayList<>();
        filters.add(new ListFilter("majorVersion", FilterCondition.EQUALS, "1"));
        PagedEntityList<Tjanstekontrakt> result = service.getEntityList(0, 100, filters, null, false, false);
        assertNotNull(result);
        assertEquals(9, result.getContent().size());
    }

    @Test
    public void testDeleteWhenNotUsedAndNotPublished() {
        boolean result = service.delete(18L, "admin");
        assertTrue(result);
        assertFalse(service.findById(18L).isPresent());
    }

    @Test
    public void testDeleteWhenUsedInVagval() {
        boolean result = service.delete(15L, "admin");
        assertFalse(result);
        assertTrue(service.findById(15L).isPresent());
        assertFalse(service.findById(15L).get().getDeleted());
    }

    @Test
    public void testDeleteWhenUsedInAnropsbehorighet() {
        boolean result = service.delete(11L, "admin");
        assertFalse(result);
        assertTrue(service.findById(11L).isPresent());
        assertFalse(service.findById(11L).get().getDeleted());
    }

    @Test
    public void getUnmatchedEntityListByAnropsbehorighetSortedDesc() {
        PagedEntityList<Tjanstekontrakt> result = service.getUnmatchedEntityList(0, 10, "namnrymd", true, "Anropsbehorighet");
        assertNotNull(result);
        assertEquals(3, result.getSize());
        Tjanstekontrakt first = (Tjanstekontrakt) result.getContent().get(0);
        assertEquals("urn:riv:itintegration:registry:UnpublishedContract:1", first.getNamnrymd());
    }

    @Test
    public void getUnmatchedEntityListByAnropsbehorighetMultiPage() {
        PagedEntityList<Tjanstekontrakt> result = service.getUnmatchedEntityList(2, 2, "id", false, "Anropsbehorighet");
        assertNotNull(result);
        assertEquals(3, result.getTotalElements());
        assertEquals(1, result.getSize());
        assertEquals(2, result.getTotalPages());
    }
}
