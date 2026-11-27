package com.softwaremagico.tm.advisor.ui.components;

import android.app.Instrumentation;
import android.view.View;
import android.widget.Spinner;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.softwaremagico.tm.Option;
import com.softwaremagico.tm.OptionSelector;
import com.softwaremagico.tm.advisor.R;
import com.softwaremagico.tm.advisor.ui.character.info.CharacterInfoFragmentCharacter;
import com.softwaremagico.tm.advisor.ui.session.CharacterManager;
import com.softwaremagico.tm.character.CharacterSelectedElement;
import com.softwaremagico.tm.character.capabilities.Capability;
import com.softwaremagico.tm.character.capabilities.CapabilityFactory;
import com.softwaremagico.tm.character.capabilities.CapabilityOption;
import com.softwaremagico.tm.character.capabilities.CapabilityOptions;
import com.softwaremagico.tm.character.perks.Affliction;
import com.softwaremagico.tm.character.perks.AfflictionFactory;
import com.softwaremagico.tm.character.perks.CharacterPerkOptions;
import com.softwaremagico.tm.character.perks.PerkOption;
import com.softwaremagico.tm.character.perks.PerkOptions;
import com.softwaremagico.tm.character.specie.Specie;
import com.softwaremagico.tm.character.specie.SpecieFactory;
import com.softwaremagico.tm.character.upbringing.Upbringing;
import com.softwaremagico.tm.character.upbringing.UpbringingFactory;
import com.softwaremagico.tm.advisor.ui.components.spinner.adapters.ElementAdapter;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Instrumented coverage for Advisor issues #1 (two capability slots), #3 (afflictions UI)
 * and #4 (restrictions refreshed after selecting a perk).
 */
