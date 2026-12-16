/*
 * Copyright © 2014-2026 Inera.
 * Copyright owner URL: https://www.inera.se/
 * SKLTP overview page: https://inera.atlassian.net/wiki/spaces/SKLTP/overview
 * This library is free software under the GNU Lesser General Public License v2.1 or later.
 * Please refer to the full license files at the project root.
 */
package se.skltp.tak.web.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import se.skltp.tak.core.entity.*;
import se.skltp.tak.web.configuration.TestSecurityConfig;
import se.skltp.tak.web.dto.PagedEntityList;
import se.skltp.tak.web.service.*;
import se.skltp.tak.web.validator.EntityValidator;

import java.util.ArrayList;
import java.util.Optional;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Test the CrudController with custom input validation but everything else mocked
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@WebMvcTest(controllers = CrudController.class,
        includeFilters = @ComponentScan.Filter(value = EntityValidator.class, type = FilterType.ASSIGNABLE_TYPE))
@Import(TestSecurityConfig.class)
class CrudControllerTests {

    private static final String TEST_USER = "TEST_USER";

    private final MockMvc mockMvc;

    @MockitoBean
    private AnvandareService anvandareServiceMock;

    @MockitoBean(name = "configurationService")
    private ConfigurationService configurationServiceMock;

    @MockitoBean
    private RivTaProfilService rivTaProfilServiceMock;

    @MockitoBean
    private TjanstekontraktService tjanstekontraktServiceMock;

    @MockitoBean
    private TjanstekomponentService tjanstekomponentServiceMock;

    @MockitoBean
    private LogiskAdressService logiskAdressServiceMock;

    @MockitoBean
    private VagvalService vagvalServiceMock;

    @MockitoBean
    private AnropsAdressService anropsAdressServiceMock;

    @MockitoBean
    private AnropsBehorighetService anropsBehorighetServiceMock;

    @MockitoBean
    private FilterService filterServiceMock;

    @MockitoBean
    private FilterCategorizationService filterCategorizationServiceMock;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @Mock
    private Authentication authentication;

    MockedStatic<SecurityContext> securityContextMock;

