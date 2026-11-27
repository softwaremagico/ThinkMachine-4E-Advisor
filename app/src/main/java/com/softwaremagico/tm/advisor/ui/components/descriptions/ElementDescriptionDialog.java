package com.softwaremagico.tm.advisor.ui.components.descriptions;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.softwaremagico.tm.Element;
import com.softwaremagico.tm.advisor.R;
import com.softwaremagico.tm.character.callings.Calling;
import com.softwaremagico.tm.character.callings.CallingFactory;
import com.softwaremagico.tm.character.capabilities.Capability;
import com.softwaremagico.tm.character.capabilities.CapabilityFactory;
import com.softwaremagico.tm.character.equipment.Agora;
import com.softwaremagico.tm.character.equipment.AgoraGroup;
import com.softwaremagico.tm.character.factions.Faction;
import com.softwaremagico.tm.character.factions.FactionFactory;
import com.softwaremagico.tm.character.perks.Perk;
import com.softwaremagico.tm.character.perks.PerkFactory;
import com.softwaremagico.tm.character.planets.Planet;
import com.softwaremagico.tm.character.planets.PlanetFactory;
import com.softwaremagico.tm.character.specie.Specie;
import com.softwaremagico.tm.character.specie.SpecieFactory;
import com.softwaremagico.tm.character.upbringing.Upbringing;
import com.softwaremagico.tm.character.upbringing.UpbringingFactory;
import com.softwaremagico.tm.file.modules.ModuleManager;
import com.softwaremagico.tm.language.Translator;
import com.softwaremagico.tm.restrictions.RestrictedCapability;
import com.softwaremagico.tm.restrictions.RestrictedCharacteristic;
import com.softwaremagico.tm.restrictions.RestrictedSkill;
import com.softwaremagico.tm.txt.TextFactory;

import java.util.stream.Collectors;

public class ElementDescriptionDialog<T extends Element> extends DialogFragment {
    protected static final String TABLE_STYLE = "border:1px solid;border-color:" + R.color.md_theme_onPrimaryContainer + ";margin-left:auto;margin-right:auto;font-size:70%";
    protected static final int TABLE_PADDING = 2;
    private final T element;
    private boolean contextualStylesEnabled = true;

    public ElementDescriptionDialog(T element) {
        super();
        this.element = element;
    }

    public ElementDescriptionDialog<T> setContextualStylesEnabled(boolean contextualStylesEnabled) {
        this.contextualStylesEnabled = contextualStylesEnabled;
        return this;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getDialog() == null) {
            return;
        }

        Window window = getDialog().getWindow();

        if (window == null) {
            return;
        }

        Rect size = window.getWindowManager().getCurrentWindowMetrics().getBounds();

