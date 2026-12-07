/*
 * Modified by Sodinger on 2026-12-06:
 * - All menu texts now come from the i18n resource bundle.
 *
 * Modified by Sodinger on 2026-12-07:
 * - Added Help > View Logs menu item.
 *
 * Modified by Sodinger on 2026-12-05:
 * - Wired Settings > Preferences to the new PreferencesDialog.
 * - Extracted the About project panel into createAboutItwinsPane() for reuse on the welcome page.
 *
 * Modified by Sodinger on 2026-12-04:
 * - Rebranded About dialog to ITwins: new itwins.png icon, artifact/version title, author info and clickable project URL; project details now read from ProjectInfoTool.
 *
 * Modified by Sodinger on 2026-11-26:
 * - Rebuilt About dialog with Sodinger/Procyon images, runtime version, updated dependency info; changed shortcuts, added Legal menu and made fields final.
 *
 * Originally Copyright (c) 2019, Deathmarine.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Modifications Copyright (c) 2026, Sodinger.
 * Licensed under the same Apache License, Version 2.0.
 */
package us.deathmarine.luyten;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.ListIterator;
import java.util.Map;

import javax.swing.*;
import javax.swing.text.DefaultEditorKit;

import com.strobel.Procyon;
import com.strobel.decompiler.DecompilerSettings;
import com.strobel.decompiler.languages.Language;
import com.strobel.decompiler.languages.Languages;

/**
 * Main menu (only MainWindow should be called from here)
 */
public class MainMenuBar extends JMenuBar {
	private static final long serialVersionUID = -7949855817172562075L;
	private final MainWindow mainWindow;
	private final Map<String, Language> languageLookup = new HashMap<String, Language>();

	private JMenu recentFiles;
	private JMenuItem clearRecentFiles;
	private JCheckBoxMenuItem flattenSwitchBlocks;
	private JCheckBoxMenuItem forceExplicitImports;
	private JCheckBoxMenuItem forceExplicitTypes;
	private JCheckBoxMenuItem showSyntheticMembers;
	private JCheckBoxMenuItem excludeNestedTypes;
	private JCheckBoxMenuItem retainRedundantCasts;
	private JCheckBoxMenuItem unicodeReplacement;
	private JCheckBoxMenuItem debugLineNumbers;
	private JCheckBoxMenuItem showDebugInfo;
	private JCheckBoxMenuItem bytecodeLineNumbers;
	private JRadioButtonMenuItem java;
	private JRadioButtonMenuItem bytecode;
	private JRadioButtonMenuItem bytecodeAST;
	private ButtonGroup languagesGroup;
	private ButtonGroup themesGroup;
	private JCheckBoxMenuItem packageExplorerStyle;
	private JCheckBoxMenuItem filterOutInnerClassEntries;
	private JCheckBoxMenuItem singleClickOpenEnabled;
	private JCheckBoxMenuItem exitByEscEnabled;
	private final DecompilerSettings settings;
	private final LuytenPreferences luytenPrefs;