    @Autowired
    public CrudControllerTests (MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @BeforeEach
    void setup() {
        // Mock SecurityContext and Authentication
        securityContextMock = Mockito.mockStatic(SecurityContext.class);
        when(authentication.getName()).thenReturn(TEST_USER);

        // Mock services' behavior as needed
        when(anropsAdressServiceMock.getEntityName()).thenReturn("Anropsadress");
        when(anropsBehorighetServiceMock.getEntityName()).thenReturn("Anropsbehörighet");
        when(filterServiceMock.getEntityName()).thenReturn("Filter");
        when(logiskAdressServiceMock.getEntityName()).thenReturn("Logisk adress");
        when(tjanstekomponentServiceMock.getEntityName()).thenReturn("Tjänstekomponent");
        when(tjanstekontraktServiceMock.getEntityName()).thenReturn("Tjänstekontrakt");
        when(vagvalServiceMock.getEntityName()).thenReturn("Vägval");

        when(userDetailsService.loadUserByUsername("testuser")).thenReturn(User.withUsername("testuser")
                .password("pass").roles("USER").build());

    }

    @AfterEach
    void teardown() {
        securityContextMock.close();
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void indexListTest () throws Exception {
        ArrayList<Filtercategorization> mockListContents = new ArrayList<>();
        PagedEntityList<Filtercategorization> mockList = new PagedEntityList<>(mockListContents, 0, 0, 10);
        when(filterCategorizationServiceMock.getEntityList(anyInt(), anyInt(), anyList(), anyString(), eq(false), eq(false)))
                .thenReturn(mockList);

        mockMvc.perform(get("/filterCategorization")).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attribute("list", mockList));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void showSetsInstanceToModelTest () throws Exception {
        LogiskAdress mockLA = new LogiskAdress();
        mockLA.setId(42L);
        mockLA.setHsaId("ADRESS-42");
        when(logiskAdressServiceMock.findById(eq(42L))).thenReturn(Optional.of(mockLA));

        mockMvc.perform(get("/logiskAdress/42")).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attribute("instance", mockLA));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void showRedirectsToListOnWrongIdTest () throws Exception {
        when(logiskAdressServiceMock.findById(eq(313L))).thenReturn(Optional.empty());

        mockMvc.perform(get("/logiskAdress/313")).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logiskAdress"))
                .andExpect(flash().attribute("errors", "Logisk adress med id 313 hittades ej."));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void createStoresUserTest () throws Exception {
        mockMvc.perform(post("/rivTaProfil/create")
                        .param("namn", "TEST_NAMN")
                        .param("beskrivning", "TEST_BESKRIVNING")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rivTaProfil"));
        verify(rivTaProfilServiceMock).add(any(RivTaProfil.class), eq(TEST_USER));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void updatePreservesPubVersionTest () throws Exception {
        RivTaProfil mockProfil = new RivTaProfil();
        mockProfil.setId(11);
        mockProfil.setPubVersion("3");
        when(rivTaProfilServiceMock.findById(11)).thenReturn(Optional.of(mockProfil));
        when(rivTaProfilServiceMock.getId(any(RivTaProfil.class))).thenAnswer(i -> ((RivTaProfil)i.getArguments()[0]).getId());

        mockMvc.perform(post("/rivTaProfil/update")
                        .param("id", "11")
                        .param("version", "0")
                        .param("namn", "TEST_NAMN")
                        .param("beskrivning", "TEST_BESKRIVNING")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/rivTaProfil"));

        verify(rivTaProfilServiceMock).update(argThat(a -> a.getId() == 11 && a.getPubVersion().equals("3")), anyString());
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void createSetsFlashAttributeTest () throws Exception {
        Tjanstekomponent mockTk = new Tjanstekomponent();
        mockTk.setId(33L);
        when(tjanstekomponentServiceMock.add(any(Tjanstekomponent.class), anyString())).thenReturn(mockTk);
        when(tjanstekomponentServiceMock.getId(any(Tjanstekomponent.class))).thenAnswer(i -> ((Tjanstekomponent) i.getArguments()[0]).getId());
        mockMvc.perform(post("/tjanstekomponent/create")
                        .param("hsaId", "TEST_HSA_ID")
                        .param("beskrivning", "TEST_BESKRIVNING")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tjanstekomponent"))
                .andExpect(flash().attribute("message", "Tjänstekomponent med id 33 skapad"));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void updateSetsFlashAttributeTest () throws Exception {
        when(tjanstekomponentServiceMock.getId(any(Tjanstekomponent.class))).thenReturn(42L);
        when(tjanstekomponentServiceMock.findById(anyLong())).thenReturn(Optional.of(new Tjanstekomponent()));
        mockMvc.perform(post("/tjanstekomponent/update")
                        .param("id", "42")
                        .param("version", "0")
                        .param("hsaId", "TEST_HSA_ID")
                        .param("beskrivning", "TEST_NY_BESKRIVNING")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tjanstekomponent"))
                .andExpect(flash().attribute("message", "Tjänstekomponent med id 42 uppdaterad"));
    }

    // Entity input validation tests

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateCorrectAnropsAdressTest () throws Exception {
        mockMvc.perform(post("/anropsadress/create")
                        .param("adress", "https://example.com/soap-service")
                        .param("tjanstekomponent.id", "2")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsadress"))
                .andExpect(flash().attribute("message", stringContainsInOrder("Anropsadress", "skapad")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateDuplicateConstraintTest () throws Exception {
        when(anropsAdressServiceMock.hasDuplicate(any(AnropsAdress.class))).thenReturn(true);
        mockMvc.perform(post("/anropsadress/create")
                        .param("adress", "https://example.com/soap")
                        .param("tjanstekomponent.id", "2")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void checkForMappingErrorsTest () throws Exception {
        mockMvc.perform(post("/anropsadress/create")
                        .param("adress", "https://example.com/soap-service")
                        .param("tjanstekomponent.id", "fel")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateAnropsaAdressFormatTest () throws Exception {
        mockMvc.perform(post("/anropsadress/create")
                        .param("adress", "https://söap.example.com")
                        .param("tjanstekomponent.id", "4")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateLengthTest () throws Exception {
        mockMvc.perform(post("/anropsadress/update")
                        .param("id", "55")
                        .param("version", "3")
                        .param("adress", "http")
                        .param("tjanstekomponent.id", "4")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void objectOptimisticLockingFailureExceptionMessageTest () throws Exception {
        when(tjanstekomponentServiceMock.getId(any(Tjanstekomponent.class))).thenAnswer(i -> ((Tjanstekomponent) i.getArguments()[0]).getId());
        when(tjanstekomponentServiceMock.findById(anyLong())).thenReturn(Optional.of(new Tjanstekomponent()));
        when(tjanstekomponentServiceMock.update(any(Tjanstekomponent.class), any(String.class)))
                .thenThrow(new ObjectOptimisticLockingFailureException("message", new org.hibernate.StaleObjectStateException("Anropsadress", 55)));

        mockMvc.perform(post("/tjanstekomponent/update")
                        .param("id", "42")
                        .param("version", "3")
                        .param("hsaId", "TEST_HSA_ID")
                        .param("beskrivning", "TEST_NY_BESKRIVNING")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tjanstekomponent"))
                .andExpect(flash().attribute("errors", stringContainsInOrder("Kunde inte uppdatera", "Objektet har ändrats av en annan användare")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void missingIdWithUpdateTest () throws Exception {
        when(anropsAdressServiceMock.getId(any(AnropsAdress.class))).thenReturn(0L);
        mockMvc.perform(post("/anropsadress/update")
                        .param("version", "3")
                        .param("adress", "https://example.com/soap-service")
                        .param("tjanstekomponent.id", "4")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsadress"))
                .andExpect(flash().attributeExists("errors"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void unknownIdWithUpdateTest () throws Exception {
        when(anropsAdressServiceMock.getId(any(AnropsAdress.class))).thenAnswer(i -> ((AnropsAdress)i.getArguments()[0]).getId());
        when(anropsAdressServiceMock.findById(313)).thenReturn(Optional.empty());
        mockMvc.perform(post("/anropsadress/update")
                        .param("id", "313")
                        .param("version", "3")
                        .param("adress", "https://example.com/soap-service")
                        .param("tjanstekomponent.id", "4")
                        .param("rivTaProfil.id", "3")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsadress"))
                .andExpect(flash().attributeExists("errors"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateLeadingSpaceTest () throws Exception {
        mockMvc.perform(post("/anropsbehorighet/create")
                        .param("integrationsavtal", " Avtal")
                        .param("tjanstekonsument.id", "4")
                        .param("tjanstekontrakt.id", "5")
                        .param("logiskAdress.id", "3")
                        .param("fromTidpunkt", "2022-01-01")
                        .param("tomTidpunkt", "2023-01-01")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateDateOrderTest () throws Exception {
        mockMvc.perform(post("/anropsbehorighet/create")
                        .param("integrationsavtal", "Avtal")
                        .param("tjanstekonsument.id", "4")
                        .param("tjanstekontrakt.id", "5")
                        .param("logiskAdress.id", "3")
                        .param("fromTidpunkt", "2023-05-11")
                        .param("tomTidpunkt", "2023-01-01")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateWildcardLogiskAdressTest () throws Exception {
        mockMvc.perform(post("/logiskAdress/create")
                        .param("hsaId", "*")
                        .param("beskrivning", "Standardvägval")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/logiskAdress"))
                .andExpect(flash().attribute("message", stringContainsInOrder("Logisk adress", "skapad")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateCorrectHsaIdTest () throws Exception {
        mockMvc.perform(post("/tjanstekomponent/create")
                        .param("hsaId", "SE0123456789-ABC_xyz")
                        .param("beskrivning", "Godkända tecken")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tjanstekomponent"))
                .andExpect(flash().attribute("message", "Tjänstekomponent med id 0 skapad"));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateIncorrectHsaIdTest () throws Exception {
        mockMvc.perform(post("/logiskAdress/create")
                        .param("hsaId", "HSA:ID-123")
                        .param("beskrivning", "Ogiltigt tecken")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateCorrectNamnrymdTest () throws Exception {
        mockMvc.perform(post("/tjanstekontrakt/create")
                        .param("namnrymd", "urn:riv:clinicalprocess:activity:actions:GetActivitiesResponder:1")
                        .param("beskrivning", "Godkända tecken")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/tjanstekontrakt"))
                .andExpect(flash().attribute("message", stringContainsInOrder("Tjänstekontrakt", "skapad")));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void validateIncorrectNamnrymdTest () throws Exception {
        mockMvc.perform(post("/tjanstekontrakt/create")
                        .param("namnrymd", "urn:riv:clinicalprocess:activity:actions: GetActivitiesResponder:1")
                        .param("beskrivning", "Innehåller mellanslag")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors())
                .andExpect(model().errorCount(1));
    }

    // Filter specific tests

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void createFilterSetsAnropsbehorighetAndServiceDomainTest () throws Exception {
        when(anropsBehorighetServiceMock.getAnropsbehorighet(3L, 2L, 1L))
                .thenReturn(new Anropsbehorighet());
        when(filterServiceMock.add(any(), any())).thenReturn(new Filter());
        when(filterServiceMock.hasDuplicate(argThat(f -> f.getAnropsbehorighet() == null)))
                .thenThrow(new IllegalArgumentException());
        when(filterServiceMock.add(any(Filter.class), any(String.class))).thenReturn(new Filter());

        mockMvc.perform(post("/filter/create")
                        .param("tjanstekontrakt", "1")
                        .param("tjanstekonsument", "2")
                        .param("logiskAdress", "3")
                        .param("servicedomain", "urn:x.y.z")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/filter"))
                .andExpect(flash().attribute("message", stringContainsInOrder("Filter", "skapad")));

        verify(filterServiceMock, times(1))
                .add(argThat(a -> a.getAnropsbehorighet() != null && a.getServicedomain() != null), any(String.class));
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void createFilterIllegalIdTest () throws Exception {
        when(anropsBehorighetServiceMock.getAnropsbehorighet(3L, 2L, 1L))
                .thenReturn(new Anropsbehorighet());
        when(filterServiceMock.add(any(), any())).thenReturn(new Filter());
        when(filterServiceMock.add(any(Filter.class), any(String.class))).thenReturn(new Filter());

        mockMvc.perform(post("/filter/create")
                        .param("tjanstekontrakt", "-1")
                        .param("tjanstekonsument", "2")
                        .param("logiskAdress", "3")
                        .param("servicedomain", "urn:x.y.z")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void createFilterDuplicateTest () throws Exception {
        when(anropsBehorighetServiceMock.getAnropsbehorighet(3L, 2L, 1L))
                .thenReturn(new Anropsbehorighet());
        when(filterServiceMock.hasDuplicate(any(Filter.class))).thenReturn(true);
        when(filterServiceMock.add(any(), any())).thenReturn(new Filter());
        when(filterServiceMock.add(any(Filter.class), any(String.class))).thenReturn(new Filter());

        mockMvc.perform(post("/filter/create")
                        .param("tjanstekontrakt", "1")
                        .param("tjanstekonsument", "2")
                        .param("logiskAdress", "3")
                        .param("servicedomain", "urn:x.y.z")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(username = "testuser", roles = {"USER"})
    void updateFilterSetsAnropsbehorighetAndServiceDomainTest() throws Exception {
        when(filterServiceMock.getId(any(Filter.class))).thenReturn(42L);
        Anropsbehorighet mockAb = new Anropsbehorighet();
        mockAb.setId(42L);
        when(anropsBehorighetServiceMock.getAnropsbehorighet(5L, 2L, 14L))
                .thenReturn(mockAb);
        Filter mockFilter = new Filter();
        mockFilter.setId(42);
        mockFilter.setPubVersion("3");
        when(filterServiceMock.findById(eq(42L))).thenReturn(Optional.of(mockFilter));
        when(filterServiceMock.update(any(), any())).thenAnswer(i -> i.getArguments()[0]);
        when(filterServiceMock.hasDuplicate(argThat(f -> f.getAnropsbehorighet() == null)))
                .thenThrow(new IllegalArgumentException());

        mockMvc.perform(post("/filter/update")
                        .param("id", "42")
                        .param("version", "1")
                        .param("tjanstekontrakt", "14")
                        .param("tjanstekonsument", "2")
                        .param("logiskAdress", "5")
                        .param("servicedomain", "urn:a.b.c")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/filter"))
                .andExpect(flash().attribute("message", "Filter med id 42 uppdaterad"));

        verify(filterServiceMock, times(1))
                .update(argThat(a -> a.getAnropsbehorighet().getId() == 42 && a.getServicedomain() == "urn:a.b.c"), any(String.class));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void updateFilterNoAnropsbehorighetTest () throws Exception {
        when(anropsBehorighetServiceMock.getAnropsbehorighet(anyLong(),anyLong(),anyLong())).thenReturn(null);

        mockMvc.perform(post("/filter/update")
                        .param("id", "4")
                        .param("version", "1")
                        .param("tjanstekontrakt", "14")
                        .param("tjanstekonsument", "2")
                        .param("logiskAdress", "5")
                        .param("servicedomain", "urn:a.b.c")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasErrors());
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void deleteTest () throws Exception {
        when(vagvalServiceMock.findById(4)).thenReturn(Optional.of(new Vagval()));
        when(vagvalServiceMock.delete(eq(4L), anyString())).thenReturn(true);

        mockMvc.perform(post("/vagval/delete")
                        .param("id", "4")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/vagval"))
                .andExpect(flash().attribute("message", "Vägval med id 4 borttagen"));
        verify(vagvalServiceMock, times(1)).delete(4L, TEST_USER);
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void deleteConstraintFailedTest () throws Exception {
        when(anropsAdressServiceMock.findById(8L)).thenReturn(Optional.of(new AnropsAdress()));
        when(anropsAdressServiceMock.delete(eq(8L), anyString())).thenReturn(false);

        mockMvc.perform(post("/anropsadress/delete")
                        .param("id", "8")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsadress"))
                .andExpect(flash().attribute("errors",
                        "Anropsadress kunde inte tas bort på grund av användning i annan konfiguration"));
        verify(anropsAdressServiceMock, times(1)).delete(8L, TEST_USER);
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void confirmDeleteChecksIfUserAllowedTest() throws Exception {
        Anropsbehorighet mockAb = Mockito.mock(Anropsbehorighet.class);
        when(mockAb.toString()).thenReturn("TEST_AB");
        when(anropsBehorighetServiceMock.findById(anyLong())).thenReturn(Optional.of(mockAb));
        when(anropsBehorighetServiceMock.isUserAllowedToDelete(any(Anropsbehorighet.class), anyString())).thenReturn(true);

        mockMvc.perform(post("/anropsbehorighet/confirmDelete")
                        .param("toDelete", "2")
                        .param("toDelete", "9")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().hasNoErrors())
                .andExpect(content().string(containsString("TEST_AB")));
        verify(anropsBehorighetServiceMock, times(2))
                .isUserAllowedToDelete(any(Anropsbehorighet.class),eq(TEST_USER));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void confirmDeleteWithNothingSelectedTest() throws Exception {
        mockMvc.perform(post("/anropsbehorighet/confirmDelete")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errors"))
                .andExpect(content().string(containsString("Inget att ta bort")));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void confirmDeleteWhenNotAllowed() throws Exception {
        Anropsbehorighet mockAb = Mockito.mock(Anropsbehorighet.class);
        when(mockAb.toString()).thenReturn("TEST_AB");
        when(anropsBehorighetServiceMock.findById(anyLong())).thenReturn(Optional.of(mockAb));
        when(anropsBehorighetServiceMock.isUserAllowedToDelete(any(Anropsbehorighet.class), anyString())).thenReturn(false);

        mockMvc.perform(post("/anropsbehorighet/confirmDelete")
                        .param("toDelete", "2")
                ).andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errors"))
                .andExpect(content().string(containsString("objekt kommer ej tas bort")));
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void bulkDeleteSuccessTest() throws Exception {
        when(anropsBehorighetServiceMock.delete(anyLong(), anyString())).thenReturn(true);

        mockMvc.perform(post("/anropsbehorighet/bulkDelete")
                        .param("toDelete", "2")
                        .param("toDelete", "9")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsbehorighet"))
                .andExpect(flash().attribute("message", "Tog bort 2 objekt"));
        verify(anropsBehorighetServiceMock, times(1)).delete(2L,TEST_USER);
        verify(anropsBehorighetServiceMock, times(1)).delete(9L,TEST_USER);
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void bulkDeleteFailureTest() throws Exception {
        when(anropsBehorighetServiceMock.delete(anyLong(), anyString())).thenReturn(false);

        mockMvc.perform(post("/anropsbehorighet/bulkDelete")
                        .param("toDelete", "2")
                        .param("toDelete", "9")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsbehorighet"))
                .andExpect(flash().attribute("errors", "Misslyckades att ta bort 2 objekt."));
        verify(anropsBehorighetServiceMock, times(1)).delete(2L,TEST_USER);
        verify(anropsBehorighetServiceMock, times(1)).delete(9L,TEST_USER);
    }

    @Test
    @WithMockUser(username = TEST_USER, roles = {"USER"})
    void bulkDeleteNothingToDeleteTest() throws Exception {
        when(anropsBehorighetServiceMock.delete(anyLong(), anyString())).thenReturn(true);

        mockMvc.perform(post("/anropsbehorighet/bulkDelete")
                ).andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/anropsbehorighet"))
                .andExpect(flash().attribute("errors", "Inget att ta bort"));

        verify(anropsBehorighetServiceMock, times(0)).delete(anyLong(),anyString());
    }
}
