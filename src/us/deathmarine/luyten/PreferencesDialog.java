/*
 * Created by Sodinger on 2026-12-05.
 * - Preferences dialog for UI language and text encoding.
 * Modified by Sodinger on 2026-12-06:
 * - Dialog texts use i18n; language change refreshes the UI.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package us.deathmarine.luyten;

import java.awt.*;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

public class PreferencesDialog extends JDialog {
    private static final long serialVersionUID = 1110390319772544429L;

    private final LuytenPreferences preferences;
    private final MainWindow mainWindow;
    private final JRadioButton chineseRadio;
    private final JComboBox<String> encodingCombo;

    public PreferencesDialog(MainWindow owner) {
        super(owner, I18n.getString("preferences.title"), ModalityType.APPLICATION_MODAL);
        this.mainWindow = owner;
        this.preferences = ConfigSaver.getLoadedInstance().getLuytenPreferences();

        JRadioButton englishRadio = new JRadioButton(I18n.getString("preferences.language.english"));
        chineseRadio = new JRadioButton(I18n.getString("preferences.language.chinese"));
        ButtonGroup languageGroup = new ButtonGroup();
        languageGroup.add(englishRadio);
        languageGroup.add(chineseRadio);
        if (LuytenPreferences.LANGUAGE_CHINESE.equals(preferences.getUiLanguage())) {
            chineseRadio.setSelected(true);
        } else {
            englishRadio.setSelected(true);
        }
        JPanel languagePanel = new JPanel();
        languagePanel.add(englishRadio);
        languagePanel.add(chineseRadio);

        encodingCombo = new JComboBox<>(LuytenPreferences.supportedEncodings());
        encodingCombo.setPreferredSize(new Dimension(120, 24));
        String savedEncoding = preferences.getTextEncoding();
        String matchedEncoding = LuytenPreferences.DEFAULT_TEXT_ENCODING;
        for (int i = 0; i < encodingCombo.getItemCount(); i++) {
            String item = encodingCombo.getItemAt(i);
            if (item.equalsIgnoreCase(savedEncoding)) {
                matchedEncoding = item;
                break;
            }
        }
        encodingCombo.setSelectedItem(matchedEncoding);

        JPanel content = new JPanel(new GridBagLayout());
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        content.add(new JLabel(I18n.getString("preferences.language")), c);
        c.gridx = 1;
        content.add(languagePanel, c);
        c.gridx = 0;
        c.gridy = 1;
        content.add(new JLabel(I18n.getString("preferences.textEncoding")), c);
        c.gridx = 1;
        content.add(encodingCombo, c);

        JButton okButton = new JButton(I18n.getString("common.ok"));
        okButton.setPreferredSize(new Dimension(80, 24));
        okButton.addActionListener(e -> {
            apply();
            dispose();
        });
        JButton cancelButton = new JButton(I18n.getString("common.cancel"));
        cancelButton.setPreferredSize(new Dimension(80, 24));
        cancelButton.addActionListener(e -> dispose());

        JPanel buttons = new JPanel();
        buttons.add(okButton);
        buttons.add(cancelButton);
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.CENTER;
        content.add(buttons, c);

        setContentPane(content);
        getRootPane().setDefaultButton(okButton);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(owner);
    }

    private void apply() {
        String oldLanguage = preferences.getUiLanguage();
        String newLanguage = chineseRadio.isSelected()
                ? LuytenPreferences.LANGUAGE_CHINESE
                : LuytenPreferences.LANGUAGE_ENGLISH;
        preferences.setUiLanguage(newLanguage);
        mainWindow.setTextEncoding((String) encodingCombo.getSelectedItem());
        if (!newLanguage.equals(oldLanguage)) {
            LogUtil.action("UI language changed to " + newLanguage);
            mainWindow.onLanguageChanged();
        }
    }
}