	public MainMenuBar(MainWindow mainWnd) {
		this.mainWindow = mainWnd;
		final ConfigSaver configSaver = ConfigSaver.getLoadedInstance();
		settings = configSaver.getDecompilerSettings();
		luytenPrefs = configSaver.getLuytenPreferences();

		final JMenu fileMenu = new JMenu(I18n.getString("menu.file"));
		fileMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(fileMenu);
		final JMenu editMenu = new JMenu(I18n.getString("menu.edit"));
		editMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(editMenu);
		final JMenu themesMenu = new JMenu(I18n.getString("menu.themes"));
		themesMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(themesMenu);
		final JMenu operationMenu = new JMenu(I18n.getString("menu.operation"));
		operationMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(operationMenu);
		final JMenu settingsMenu = new JMenu(I18n.getString("menu.settings"));
		settingsMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(settingsMenu);
		final JMenu helpMenu = new JMenu(I18n.getString("menu.help"));
		helpMenu.add(new JMenuItem(I18n.getString("common.loading")));
		this.add(helpMenu);

		// start quicker
		new Thread() {
			public void run() {
				try {
					// build menu later
					buildFileMenu(fileMenu);
					refreshMenuPopup(fileMenu);

					buildEditMenu(editMenu);
					refreshMenuPopup(editMenu);

					buildThemesMenu(themesMenu);
					refreshMenuPopup(themesMenu);

					buildOperationMenu(operationMenu);
					refreshMenuPopup(operationMenu);

					buildSettingsMenu(settingsMenu, configSaver);
					refreshMenuPopup(settingsMenu);

					buildHelpMenu(helpMenu);
					refreshMenuPopup(helpMenu);
					
					updateRecentFiles();
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}

			// refresh currently opened menu
			// (if user selected a menu before it was ready)
			private void refreshMenuPopup(JMenu menu) {
				try {
					if (menu.isPopupMenuVisible()) {
						menu.getPopupMenu().setVisible(false);
						menu.getPopupMenu().setVisible(true);
					}
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}
		}.start();
	}

	public void updateRecentFiles() {
		if (RecentFiles.paths.isEmpty()) {
			recentFiles.setEnabled(false);
			clearRecentFiles.setEnabled(false);
			return;
		} else {
			recentFiles.setEnabled(true);
			clearRecentFiles.setEnabled(true);
		}
		
		recentFiles.removeAll();
		ListIterator<String> li = RecentFiles.paths.listIterator(RecentFiles.paths.size());
		boolean rfSaveNeeded = false;
		
		while (li.hasPrevious()) {
			String path = li.previous();
			final File file = new File(path);
			
			if (!file.exists()) {
				rfSaveNeeded = true;
				continue;
			}
			
			JMenuItem menuItem = new JMenuItem(path);
			menuItem.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					mainWindow.loadNewFile(file);
				}
			});
			recentFiles.add(menuItem);
		}
		