        int width = size.width();

        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        window.setGravity(Gravity.CENTER);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        super.onCreateView(inflater, container, savedInstanceState);
        final View root = inflater.inflate(R.layout.description_window, container, false);
        WebView content = root.findViewById(R.id.content);
        Button closeButton = root.findViewById(R.id.close_button);
        closeButton.setOnClickListener(v -> dismiss());
        updateContent(content, element);
        return root;
    }

    private void updateContent(WebView content, T element) {
        content.loadData(setContent(element), "text/html", "UTF-8");
    }

    private String getHeader(T element) {
        return "<h2>" + adaptText(element.getNameRepresentation()) + "</h2>";
    }

    private String getBody(T element) {
        return "<p>" + adaptText(element.getDescription().getTranslatedText()) + "</p>";
    }

    private String getRestrictions(T element) {
        StringBuilder restrictions = new StringBuilder();
        StringBuilder restrictionsList = new StringBuilder();
        if (element.getRestrictions().getRestrictedToSpecies() != null && !element.getRestrictions().getRestrictedToSpecies().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_species)).append("</b> ")
                    .append(SpecieFactory.getInstance().getElements(element.getRestrictions().getRestrictedToSpecies())
                            .stream().map(Specie::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToUpbringing() != null && !element.getRestrictions().getRestrictedToUpbringing().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.upbringing)).append(":</b> ")
                    .append(UpbringingFactory.getInstance().getElements(element.getRestrictions().getRestrictedToUpbringing())
                            .stream().map(Upbringing::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToFactions() != null && !element.getRestrictions().getRestrictedToFactions().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_factions)).append("</b> ")
                    .append(FactionFactory.getInstance().getElements(element.getRestrictions().getRestrictedToFactions())
                            .stream().map(Faction::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToFactionGroups() != null && !element.getRestrictions().getRestrictedToFactionGroups().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_factions)).append("</b> ")
                    .append(FactionFactory.getInstance().getByFactionGroups(element.getRestrictions().getRestrictedToFactionGroups())
                            .stream().map(Faction::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToCallings() != null && !element.getRestrictions().getRestrictedToCallings().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_callings)).append("</b> ")
                    .append(CallingFactory.getInstance().getElements(element.getRestrictions().getRestrictedToCallings())
                            .stream().map(Calling::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToCapabilities() != null && !element.getRestrictions().getRestrictedToCapabilities().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_capabilities)).append("</b> ")
                    .append(element.getRestrictions().getRestrictedToCapabilities()
                            .stream().map(RestrictedCapability::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedPerks() != null && !element.getRestrictions().getRestrictedPerks().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_perks)).append("</b> ")
                    .append(PerkFactory.getInstance().getElements(element.getRestrictions().getRestrictedPerks())
                            .stream().map(Perk::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToPerksGroups() != null && !element.getRestrictions().getRestrictedToPerksGroups().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_perks)).append("</b> ")
                    .append(PerkFactory.getInstance().getElementsByGroup(element.getRestrictions().getRestrictedToPerksGroups())
                            .stream().map(Perk::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedToCapabilitiesGroups() != null && !element.getRestrictions().getRestrictedToCapabilitiesGroups().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_capabilities)).append("</b> ")
                    .append(CapabilityFactory.getInstance().getElementsByGroup(element.getRestrictions().getRestrictedToCapabilitiesGroups())
                            .stream().map(Capability::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedCharacteristics() != null && !element.getRestrictions().getRestrictedCharacteristics().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_characteristics)).append("</b> ")
                    .append(element.getRestrictions().getRestrictedCharacteristics()
                            .stream().map(RestrictedCharacteristic::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedSkills() != null && !element.getRestrictions().getRestrictedSkills().isEmpty()) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_skills)).append("</b> ")
                    .append(element.getRestrictions().getRestrictedSkills()
                            .stream().map(RestrictedSkill::getNameRepresentation)
                            .collect(Collectors.joining(", "))).append("</li>");
        }
        if (element.getRestrictions().getRestrictedLevel() != null) {
            restrictionsList.append("<li><b>").append(getString(R.string.restricted_levels)).append("</b> ")
                    .append(element.getRestrictions().getRestrictedLevel()).append("</li>");
        }
        if (element.getRestrictions().isRaisedInSpace()) {
            restrictionsList.append("<li>").append(getString(R.string.raised_in_space)).append("</li>");
        }
        if (restrictionsList.length() > 0) {
            restrictions.append("<p><b>").append(getString(R.string.restrictions)).append("</b></p>");
            restrictions.append("<ul>").append(restrictionsList).append("</ul>");
        }
        if (element.getRestrictions().isRestricted()) {
            restrictions.append("<p><b>");
            if (contextualStylesEnabled) {
                restrictions.append("<font color=\"").append(getColor(R.color.restricted)).append("\">");
            }
            restrictions.append(getString(R.string.restricted));
            if (contextualStylesEnabled) {
                restrictions.append("</font>");
            }
            restrictions.append("</b></p>");
        }
        return restrictions.toString();
    }

    private String setContent(T element) {
         return "<html><body style='text-align:justify;font-size:14px;"
                 + "color:" + getColor(R.color.md_theme_onPrimaryContainer) + ";"
                 + "background-color:" + getColor(R.color.md_theme_background) + "'>" +
                 getHeader(element) +
                 getBody(element) +
                 getDetails(element) +
                 getRestrictions(element) +
                 getModule(element) +
                 "</body></html>";
     }

    protected String getDetails(T element) {
         return "";
     }

    protected boolean areContextualStylesEnabled() {
        return contextualStylesEnabled;
    }

    protected String wrapWithColorIfEnabled(String content, boolean shouldHighlight, int colorRes) {
        if (!contextualStylesEnabled || !shouldHighlight) {
            return content;
        }
        return "<font color=\"" + getColor(colorRes) + "\">" + content + "</font>";
    }

     protected String getModule(T element) {
        try {
            if (element.getModuleId() != null && !element.getModuleId().isBlank()) {
                return "<p><b>" + getString(R.string.book) + ":</b> "
                        + ModuleManager.getModuleName(element.getModuleId(), Translator.getLanguage()) + "</p>";
            }
        } catch (Exception e) {
            // If moduleId is not available or there's an error, return empty
        }
        return "";
    }

    protected String getColor(int color) {
        int labelColor = ContextCompat.getColor(getContext(), color);
        //Removing Alpha value
        return String.format("%X", labelColor).substring(2);
    }

    protected String adaptText(String text) {
        return text.replaceAll("\\\\n", "<br><br>").trim().replaceAll(" +", " ");
    }

    protected String safeTranslateTextTag(String tag, String fallback) {
        if (tag == null || tag.isBlank()) {
            return fallback == null ? "" : fallback;
        }
        try {
            return TextFactory.getInstance().getElement(tag).getNameRepresentation();
        } catch (Exception e) {
            return fallback == null || fallback.isBlank() ? tag : fallback;
        }
    }

    protected String safeTranslateTextTag(String tag) {
        return safeTranslateTextTag(tag, tag);
    }

    protected String translateAgora(Agora agora) {
        if (agora == null) {
            return "";
        }
        return getStringResourceOrFallback("agora_" + agora.name().toLowerCase(), agora.name());
    }

    protected String translateAgoraGroup(AgoraGroup agoraGroup) {
        if (agoraGroup == null) {
            return "";
        }
        final String id = agoraGroup.name().toLowerCase();
        final String translatedGroup = getStringResourceOrFallback("agora_group_" + id, null);
        if (translatedGroup != null && !translatedGroup.isBlank()) {
            return translatedGroup;
        }
        //It is a faction
        try {
            final Faction faction = FactionFactory.getInstance().getElement(id);
            if (faction != null) return faction.getNameRepresentation();
        } catch (Exception ignored) { }
        //It is an upbringing
        try {
            final Upbringing upbringing = UpbringingFactory.getInstance().getElement(id);
            if (upbringing != null) return upbringing.getNameRepresentation();
        } catch (Exception ignored) { }
        //It is a planet
        try {
            final Planet planet = PlanetFactory.getInstance().getElement(id);
            if (planet != null) return planet.getNameRepresentation();
        } catch (Exception ignored) { }
        //It is a specie
        try {
            final Specie specie = SpecieFactory.getInstance().getElement(id);
            if (specie != null) return specie.getNameRepresentation();
        } catch (Exception ignored) { }
        return getStringResourceOrFallback("agora_group_" + id, id);
    }

    private String getStringResourceOrFallback(String resourceName, String fallback) {
        if (resourceName == null || resourceName.isBlank()) {
            return fallback == null ? "" : fallback;
        }
        if (getContext() == null) {
            return fallback == null ? resourceName : fallback;
        }
        final int resourceId = getResources().getIdentifier(resourceName, "string", requireContext().getPackageName());
        if (resourceId != 0) {
            return getString(resourceId);
        }
        return fallback == null ? resourceName : fallback;
    }
}
