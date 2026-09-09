/*
 *  Copyright (C) 2026 Softwaremagico
 *
 *  This software is designed by Jorge Hortelano Otero. Jorge Hortelano Otero  <softwaremagico@gmail.com> Valencia (Spain).
 *
 *  This program is free software; you can redistribute it and/or modify it under  the terms of the GNU General Public License as published by the Free Software Foundation; either version 2 of the License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License along with this Program; If not, see <http://www.gnu.org/licenses/gpl-3.0.html>.
 */

package com.softwaremagico.tm.advisor.ui.random.preferences;

import android.content.res.Resources;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.softwaremagico.tm.advisor.R;
import com.softwaremagico.tm.advisor.core.random.PreferenceGroup;
import com.softwaremagico.tm.advisor.core.random.PreferenceOption;
import com.softwaremagico.tm.advisor.log.AdvisorLog;
import com.softwaremagico.tm.advisor.ui.components.CharacterCustomFragment;
import com.softwaremagico.tm.advisor.ui.components.EnumSpinner;
import com.softwaremagico.tm.advisor.ui.components.TranslatedEditText;
import com.softwaremagico.tm.advisor.ui.main.SnackbarGenerator;
import com.softwaremagico.tm.advisor.ui.session.CharacterManager;
import com.softwaremagico.tm.character.CharacterPlayer;
import com.softwaremagico.tm.exceptions.InvalidXmlElementException;
import com.softwaremagico.tm.random.character.RandomizeCharacter;
import com.softwaremagico.tm.random.exceptions.InvalidRandomElementSelectedException;
import com.softwaremagico.tm.random.preferences.IRandomPreference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RandomPreferencesFragment extends CharacterCustomFragment {
    private View root;
    private final Set<EnumSpinner> optionsAvailable = new HashSet<>();
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();
    private EnumSpinner powerLevelSelector;
    private TranslatedEditText customLevelInput;
    private FloatingActionButton randomButton;
    private View generationOverlay;
    private ProgressBar generationProgress;
    private volatile boolean generationInProgress;

    private enum CustomLevelOption {
        CUSTOM
    }

    public static RandomPreferencesFragment newInstance(int index) {
        final RandomPreferencesFragment fragment = new RandomPreferencesFragment();
        final Bundle bundle = new Bundle();
        bundle.putInt(ARG_SECTION_NUMBER, index);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    protected void initData() {
        final android.content.Context context = getContext();
        if (context == null) {
            return;
        }
        final LinearLayout linearLayout = root.findViewById(R.id.preferences_container);
        if (linearLayout == null) {
            return;
        }
        for (PreferenceGroup preferenceGroup : PreferenceGroup.values()) {
            try {
                addSubSection(getResources().getString(getResources().getIdentifier(getGroupPreferenceStringResource(preferenceGroup), "string",
                        context.getPackageName())), linearLayout);
                for (PreferenceOption preferenceOption : preferenceGroup.getOptions()) {
                    final EnumSpinner optionsSelector = new EnumSpinner(context, null);
                    if (preferenceOption == PreferenceOption.POWER_LEVEL) {
                        final List<Object> options = new ArrayList<>(Arrays.asList(preferenceOption.getRandomPreferences()));
                        options.add(0, null);
                        options.add(CustomLevelOption.CUSTOM);
                        optionsSelector.setAdapter((com.softwaremagico.tm.advisor.ui.components.spinner.adapters.EnumAdapter) new RandomEnumAdapter(context, android.R.layout.simple_spinner_item, options));
                    } else {
                        final List<IRandomPreference> options = new ArrayList<>(Arrays.asList(preferenceOption.getRandomPreferences()));
                        if (preferenceOption.getRandomPreferences().length == 0 || preferenceOption.getDefaultOption() == null) {
                            options.add(0, null);
                        }
                        optionsSelector.setAdapter((com.softwaremagico.tm.advisor.ui.components.spinner.adapters.EnumAdapter) new RandomEnumAdapter(context, android.R.layout.simple_spinner_item, options));
                    }
                    try {
                        optionsSelector.setText(getResources().getString(getResources().getIdentifier(getPreferenceStringResource(preferenceOption), "string",
                                context.getPackageName())));
                    } catch (Resources.NotFoundException e) {
                        AdvisorLog.severe(this.getClass().getName(), "Preference option '" + preferenceOption + "' has no translation '" +
                                getPreferenceStringResource(preferenceOption) + "'.");
                        optionsSelector.setText(getPreferenceStringResource(preferenceOption));
                    }
                    if (preferenceOption.getDefaultOption() != null) {
                        optionsSelector.setSelection(preferenceOption.getDefaultOption());
                    }
                    linearLayout.addView(optionsSelector);
                    optionsAvailable.add(optionsSelector);

                    if (preferenceOption == PreferenceOption.POWER_LEVEL) {
                        powerLevelSelector = optionsSelector;
                        addCustomLevelInput(linearLayout);
                        setupPowerLevelListener();
                        updateCustomLevelVisibility();
                    }
                }
                addSpace(linearLayout);
            } catch (Resources.NotFoundException e) {
                AdvisorLog.severe(this.getClass().getName(), "Preference group '" + preferenceGroup.name() + "' has no translation '" +
                        getGroupPreferenceStringResource(preferenceGroup) + "'.");
            }
            addFinalSpace(linearLayout);
        }
    }

    @Override
    protected void populateElements(View root, CharacterPlayer character) {
        //No data to update.
    }

    @Override
    protected void updateSettings(CharacterPlayer characterPlayer) {
        // Nothing yet.
    }

    public static <T extends Enum<T>> T getInstance(final String value, final Class<T> enumClass) {
        return Enum.valueOf(enumClass, value);
    }


    private String getGroupPreferenceStringResource(PreferenceGroup preferenceGroup) {
        return "preference_group_" + preferenceGroup.name().toLowerCase();
    }

    private String getPreferenceStringResource(PreferenceOption preference) {
        return "preference_" + preference.toString().toLowerCase();
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        root = inflater.inflate(R.layout.random_preferences_fragment, container, false);

        randomButton = root.findViewById(R.id.random);
        generationOverlay = root.findViewById(R.id.random_generation_overlay);
        generationProgress = root.findViewById(R.id.random_generation_progress);
        randomButton.setOnClickListener(view -> {
            if (generationInProgress) {
                return;
            }
//            if (CharacterManager.getCostCalculator().getStatus().ordinal() > CharacterProgressionStatus.IN_PROGRESS.ordinal()) {
            if (false) {
                SnackbarGenerator.getWarningMessage(root, R.string.message_random_character_already_finished,
                        R.string.action_new, action -> {
                            // Store settings to redo option if needed.
                            CharacterManager.addNewCharacter();
                            generateCharacter();
                        }).show();
            } else {
                // Store settings to redo option if needed.
                generateCharacter();
            }
        });

        return root;
    }

    private void generateCharacter() {
        final int desiredLevel;
        if (isCustomLevelSelected()) {
            final String levelText = customLevelInput == null ? "" : customLevelInput.getText().trim();
            try {
                desiredLevel = Integer.parseInt(levelText);
                if (desiredLevel < 1) {
                    SnackbarGenerator.getErrorMessage(root, R.string.message_invalid_level).show();
                    return;
                }
            } catch (RuntimeException e) {
                SnackbarGenerator.getErrorMessage(root, R.string.message_invalid_level).show();
                return;
            }
        } else {
            desiredLevel = 0;
        }
        final Set<IRandomPreference> selectedOptions = getSelectedOptions();
        setGenerationInProgress(true);
        backgroundExecutor.execute(() -> {
            try {
                final RandomizeCharacter randomizeCharacter = new RandomizeCharacter(CharacterManager.getSelectedCharacter(), desiredLevel,
                        selectedOptions.toArray(new IRandomPreference[0]));
                randomizeCharacter.createCharacter();
                runOnUiThreadSafely(() -> {
                    CharacterManager.setSelectedCharacter(CharacterManager.getSelectedCharacter());
                    setGenerationInProgress(false);
                    SnackbarGenerator.getInfoMessage(root, R.string.message_random_character_success).show();
                });
            } catch (InvalidXmlElementException | InvalidRandomElementSelectedException e) {
                runOnUiThreadSafely(() -> {
                    setGenerationInProgress(false);
                    SnackbarGenerator.getErrorMessage(root, R.string.message_random_character_error).show();
                });
                AdvisorLog.errorMessage(this.getClass().getName(), e);
            }
        });
    }

    private void setGenerationInProgress(boolean inProgress) {
        generationInProgress = inProgress;
        if (randomButton != null) {
            randomButton.setEnabled(!inProgress);
            randomButton.setAlpha(inProgress ? 0.55f : 1.0f);
        }
        if (generationOverlay != null) {
            generationOverlay.setVisibility(inProgress ? View.VISIBLE : View.GONE);
            generationOverlay.setClickable(inProgress);
        }
        if (generationProgress != null) {
            generationProgress.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        }
    }

    private void runOnUiThreadSafely(Runnable runnable) {
        final androidx.fragment.app.FragmentActivity activity = getActivity();
        if (activity == null || !isAdded()) {
            return;
        }
        activity.runOnUiThread(() -> {
            if (isAdded()) {
                runnable.run();
            }
        });
    }

    @Override
    public void onDestroy() {
        backgroundExecutor.shutdownNow();
        super.onDestroy();
    }

    public Set<IRandomPreference> getSelectedOptions() {
        Set<IRandomPreference> selectedPreferences = new HashSet<>();
        for (EnumSpinner optionSelected : optionsAvailable) {
            final Object selectedItem = optionSelected.getSelectedItem();
            if (!(selectedItem instanceof IRandomPreference)) {
                continue;
            }
            final IRandomPreference selectedPreference = (IRandomPreference) selectedItem;
            PreferenceOption optionGroup = PreferenceOption.get(selectedPreference);
            if (optionGroup != null && optionGroup.getDefaultOption() != selectedPreference) {
                selectedPreferences.add(selectedPreference);
            }
        }
        return selectedPreferences;
    }

    private void setupPowerLevelListener() {
        if (powerLevelSelector == null) {
            return;
        }
        powerLevelSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateCustomLevelVisibility();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                updateCustomLevelVisibility();
            }
        });
    }

    private void addCustomLevelInput(LinearLayout linearLayout) {
        final android.content.Context context = getContext();
        if (context == null) {
            return;
        }
        customLevelInput = new TranslatedEditText(context, null);
        customLevelInput.setLabel(getString(R.string.preference_option_custom));
        customLevelInput.setAsNumberEditor();
        customLevelInput.setText("");
        customLevelInput.setVisibility(View.GONE);
        customLevelInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Unused.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Unused.
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Unused.
            }
        });
        linearLayout.addView(customLevelInput);
    }

    private boolean isCustomLevelSelected() {
        return powerLevelSelector != null && powerLevelSelector.getSelectedItem() == CustomLevelOption.CUSTOM;
    }

    private void updateCustomLevelVisibility() {
        if (customLevelInput == null) {
            return;
        }
        final boolean customSelected = isCustomLevelSelected();
        customLevelInput.setVisibility(customSelected ? View.VISIBLE : View.GONE);
        if (!customSelected) {
            customLevelInput.setText("");
        }
    }


}