@RunWith(AndroidJUnit4.class)
public class AdvisorIssuesInstrumentedTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Before
    public void setUp() {
        ApplicationProvider.getApplicationContext();
        CharacterManager.addNewCharacter();
        CharacterManager.getSelectedCharacter().getSettings().setRestrictionsChecked(true);
    }

    @Test
    public void capabilitySelectorWithTwoTotalOptionsShowsTwoSlotsAndStoresTwoSelections() {
        final List<Capability> capabilities = new ArrayList<>();
        for (final Capability capability : CapabilityFactory.getInstance().getElements()) {
            if (capability.getSpecializations() == null || capability.getSpecializations().isEmpty()) {
                capabilities.add(capability);
            }
            if (capabilities.size() == 3) {
                break;
            }
        }
        assertEquals(3, capabilities.size());

        final LinkedHashSet<CapabilityOption> finalCapabilities = new LinkedHashSet<>();
        capabilities.forEach(capability -> finalCapabilities.add(new CapabilityOption(capability)));
        final CapabilityOptions source = new CapabilityOptions();
        source.setTotalOptions(2);
        final CapabilityOptions selector = new CapabilityOptions(source, finalCapabilities);
        final CharacterSelectedElement selectedElement = new CharacterSelectedElement();

        try (FragmentScenario<TestOptionSelectorHostFragment> scenario = FragmentScenario.launchInContainer(
                TestOptionSelectorHostFragment.class, null, R.style.Theme_ThinkMachine4EAdvisor)) {
            scenario.onFragment(fragment -> fragment.configure(CapabilityOption.class,
                    List.of((OptionSelector) selector), List.of(selectedElement),
                    CharacterManager.getSelectedCharacter()));
            instrumentation.waitForIdleSync();

            scenario.onFragment(fragment -> assertEquals(2, fragment.getOptionSelectorLayout().getChildCount()));

            selectFirstOption(scenario, 0, finalCapabilities.iterator().next());
            instrumentation.waitForIdleSync();

            scenario.onFragment(fragment -> {
                final ElementSpinner<Option> secondSpinner = (ElementSpinner<Option>) fragment.getOptionSelectorLayout().getChildAt(1);
                final ElementAdapter<Option> adapter = adapterOf(secondSpinner);
                final List<String> ids = new ArrayList<>();
                for (int i = 0; i < adapter.getCount(); i++) {
                    if (adapter.getItem(i) != null) {
                        ids.add(adapter.getItem(i).getId());
                    }
                }
                assertFalse("selections=" + selectedElement.getSelections() + " secondSpinner=" + ids,
                        hasId(adapter, capabilities.get(0).getId()));
            });

            final CapabilityOption thirdOption = new CapabilityOption(capabilities.get(2));
            selectOption(scenario, 1, thirdOption);
            instrumentation.waitForIdleSync();

            scenario.onFragment(fragment -> {
                assertEquals(2, selectedElement.getSelections().size());
                assertTrue(selectedElement.getSelections().stream().anyMatch(s -> Objects.equals(s.getId(), capabilities.get(0).getId())));
                assertTrue(selectedElement.getSelections().stream().anyMatch(s -> Objects.equals(s.getId(), capabilities.get(2).getId())));
            });
        }
    }

    @Test
    public void perkRestrictionsAreRefreshedAfterSelection() throws Exception {
        final Specie human = SpecieFactory.getInstance().getElement("human");
        final Upbringing noble = UpbringingFactory.getInstance().getElement("noble");
        CharacterManager.setSpecie(human);
        CharacterManager.setUpbringing(noble);

        final PerkOption groupOption = new PerkOption();
        groupOption.setGroup("nobleTitle");
        final CharacterPerkOptions selector = new CharacterPerkOptions(new PerkOptions(List.of(groupOption)));
        final List<CharacterSelectedElement> perkSlots =
                CharacterManager.getSelectedCharacter().getUpbringing().getSelectedPerksOptions();
        assertFalse(perkSlots.isEmpty());
        final CharacterSelectedElement selectedElement = perkSlots.get(0);

        try (FragmentScenario<TestOptionSelectorHostFragment> scenario = FragmentScenario.launchInContainer(
                TestOptionSelectorHostFragment.class, null, R.style.Theme_ThinkMachine4EAdvisor)) {
            scenario.onFragment(fragment -> fragment.configure(PerkOption.class,
                    List.of((OptionSelector) selector), List.of(selectedElement),
                    CharacterManager.getSelectedCharacter()));
            instrumentation.waitForIdleSync();

            final PerkOption knight = optionWithId(scenario, "nobleTitleKnight");
            final PerkOption count = optionWithId(scenario, "nobleTitleCount");
            assertNotNull(knight);
            assertNotNull(count);
            assertTrue(isEnabled(scenario, knight));
            assertFalse(isEnabled(scenario, count));

            selectFirstOption(scenario, 0, knight);
            instrumentation.waitForIdleSync();

            scenario.onFragment(fragment -> assertEquals(1, selectedElement.getSelections().size()));
            assertFalse(isEnabled(scenario, count));
        }
    }

    @Test
    public void afflictionsSelectorIsShownAndStoresSelectedAffliction() {
        final List<Affliction> afflictions = AfflictionFactory.getInstance().getElements();
        assertTrue(afflictions.size() >= 15);
        final Affliction affliction = afflictions.stream()
                .filter(a -> a.isOfficial() && !a.getRestrictions().isRestricted(CharacterManager.getSelectedCharacter()))
                .findFirst().orElseThrow();

        try (FragmentScenario<CharacterInfoFragmentCharacter> scenario = FragmentScenario.launchInContainer(
                CharacterInfoFragmentCharacter.class, null, R.style.Theme_ThinkMachine4EAdvisor)) {
            scenario.onFragment(fragment -> CharacterManager.setSelectedCharacter(CharacterManager.getSelectedCharacter()));
            instrumentation.waitForIdleSync();

            scenario.onFragment(fragment -> {
                final ElementSpinner<Affliction> spinner = fragment.requireView().findViewById(R.id.character_affliction);
                assertNotNull(spinner);
                assertTrue(adapterOf(spinner).getCount() >= 15);
            });

            scenario.onFragment(fragment -> {
                final ElementSpinner<Affliction> spinner = fragment.requireView().findViewById(R.id.character_affliction);
                assertTrue(adapterOf(spinner).indexOf(affliction) >= 0);
                spinner.setSelection(affliction);
            });
            instrumentation.waitForIdleSync();

            assertEquals(affliction, CharacterManager.getSelectedCharacter().getAffliction());
        }
    }

    private void selectFirstOption(FragmentScenario<? extends androidx.fragment.app.Fragment> scenario, int slot, Option option) {
        scenario.onFragment(fragment -> {
            final TestOptionSelectorHostFragment host = (TestOptionSelectorHostFragment) fragment;
            final ElementSpinner<Option> spinner = (ElementSpinner<Option>) host.getOptionSelectorLayout().getChildAt(slot);
            final ElementAdapter<Option> adapter = adapterOf(spinner);
            assertTrue(adapter.indexOf(option) >= 0);
            spinner.setSelection(option);
        });
    }

    private void selectOption(FragmentScenario<? extends androidx.fragment.app.Fragment> scenario, int slot, Option option) {
        selectFirstOption(scenario, slot, option);
    }

    private int indexOfOption(ElementAdapter<Option> adapter, Option option) {
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i) != null && Objects.equals(adapter.getItem(i).getId(), option.getId())) {
                return i;
            }
        }
        return -1;
    }

    private boolean hasId(ElementAdapter<Option> adapter, String id) {
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i) != null && Objects.equals(adapter.getItem(i).getId(), id)) {
                return true;
            }
        }
        return false;
    }

    private boolean isEnabled(FragmentScenario<TestOptionSelectorHostFragment> scenario, PerkOption option) {
        final boolean[] result = new boolean[1];
        scenario.onFragment(fragment -> {
            final ElementSpinner<Option> spinner = (ElementSpinner<Option>) fragment.getOptionSelectorLayout().getChildAt(0);
            final ElementAdapter<Option> adapter = adapterOf(spinner);
            result[0] = adapter.isEnabled(indexOfOption(adapter, option));
        });
        return result[0];
    }

    private PerkOption optionWithId(FragmentScenario<TestOptionSelectorHostFragment> scenario, String id) {
        final PerkOption[] result = new PerkOption[1];
        scenario.onFragment(fragment -> {
            final ElementSpinner<Option> spinner = (ElementSpinner<Option>) fragment.getOptionSelectorLayout().getChildAt(0);
            final ElementAdapter<Option> adapter = adapterOf(spinner);
            for (int i = 0; i < adapter.getCount(); i++) {
                if (adapter.getItem(i) instanceof PerkOption perkOption && Objects.equals(perkOption.getId(), id)) {
                    result[0] = perkOption;
                    return;
                }
            }
        });
        return result[0];
    }

    private ElementAdapter adapterOf(ElementSpinner<?> spinner) {
        final View view = spinner.findViewById(R.id.spinner);
        assertTrue(view instanceof Spinner);
        assertTrue(((Spinner) view).getAdapter() instanceof ElementAdapter);
        return (ElementAdapter) ((Spinner) view).getAdapter();
    }
}
