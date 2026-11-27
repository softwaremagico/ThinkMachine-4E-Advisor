package com.softwaremagico.tm.advisor.ui.components;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.softwaremagico.tm.Element;
import com.softwaremagico.tm.Option;
import com.softwaremagico.tm.OptionSelector;
import com.softwaremagico.tm.character.CharacterSelectedElement;
import com.softwaremagico.tm.character.CharacterPlayer;

import java.util.List;

/**
 * Minimal host used to exercise {@link OptionSelectorLayout} in isolation.
 */
public class TestOptionSelectorHostFragment extends Fragment {
    private OptionSelectorLayout<Element, Option<Element>> layout;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final FrameLayout root = new FrameLayout(requireContext());
        layout = new OptionSelectorLayout<>(requireContext(), null);
        root.addView(layout);
        return root;
    }

    public void configure(Class<? extends Option> clazz, List<OptionSelector<Element, Option<Element>>> selectors,
                          List<CharacterSelectedElement> selections, CharacterPlayer characterPlayer) {
        layout.setElements((Class) clazz, selectors, selections, false, true, characterPlayer);
    }

    public OptionSelectorLayout<Element, Option<Element>> getOptionSelectorLayout() {
        return layout;
    }
}