		if (rfSaveNeeded) RecentFiles.save();
	}

	/**
	 * gou
	 * @param fileMenu
	 */
	private void buildFileMenu(final JMenu fileMenu) {
		fileMenu.removeAll();
		JMenuItem menuItem = new JMenuItem(I18n.getString("menu.file.open"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_O, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onOpenFileMenu();
			}
		});
		fileMenu.add(menuItem);
		fileMenu.addSeparator();

		menuItem = new JMenuItem(I18n.getString("menu.file.close"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_W, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				// 这里是什么？
				JTabbedPane house = mainWindow.getSelectedModel().house;
				
				if (e.getModifiers() != Event.CTRL_MASK || house.getTabCount() == 0) {
					mainWindow.onCloseFileMenu();
				} else {
					mainWindow.getSelectedModel().closeOpenTab(house.getSelectedIndex());
				}
			}
		});
		fileMenu.add(menuItem);
		fileMenu.addSeparator();
		// remove saveAs menu
		/*
		menuItem = new JMenuItem(I18n.getString("menu.file.saveAs"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_S, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onSaveAsMenu();
			}
		});
		fileMenu.add(menuItem);
		*/
		
		// remove saveAll menu
		/*
		menuItem = new JMenuItem(I18n.getString("menu.file.saveAll"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_E, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onSaveAllMenu();
			}
		});
		fileMenu.add(menuItem);
		 */
		// fileMenu.addSeparator();

		recentFiles = new JMenu(I18n.getString("menu.file.recentFiles"));
		fileMenu.add(recentFiles);
		
		clearRecentFiles = new JMenuItem(I18n.getString("menu.file.clearRecentFiles"));
		clearRecentFiles.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				RecentFiles.paths.clear();
				RecentFiles.save();
				updateRecentFiles();
			}
		});
		fileMenu.add(clearRecentFiles);
		
		fileMenu.addSeparator();

		// Only add the exit command for non-OS X. OS X handles its close
		// automatically
		if (!Boolean.getBoolean("apple.laf.useScreenMenuBar")) {
			menuItem = new JMenuItem(I18n.getString("menu.file.exit"));
			menuItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, InputEvent.ALT_MASK));
			menuItem.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					mainWindow.onExitMenu();
				}
			});
			fileMenu.add(menuItem);
		}
	}

	/**
	 * 构建Edit菜单的子菜单
	 * @param editMenu Edit菜单
	 */
	private void buildEditMenu(JMenu editMenu) {
		editMenu.removeAll();
		JMenuItem menuItem = null;
		// remove cut menu
		/*
		menuItem = new JMenuItem(I18n.getString("menu.edit.cut"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_X, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.setEnabled(false);
		editMenu.add(menuItem);
		 */

		menuItem = new JMenuItem(I18n.getString("menu.edit.copy"));
		menuItem.addActionListener(new DefaultEditorKit.CopyAction());
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_C, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		editMenu.add(menuItem);

		// remove paste menu
		/*
		menuItem = new JMenuItem(I18n.getString("menu.edit.paste"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_V, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.setEnabled(false);
		editMenu.add(menuItem);
		*/
		
		editMenu.addSeparator();

		menuItem = new JMenuItem(I18n.getString("menu.edit.selectAll"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_A, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onSelectAllMenu();
			}
		});
		editMenu.add(menuItem);
		editMenu.addSeparator();

		menuItem = new JMenuItem(I18n.getString("menu.edit.find"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_F, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onFindMenu();
			}
		});
		editMenu.add(menuItem);
		
		menuItem = new JMenuItem(I18n.getString("menu.edit.findNext"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if(mainWindow.findBox != null) mainWindow.findBox.fireExploreAction(true);
			}
		});
		editMenu.add(menuItem);
		
		menuItem = new JMenuItem(I18n.getString("menu.edit.findPrevious"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if(mainWindow.findBox != null) mainWindow.findBox.fireExploreAction(false);
			}
		});
		editMenu.add(menuItem);

		menuItem = new JMenuItem(I18n.getString("menu.edit.findAll"));
		menuItem.setAccelerator(
				KeyStroke.getKeyStroke(KeyEvent.VK_G, Toolkit.getDefaultToolkit().getMenuShortcutKeyMask()));
		menuItem.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onFindAllMenu();

			}
		});
		editMenu.add(menuItem);
	}

	private void buildThemesMenu(JMenu themesMenu) {
		themesMenu.removeAll();
		themesGroup = new ButtonGroup();
		JRadioButtonMenuItem a = new JRadioButtonMenuItem(new ThemeAction("Default", "default.xml"));
		a.setSelected("default.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);

		a = new JRadioButtonMenuItem(new ThemeAction("Default-Alt", "default-alt.xml"));
		a.setSelected("default-alt.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);

		a = new JRadioButtonMenuItem(new ThemeAction("Dark", "dark.xml"));
		a.setSelected("dark.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);

		a = new JRadioButtonMenuItem(new ThemeAction("Eclipse", "eclipse.xml"));
		a.setSelected("eclipse.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);

		a = new JRadioButtonMenuItem(new ThemeAction("Visual Studio", "vs.xml"));
		a.setSelected("vs.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);

		a = new JRadioButtonMenuItem(new ThemeAction("IntelliJ", "idea.xml"));
		a.setSelected("idea.xml".equals(luytenPrefs.getThemeXml()));
		themesGroup.add(a);
		themesMenu.add(a);
	}

	private void buildOperationMenu(JMenu operationMenu) {
		operationMenu.removeAll();
		packageExplorerStyle = new JCheckBoxMenuItem(I18n.getString("menu.operation.packageExplorerStyle"));
		packageExplorerStyle.setSelected(luytenPrefs.isPackageExplorerStyle());
		packageExplorerStyle.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				luytenPrefs.setPackageExplorerStyle(packageExplorerStyle.isSelected());
				mainWindow.onTreeSettingsChanged();
			}
		});
		operationMenu.add(packageExplorerStyle);

		filterOutInnerClassEntries = new JCheckBoxMenuItem(I18n.getString("menu.operation.filterInnerClasses"));
		filterOutInnerClassEntries.setSelected(luytenPrefs.isFilterOutInnerClassEntries());
		filterOutInnerClassEntries.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				luytenPrefs.setFilterOutInnerClassEntries(filterOutInnerClassEntries.isSelected());
				mainWindow.onTreeSettingsChanged();
			}
		});
		operationMenu.add(filterOutInnerClassEntries);

		singleClickOpenEnabled = new JCheckBoxMenuItem(I18n.getString("menu.operation.singleClickOpen"));
		singleClickOpenEnabled.setSelected(luytenPrefs.isSingleClickOpenEnabled());
		singleClickOpenEnabled.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				luytenPrefs.setSingleClickOpenEnabled(singleClickOpenEnabled.isSelected());
			}
		});
		operationMenu.add(singleClickOpenEnabled);

		exitByEscEnabled = new JCheckBoxMenuItem(I18n.getString("menu.operation.exitByEsc"));
		exitByEscEnabled.setSelected(luytenPrefs.isExitByEscEnabled());
		exitByEscEnabled.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				luytenPrefs.setExitByEscEnabled(exitByEscEnabled.isSelected());
			}
		});
		operationMenu.add(exitByEscEnabled);
	}

	private void buildSettingsMenu(JMenu settingsMenu, ConfigSaver configSaver) {
		settingsMenu.removeAll();
		ActionListener settingsChanged = new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				new Thread() {
					@Override
					public void run() {
						populateSettingsFromSettingsMenu();
						mainWindow.onSettingsChanged();
					}
				}.start();
			}
		};
		JMenuItem preferences = new JMenuItem(I18n.getString("menu.preferences"));
		preferences.addActionListener(e -> new PreferencesDialog(mainWindow).setVisible(true));
		settingsMenu.add(preferences);
		settingsMenu.addSeparator();
		flattenSwitchBlocks = new JCheckBoxMenuItem(I18n.getString("menu.settings.flattenSwitch"));
		flattenSwitchBlocks.setSelected(settings.getFlattenSwitchBlocks());
		flattenSwitchBlocks.addActionListener(settingsChanged);
		settingsMenu.add(flattenSwitchBlocks);

		forceExplicitImports = new JCheckBoxMenuItem(I18n.getString("menu.settings.forceExplicitImports"));
		forceExplicitImports.setSelected(settings.getForceExplicitImports());
		forceExplicitImports.addActionListener(settingsChanged);
		settingsMenu.add(forceExplicitImports);

		forceExplicitTypes = new JCheckBoxMenuItem(I18n.getString("menu.settings.forceExplicitTypes"));
		forceExplicitTypes.setSelected(settings.getForceExplicitTypeArguments());
		forceExplicitTypes.addActionListener(settingsChanged);
		settingsMenu.add(forceExplicitTypes);

		showSyntheticMembers = new JCheckBoxMenuItem(I18n.getString("menu.settings.showSyntheticMembers"));
		showSyntheticMembers.setSelected(settings.getShowSyntheticMembers());
		showSyntheticMembers.addActionListener(settingsChanged);
		settingsMenu.add(showSyntheticMembers);

		excludeNestedTypes = new JCheckBoxMenuItem(I18n.getString("menu.settings.excludeNestedTypes"));
		excludeNestedTypes.setSelected(settings.getExcludeNestedTypes());
		excludeNestedTypes.addActionListener(settingsChanged);
		settingsMenu.add(excludeNestedTypes);

		retainRedundantCasts = new JCheckBoxMenuItem(I18n.getString("menu.settings.retainRedundantCasts"));
		retainRedundantCasts.setSelected(settings.getRetainRedundantCasts());
		retainRedundantCasts.addActionListener(settingsChanged);
		settingsMenu.add(retainRedundantCasts);

		unicodeReplacement = new JCheckBoxMenuItem(I18n.getString("menu.settings.unicodeReplacement"));
		unicodeReplacement.setSelected(settings.isUnicodeOutputEnabled());
		unicodeReplacement.addActionListener(settingsChanged);
		settingsMenu.add(unicodeReplacement);

		debugLineNumbers = new JCheckBoxMenuItem(I18n.getString("menu.settings.debugLineNumbers"));
		debugLineNumbers.setSelected(settings.getShowDebugLineNumbers());
		debugLineNumbers.addActionListener(settingsChanged);
		settingsMenu.add(debugLineNumbers);

		JMenu debugSettingsMenu = new JMenu(I18n.getString("menu.settings.debugSettings"));
		showDebugInfo = new JCheckBoxMenuItem(I18n.getString("menu.settings.errorDiagnostics"));
		showDebugInfo.setSelected(settings.getIncludeErrorDiagnostics());
		showDebugInfo.addActionListener(settingsChanged);

		debugSettingsMenu.add(showDebugInfo);
		settingsMenu.add(debugSettingsMenu);
		settingsMenu.addSeparator();

		languageLookup.put(Languages.java().getName(), Languages.java());
		languageLookup.put(Languages.bytecode().getName(), Languages.bytecode());
		languageLookup.put(Languages.bytecodeAst().getName(), Languages.bytecodeAst());

		languagesGroup = new ButtonGroup();
		java = new JRadioButtonMenuItem(Languages.java().getName());
		java.getModel().setActionCommand(Languages.java().getName());
		java.setSelected(Languages.java().getName().equals(settings.getLanguage().getName()));
		languagesGroup.add(java);
		settingsMenu.add(java);
		bytecode = new JRadioButtonMenuItem(Languages.bytecode().getName());
		bytecode.getModel().setActionCommand(Languages.bytecode().getName());
		bytecode.setSelected(Languages.bytecode().getName().equals(settings.getLanguage().getName()));
		languagesGroup.add(bytecode);
		settingsMenu.add(bytecode);
		bytecodeAST = new JRadioButtonMenuItem(Languages.bytecodeAst().getName());
		bytecodeAST.getModel().setActionCommand(Languages.bytecodeAst().getName());
		bytecodeAST.setSelected(Languages.bytecodeAst().getName().equals(settings.getLanguage().getName()));
		languagesGroup.add(bytecodeAST);
		settingsMenu.add(bytecodeAST);

		JMenu debugLanguagesMenu = new JMenu(I18n.getString("menu.settings.debugLanguages"));
		for (final Language language : Languages.debug()) {
			final JRadioButtonMenuItem m = new JRadioButtonMenuItem(language.getName());
			m.getModel().setActionCommand(language.getName());
			m.setSelected(language.getName().equals(settings.getLanguage().getName()));
			languagesGroup.add(m);
			debugLanguagesMenu.add(m);
			languageLookup.put(language.getName(), language);
		}
		for (AbstractButton button : Collections.list(languagesGroup.getElements())) {
			button.addActionListener(settingsChanged);
		}
		settingsMenu.add(debugLanguagesMenu);

		bytecodeLineNumbers = new JCheckBoxMenuItem(I18n.getString("menu.settings.bytecodeLineNumbers"));
		bytecodeLineNumbers.setSelected(settings.getIncludeLineNumbersInBytecode());
		bytecodeLineNumbers.addActionListener(settingsChanged);
		settingsMenu.add(bytecodeLineNumbers);
	}

	private void buildHelpMenu(JMenu helpMenu) {
		helpMenu.removeAll();
		// About菜单
		JMenuItem aboutMenu = new JMenuItem(I18n.getString("menu.help.about"));
		aboutMenu.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent event) {
				JPanel pane = new JPanel();
				pane.setLayout(new BoxLayout(pane, BoxLayout.PAGE_AXIS));

				pane.add(createAboutItwinsPane());
				// 分割线
				JSeparator hLine = new JSeparator(SwingConstants.HORIZONTAL);
				hLine.setPreferredSize(new Dimension(1, 1));
				pane.add(hLine);

				// 关于Luyten
				addAboutLuyten(pane);
				JSeparator hLine2 = new JSeparator(SwingConstants.HORIZONTAL);
				hLine2.setPreferredSize(new Dimension(1, 1));
				pane.add(hLine2);

				pane.add(new JLabel("Powered By:"));
				// 加载图片，建议放到resources下，用getResource读取（打包后也能读到）
				ImageIcon procyonIcon = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/procyon.png"));
				JLabel procyonLabel = new JLabel(procyonIcon);
				pane.add(procyonLabel);


				String procyon = "https://github.com/mstrobel/procyon";
				JLabel link = new JLabel("<HTML><FONT color=\"#000099\"><U>" + procyon + "</U></FONT></HTML>");
				link.setCursor(new Cursor(Cursor.HAND_CURSOR));
				link.addMouseListener(new LinkListener(procyon, link));
				pane.add(link);
				pane.add(new JLabel("Version: " + Procyon.version()));
				pane.add(new JLabel("Copyright (c) 2015 Mike Strobel"));
				String rsyntax = "https://github.com/bobbylight/RSyntaxTextArea";
				link = new JLabel("<HTML><FONT color=\"#000099\"><U>" + rsyntax + "</U></FONT></HTML>");
				link.setCursor(new Cursor(Cursor.HAND_CURSOR));
				link.addMouseListener(new LinkListener(rsyntax, link));
				pane.add(link);
				pane.add(new JLabel("Version: 4.0.2"));
				pane.add(new JLabel("Copyright (c) 2021, Robert Futrell"));
				pane.add(new JLabel(" "));
//				JOptionPane.showMessageDialog(null, pane);
				JOptionPane.showMessageDialog(null, pane, I18n.getString("menu.help.about"), JOptionPane.PLAIN_MESSAGE);
			}

			/**
			 * 添加关于Luyten的信息
			 * @param pane
			 */
			private void addAboutLuyten(JPanel pane) {
				JLabel title = new JLabel("Luyten 0.7.0 " + Luyten.getVersion());
				title.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
				pane.add(title);
				pane.add(new JLabel("by Deathmarine"));
				String project = "https://github.com/deathmarine/Luyten/";
				JLabel link = new JLabel("<HTML><FONT color=\"#000099\"><U>" + project + "</U></FONT></HTML>");
				link.setCursor(new Cursor(Cursor.HAND_CURSOR));
				link.addMouseListener(new LinkListener(project, link));
				pane.add(link);
				pane.add(new JLabel("Contributions By:"));
				pane.add(new JLabel("zerdei, toonetown, dstmath, atayan,"));
				pane.add(new JLabel("virustotalop, xtrafrancyz, vlsi, psytester,"));
				pane.add(new JLabel("mbax, Quitten, mstrobel, talshalti, kasperkarlsson, "));
				pane.add(new JLabel("FisheyLP, clevertension and Syquel"));
				pane.add(new JLabel(" "));
			}
		});
		helpMenu.add(aboutMenu);
		// Legal菜单
		JMenuItem legalMenu = new JMenuItem(I18n.getString("menu.help.legal"));
		legalMenu.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onLegalMenu();
			}
		});
		helpMenu.add(legalMenu);
		// 日志查看菜单
		JMenuItem logMenu = new JMenuItem(I18n.getString("menu.help.log"));
		logMenu.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onLogMenu();
			}
		});
		helpMenu.add(logMenu);
		// Debug菜单
		JMenu debugMenu = new JMenu(I18n.getString("menu.debug"));
		JMenuItem debugChildMenu = new JMenuItem(I18n.getString("menu.debug.listClasses"));
		debugChildMenu.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				mainWindow.onListLoadedClasses();
			}
		});
		debugMenu.add(debugChildMenu);
		helpMenu.add(debugMenu);

	}

	private void populateSettingsFromSettingsMenu() {
		// synchronized: do not disturb decompiler at work (synchronize every
		// time before run decompiler)
		synchronized (settings) {
			settings.setFlattenSwitchBlocks(flattenSwitchBlocks.isSelected());
			settings.setForceExplicitImports(forceExplicitImports.isSelected());
			settings.setShowSyntheticMembers(showSyntheticMembers.isSelected());
			settings.setExcludeNestedTypes(excludeNestedTypes.isSelected());
			settings.setForceExplicitTypeArguments(forceExplicitTypes.isSelected());
			settings.setRetainRedundantCasts(retainRedundantCasts.isSelected());
			settings.setIncludeErrorDiagnostics(showDebugInfo.isSelected());
			settings.setUnicodeOutputEnabled(unicodeReplacement.isSelected());
			settings.setShowDebugLineNumbers(debugLineNumbers.isSelected());
			//
			// Note: You shouldn't ever need to set this. It's only for
			// languages that support catch
			// blocks without an exception variable. Java doesn't allow this. I
			// think Scala does.
			//
			// settings.setAlwaysGenerateExceptionVariableForCatchBlocks(true);
			//

			final ButtonModel selectedLanguage = languagesGroup.getSelection();
			if (selectedLanguage != null) {
				final Language language = languageLookup.get(selectedLanguage.getActionCommand());

				if (language != null) {
					settings.setLanguage(language);
				}
			}

			if (java.isSelected()) {
				settings.setLanguage(Languages.java());
			} else if (bytecode.isSelected()) {
				settings.setLanguage(Languages.bytecode());
			} else if (bytecodeAST.isSelected()) {
				settings.setLanguage(Languages.bytecodeAst());
			}
			settings.setIncludeLineNumbersInBytecode(bytecodeLineNumbers.isSelected());
		}
	}

	private class ThemeAction extends AbstractAction {
		private static final long serialVersionUID = -6618680171943723199L;
		private final String xml;

		public ThemeAction(String name, String xml) {
			putValue(NAME, name);
			this.xml = xml;
		}

		@Override
		public void actionPerformed(ActionEvent e) {
			luytenPrefs.setThemeXml(xml);
			mainWindow.onThemesChanged();
		}
	}

	public static JPanel createAboutItwinsPane() {
		JPanel pane = new JPanel();
		pane.setLayout(new BoxLayout(pane, BoxLayout.PAGE_AXIS));

		ImageIcon itwinsIcon = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/itwins.png"));
		Image scaled = itwinsIcon.getImage().getScaledInstance(128, 128, Image.SCALE_AREA_AVERAGING);
		pane.add(new JLabel(new ImageIcon(scaled)));
		JLabel title = new JLabel(ProjectInfoTool.getArtifactId() + " " + ProjectInfoTool.getVersion());
		title.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
		pane.add(title);
		pane.add(new JLabel(ProjectInfoTool.getAuthor()));
		JLabel itwinsUrl = new JLabel("<HTML><FONT color=\"#000099\"><U>" + ProjectInfoTool.getUrl() + "</U></FONT></HTML>");
		itwinsUrl.setCursor(new Cursor(Cursor.HAND_CURSOR));
		itwinsUrl.addMouseListener(new LinkListener(ProjectInfoTool.getUrl(), itwinsUrl));
		pane.add(itwinsUrl);
		return pane;
	}

	private static class LinkListener extends MouseAdapter {
		String link;
		JLabel label;

		public LinkListener(String link, JLabel label) {
			this.link = link;
			this.label = label;
		}

		@Override
		public void mouseClicked(MouseEvent e) {
			try {
				Desktop.getDesktop().browse(new URI(link));
			} catch (Exception e1) {
				e1.printStackTrace();
			}
		}

		@Override
		public void mouseEntered(MouseEvent e) {
			label.setText("<HTML><FONT color=\"#00aa99\"><U>" + link + "</U></FONT></HTML>");
		}

		@Override
		public void mouseExited(MouseEvent e) {
			label.setText("<HTML><FONT color=\"#000099\"><U>" + link + "</U></FONT></HTML>");
		}

	}
}
