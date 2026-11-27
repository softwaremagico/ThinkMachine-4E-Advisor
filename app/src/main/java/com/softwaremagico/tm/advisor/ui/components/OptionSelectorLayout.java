package com.softwaremagico.tm.advisor.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import com.softwaremagico.tm.Element;
import com.softwaremagico.tm.Option;
import com.softwaremagico.tm.OptionSelector;
import com.softwaremagico.tm.advisor.ui.components.spinner.adapters.ElementAdapter;
import com.softwaremagico.tm.advisor.ui.session.CharacterManager;
import com.softwaremagico.tm.character.CharacterPlayer;
import com.softwaremagico.tm.character.CharacterSelectedElement;
import com.softwaremagico.tm.character.Selection;
import com.softwaremagico.tm.character.capabilities.CapabilityOption;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class OptionSelectorLayout<E extends Element, O extends Option<E>> extends LinearLayout {

    private final Set<ElementsSizeUpdatedListener> optionsSizeUpdatedListeners = new HashSet<>();
    private final Set<ElementsSelectedListener> elementsSelectedUpdatedListeners = new HashSet<>();

    private Class<O> optionClass;
    private List<OptionSelector<E, O>> optionSelectors;
    private List<CharacterSelectedElement> selections;
    private boolean disabled;
    private boolean nullAllowed;
    private CharacterPlayer characterPlayer;

    public interface ElementsSizeUpdatedListener {
        void sizeChanged(int size);
    }

    public interface ElementsSelectedListener {
        void selectedElements(Collection<Selection> selections);
    }

    public OptionSelectorLayout(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setLayoutParams(new LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT));
        setOrientation(LinearLayout.VERTICAL);
    }

    public void launchElementsSizeUpdatedListeners(List<OptionSelector<E, O>> optionSelectors) {
        for (final ElementsSizeUpdatedListener listener : optionsSizeUpdatedListeners) {
            listener.sizeChanged(optionSelectors.size());
        }
    }

    public void addElementsSizeUpdatedListener(ElementsSizeUpdatedListener listener) {
        optionsSizeUpdatedListeners.add(listener);
    }

    public void launchElementsSelectedListener(Collection<Selection> selections) {
        for (final ElementsSelectedListener listener : elementsSelectedUpdatedListeners) {
            listener.selectedElements(selections);
        }
    }

    public void addElementsSelectedListener(ElementsSelectedListener listener) {
        elementsSelectedUpdatedListeners.add(listener);
    }

    public void setElements(Class<O> clazz, List<OptionSelector<E, O>> optionSelectors,
                            List<CharacterSelectedElement> selections, boolean disabled, boolean nullAllowed, CharacterPlayer characterPlayer) {
        this.optionClass = clazz;
        this.optionSelectors = optionSelectors;
        this.selections = selections;
        this.disabled = disabled;
        this.nullAllowed = nullAllowed;
        this.characterPlayer = characterPlayer;
        buildSpinners();
        launchElementsSizeUpdatedListeners(optionSelectors);
    }

    /**
     * Rebuilds the spinners with the current restrictions. The selection callbacks are installed
     * after restoring each selection, so rebuilding never changes the stored selections.
     */
    public void refreshOptions() {
        if (optionSelectors != null && selections != null) {
            buildSpinners();
        }
    }

    /**
     * Rebuilds outside the selection callback to avoid modifying the view while dispatching it.
     */
    private void scheduleRefresh() {
        post(this::buildSpinners);
    }

    private void buildSpinners() {
        super.removeAllViews();
        for (int i = 0; i < optionSelectors.size() && i < selections.size(); i++) {
            final OptionSelector<E, O> optionSelector = optionSelectors.get(i);
            final CharacterSelectedElement selectedElement = selections.get(i);
            // A selector can require more than one option (e.g. Psychic/Theurgist capabilities).
            final int totalOptions = Math.max(1, optionSelector.getTotalOptions());
            for (int slot = 0; slot < totalOptions; slot++) {
                final ElementSpinner<O> spinner = createSpinner(optionClass, optionSelector, selectedElement,
                        slot, totalOptions, disabled, nullAllowed, characterPlayer);
                if (spinner != null) {
                    super.addView(spinner);
                }
            }
        }
    }

    private List<O> getAvailableOptions(OptionSelector<E, O> optionSelector, CharacterSelectedElement selectedElement, int slot) {
        final List<O> options = new ArrayList<>(optionSelector.getOptions());
        final List<Selection> currentSelections = selectedElement.getSelections();
        for (int i = 0; i < currentSelections.size(); i++) {
            // The option selected in this slot is still available, the others are not.
            final Selection selected = currentSelections.get(i);
            if (i != slot && selected != null && !selected.isRepeatable()) {
                options.removeIf(option -> matches(selected, option));
            }
        }
        Collections.sort(options);
        return options;
    }

    private boolean matches(Selection selection, O option) {
        if (selection == null || option == null || option.getId() == null) {
            return false;
        }
        if (!Objects.equals(selection.getId(), option.getId())) {
            return false;
        }
        if (option instanceof CapabilityOption capabilityOption) {
            return Objects.equals(selection.getSpecialization(), capabilityOption.getSelectedSpecialization());
        }
        return selection.getSpecialization() == null;
    }

    private Selection createSelection(O option) {
        if (option instanceof CapabilityOption capabilityOption) {
            return new Selection(option, capabilityOption.getSelectedSpecialization());
        }
        return new Selection(option);
    }

    private ElementSpinner<O> createSpinner(Class<O> clazz, OptionSelector<E, O> optionSelector,
                                            CharacterSelectedElement selectedElement, int slot, int totalOptions,
                                            boolean disabled, boolean nullAllowed, CharacterPlayer characterPlayer) {
        if (getContext() == null || optionSelector == null || clazz == null) {
            return null;
        }
        final ElementSpinner<O> elementSelector = new ElementSpinner<>(getContext());
        final List<O> options = getAvailableOptions(optionSelector, selectedElement, slot);

        elementSelector.setAdapter(new ElementAdapter<>(getContext(), options, nullAllowed, clazz) {
            @Override
            public boolean isEnabled(int position) {
                final O item = getItem(position);
                final CharacterPlayer selectedCharacter = CharacterManager.getSelectedCharacter();
                if (selectedCharacter == null) {
                    return item == null;
                }
                return item == null || !selectedCharacter.getSettings().isRestrictionsChecked() ||
                        (!item.getRestrictions().isRestricted() && !item.getRestrictions().isRestricted(characterPlayer) && !disabled && getCount() != 1);
            }
        });

        // Restore the stored selection before attaching the listener, so rebuilding the
        // spinners cannot be interpreted as a new user selection.
        final List<Selection> currentSelections = selectedElement.getSelections();
        if (slot < currentSelections.size() && !options.isEmpty()) {
            elementSelector.setSelection(options.stream().filter(option -> matches(currentSelections.get(slot), option))
                    .findFirst().orElse(null));
        } else if (totalOptions == 1 && options.size() == 1 && options.get(0) != null) {
            elementSelector.setSelection(options.get(0));
            elementSelector.setEnabled(false);
        }

        elementSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                final O selectedOption = position >= 0 && position < options.size() ? options.get(position) : null;
                final Selection newSelection = selectedOption == null || selectedOption.getId() == null
                        ? null : createSelection(selectedOption);
                final Selection previousSelection = slot < currentSelections.size() ? currentSelections.get(slot) : null;
                if (Objects.equals(previousSelection, newSelection)) {
                    return;
                }
                if (newSelection == null) {
                    if (slot < currentSelections.size()) {
                        currentSelections.remove(slot);
                    }
                } else if (slot < currentSelections.size()) {
                    currentSelections.set(slot, newSelection);
                } else {
                    currentSelections.add(newSelection);
                }
                // Options already selected in another slot must disappear from this one.
                scheduleRefresh();
                launchElementsSelectedListener(currentSelections);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {
                // Nothing to do. The spinner keeps the last valid selection.
            }
        });

        return elementSelector;
    }
}
