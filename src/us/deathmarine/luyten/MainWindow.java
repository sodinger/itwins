/*
 * Modified by Sodinger on 2026-11-26 / 2026-11-30 / 2026-12-02 / 2026-12-04:
 * - Replaced the old Toolkit/ImageIcon window icon loading with LuytenTool.INSTANCE.getImage().
 * - Reworked the bottom status bar into separate left/right panels with raised bevel borders and fixed preferred widths.
 * - Switched jarsTabbedPane to SCROLL_TAB_LAYOUT and added a custom BasicTabbedPaneUI that hides the DEFAULT tab header.
 * - Added Model.Tab components to jar tabs and adjusted duplicate-file open/close handling.
 * - Made config/state fields final and cleaned up minor control-flow and null checks.
 * - Fixed Ctrl+W leaving the jar-level tab open after closing a file.
 * - Added a UTF-8/GBK selector in the status bar and applied it to text tab decoding and saving.
 * - Adjusted the encoding selector position and widened it in the bottom-right status area.
 * - Fixed "List JVM Classes" on Java 9+: ClassLoader.classes is hidden from getDeclaredField, so read the unfiltered field via getDeclaredFields0.
 * - Loaded the full supported encoding list in the status bar and exposed setTextEncoding() for PreferencesDialog.
 * - Show the About project panel in the Code area on every startup.
 * - Added onCodeFontChanged() to keep the Structure tree font in sync with the Code area.
 * - Replaced status bar BevelBorders with flat borders for FlatLaf.
 * - Removed the custom BasicTabbedPaneUI; FlatLaf now paints jar tabs.
 * - Welcome view is now the content pane directly (no default tab header); switching to jar tabs on first file open.
 * - Fixed status bar divider drag by removing fixed getDividerLocation() overrides.
 * - Aligned status bar divider with the Structure/Code divider width.
 * - Added onLanguageChanged() to rebuild the menu bar with new locale texts.
 *
 * Modified by Sodinger on 2026-12-06:
 * - Refreshed Structure/Code area titles on the default view and all loaded models when UI language changes.
 * Modified by Sodinger on 2026-12-07:
 * - Added onTreeNavigationRequest() to forward double-click method navigation to the Structure tree.
 * - Update the window title only when JAR tabs change; Code tab switches do not affect it.
 * - Read the window title from the app.title i18n resource and refresh it on language changes.
 * - Added onLogMenu() to display recent log output from the Help menu.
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
import java.awt.dnd.DropTarget;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Callable;

import javax.swing.*;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;

/**
 * Dispatcher
 */
public class MainWindow extends JFrame {
	private static final long serialVersionUID = 5265556630724988013L;

	private final JProgressBar bar;
	private final Model defaultModel;
	private final JLabel label;
	private final JComboBox<String> encodingComboBox;
	FindBox findBox;
	private FindAllBox findAllBox;
	private final ConfigSaver configSaver;
	private final WindowPosition windowPosition;
	private final LuytenPreferences luytenPrefs;
	private final FileDialog fileDialog;
	private final FileSaver fileSaver;
	private final JTabbedPane jarsTabbedPane;
	private final Map<String, Model> jarModels;
	public MainMenuBar mainMenuBar;

	public MainWindow(File fileFromCommandLine) {
		configSaver = ConfigSaver.getLoadedInstance();
		windowPosition = configSaver.getMainWindowPosition();
		luytenPrefs = configSaver.getLuytenPreferences();

		jarModels = new HashMap<>();
		mainMenuBar = new MainMenuBar(this);
		this.setJMenuBar(mainMenuBar);

		this.adjustWindowPositionBySavedState();
		this.setHideFindBoxOnMainWindowFocus();
		this.setShowFindAllBoxOnMainWindowFocus();
		this.setQuitOnWindowClosing();
		this.setTitle(I18n.getString("app.title"));
		this.setIconImage(LuytenTool.INSTANCE.getImage("/resources/itwins.png"));
//		this.setIconImage(LuytenTool.INSTANCE.getImage("/resources/Luyten.png"));
//		this.setIconImage(new ImageIcon(LuytenTool.LUYTEN_TOOL.getImage("/resources/Luyten.png")).getImage());

		// 左下区域
		JPanel leftBottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
		label = new JLabel();
		label.setHorizontalAlignment(JLabel.LEFT);
		
		leftBottomPanel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
		leftBottomPanel.setPreferredSize(new Dimension(this.getWidth() / 2, 32));
		leftBottomPanel.add(label);
		// 右下区域
		JPanel rightBottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
		encodingComboBox = new JComboBox<>(LuytenPreferences.supportedEncodings());
		encodingComboBox.setPrototypeDisplayValue("UTF-8");
		encodingComboBox.setPreferredSize(new Dimension(120, 22));
		encodingComboBox.setToolTipText("Text encoding for opened non-class files");
		String savedEncoding = luytenPrefs.getTextEncoding();
		String matchedEncoding = LuytenPreferences.DEFAULT_TEXT_ENCODING;
		for (int i = 0; i < encodingComboBox.getItemCount(); i++) {
			String item = encodingComboBox.getItemAt(i);
			if (item.equalsIgnoreCase(savedEncoding)) {
				matchedEncoding = item;
				break;
			}
		}
		encodingComboBox.setSelectedItem(matchedEncoding);
		luytenPrefs.setTextEncoding(matchedEncoding);
		encodingComboBox.addActionListener(e -> {
			String encoding = (String) encodingComboBox.getSelectedItem();
			if (encoding == null) {
				return;
			}
			luytenPrefs.setTextEncoding(encoding);
			Charset charset = charsetForName(encoding);
			Model selectedModel = getSelectedModel();
			if (selectedModel != null) {
				selectedModel.applyEncodingToCurrentTab(charset);
			}
		});

		bar = new JProgressBar();
		bar.setStringPainted(true);
		bar.setOpaque(false);
		bar.setVisible(false);
		rightBottomPanel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 10));
		rightBottomPanel.setPreferredSize(new Dimension(this.getWidth() / 3, 32));
		rightBottomPanel.add(encodingComboBox);
		rightBottomPanel.add(bar);

		jarsTabbedPane = new JTabbedPane(SwingConstants.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
		defaultModel = new Model(this);
		defaultModel.showWelcome(MainMenuBar.createAboutItwinsPane());
		this.getContentPane().add(defaultModel, BorderLayout.CENTER);
		jarsTabbedPane.addChangeListener(e -> updateWindowTitle(getSelectedModel()));

		JSplitPane spt = this.createJSplitPane(leftBottomPanel, rightBottomPanel);
		this.add(spt, BorderLayout.SOUTH);
		Model jarModel = null;
		if (fileFromCommandLine != null) {
			jarModel = loadNewFile(fileFromCommandLine);
		}

		try {
			DropTarget dt = new DropTarget();
			dt.addDropTargetListener(new DropListener(this));
			this.setDropTarget(dt);
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}

		fileDialog = new FileDialog(this);
		fileSaver = new FileSaver(bar, label);

		if (jarModel != null) {
			this.setExitOnEscWhenEnabled(jarModel);
		}

		if (jarModel != null && (FilenameExtension.DOT_JAR.endsWith(fileFromCommandLine.getName().toLowerCase())
				|| FilenameExtension.DOT_ZIP.endsWith(fileFromCommandLine.getName().toLowerCase()))) {
			jarModel.startWarmUpThread();
		}
		
		if (RecentFiles.load() > 0) {
			mainMenuBar.updateRecentFiles();
		}
	}

	private JSplitPane createJSplitPane(JPanel panel1, JPanel panel2) {
		JSplitPane spt = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panel1, panel2);
		spt.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UIManager.getColor("Separator.foreground")));
		spt.setPreferredSize(new Dimension(this.getWidth(), 40));
		spt.setDividerLocation(400 % this.getWidth());
		return spt;
	}

	private void showWelcomeView() {
		this.getContentPane().remove(jarsTabbedPane);
		this.getContentPane().add(defaultModel, BorderLayout.CENTER);
		this.getContentPane().revalidate();
		this.getContentPane().repaint();
	}

	private void showJarTabs() {
		this.getContentPane().remove(defaultModel);
		this.getContentPane().add(jarsTabbedPane, BorderLayout.CENTER);
		this.getContentPane().revalidate();
		this.getContentPane().repaint();
	}

	public void onOpenFileMenu() {
		File selectedFile = fileDialog.doOpenDialog();
		if (selectedFile != null) {
			LogUtil.info("[Open]: Opening " + selectedFile.getAbsolutePath());
			this.loadNewFile(selectedFile);
		}
	}
	
	public Model loadNewFile(final File file) {
		LogUtil.action("Open file: " + (file == null ? "<null>" : file.getAbsolutePath()));
		// In case we open the same file again
		// we remove the old entry to force a refresh
        assert file != null;
        if (jarModels.containsKey(file.getAbsolutePath())) {
			// 这3行，重复打开相同的文件，移除原打开的文件，关闭打开的文件
//			jarModels.remove(file.getAbsolutePath());
//			int index = jarsTabbedPane.indexOfTab(file.getName());
//			jarsTabbedPane.remove(index);
			
			// 这3行，重复打开相同的文件，不会导致tab重复显示，不清空原先打开的文件
			showJarTabs();
			int index = jarsTabbedPane.indexOfTab(file.getName());
			jarsTabbedPane.setSelectedIndex(index);
			return new Model(this);
		}

		showJarTabs();
		Model jarModel = new Model(this);
		jarModel.loadFile(file);
		jarModels.put(file.getAbsolutePath(), jarModel);
		jarsTabbedPane.addTab(file.getName(), jarModel);
		jarsTabbedPane.setSelectedComponent(jarModel);

		final String tabName = file.getName();
		int index = jarsTabbedPane.indexOfTab(tabName);
		Model.Tab tabUI = new Model.Tab(tabName, new Callable<Void>() {
			@Override
			public Void call() {
				int index = jarsTabbedPane.indexOfTab(tabName);
				jarModels.remove(file.getAbsolutePath());
				jarsTabbedPane.remove(index);
				if (jarsTabbedPane.getTabCount() == 0) {
					showWelcomeView();
				}
				return null;
			}
		});
		jarsTabbedPane.setTabComponentAt(index, tabUI);
		return jarModel;
	}

	/**
	 * 使用File -> Close File(Ctrl+W) 关闭文件时触发
	 */
	public void onCloseFileMenu() {
		LogUtil.action("Close file");
		Model selectedModel = this.getSelectedModel();
		if (selectedModel == null) {
			return;
		}
		File openedFile = selectedModel.getOpenedFile();
		selectedModel.closeFile();

		int index = jarsTabbedPane.indexOfComponent(selectedModel);
		if (index >= 0) {
			jarsTabbedPane.remove(index);
		}
		if (openedFile != null) {
			jarModels.remove(openedFile.getAbsolutePath());
		}
		if (jarsTabbedPane.getTabCount() == 0) {
			showWelcomeView();
		}
	}

	public void onSaveAsMenu() {
		LogUtil.action("Save As");
		RSyntaxTextArea pane = this.getSelectedModel().getCurrentTextArea();
		if (pane == null) {
			return;
		}
		String tabTitle = this.getSelectedModel().getCurrentTabTitle();
		if (tabTitle == null) {
			return;
		}
		String recommendedFileName = tabTitle.replace(FilenameExtension.DOT_CLASS, FilenameExtension.DOT_JAVA);
		File selectedFile = fileDialog.doSaveDialog(recommendedFileName);
		if (selectedFile != null) {
			fileSaver.saveText(pane.getText(), selectedFile, getSelectedEncoding());
		}
	}

	public void onSaveAllMenu() {
		LogUtil.action("Save All");
		File openedFile = this.getSelectedModel().getOpenedFile();
		if (openedFile == null) {
			return;
		}
		String fileName = openedFile.getName();
		if (fileName.endsWith(FilenameExtension.DOT_CLASS)) {
			fileName = fileName.replace(FilenameExtension.DOT_CLASS, FilenameExtension.DOT_JAVA);
		} else if (fileName.toLowerCase().endsWith(FilenameExtension.DOT_JAR)) {
			fileName = "decompiled-" + fileName.replaceAll("\\.[jJ][aA][rR]", FilenameExtension.DOT_ZIP);
		} else {
			fileName = "saved-" + fileName;
		}

		File selectedFileToSave = fileDialog.doSaveAllDialog(fileName);
		if (selectedFileToSave != null) {
			fileSaver.saveAllDecompiled(openedFile, selectedFileToSave);
		}
	}

	public void onExitMenu() {
		quit();
	}

	public void onSelectAllMenu() {
		try {
			RSyntaxTextArea pane = this.getSelectedModel().getCurrentTextArea();
			if (pane != null) {
				pane.requestFocusInWindow();
				pane.setSelectionStart(0);
				pane.setSelectionEnd(pane.getText().length());
			}
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	public void onFindMenu() {
		LogUtil.action("Find opened");
		try {
			RSyntaxTextArea pane = this.getSelectedModel().getCurrentTextArea();
			if (pane != null) {
				if (findBox == null) {
					findBox = new FindBox(this);
				}
				findBox.showFindBox();
			}
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	public void onFindAllMenu() {
		LogUtil.action("Find All opened");
		try {
			if (findAllBox == null) {
				findAllBox = new FindAllBox(this);
			}
			findAllBox.showFindBox();

		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	public void onLegalMenu() {
		new Thread() {
			public void run() {
				try {
					bar.setVisible(true);
					bar.setIndeterminate(true);
					String legalStr = getLegalStr();
					getSelectedModel().showLegal(legalStr);
				} finally {
					bar.setIndeterminate(false);
					bar.setVisible(false);
				}
			}
		}.start();
	}

	public void onLogMenu() {
		LogUtil.action("View logs");
		new Thread(new Runnable() {
			@Override
			public void run() {
				SwingUtilities.invokeLater(() -> {
					bar.setVisible(true);
					bar.setIndeterminate(true);
				});
				try {
					final String logText = LogUtil.readLogText();
					SwingUtilities.invokeLater(() -> {
						try {
							getSelectedModel().show(I18n.getString("menu.help.log"), logText);
						} finally {
							bar.setIndeterminate(false);
							bar.setVisible(false);
						}
					});
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
					SwingUtilities.invokeLater(() -> {
						bar.setIndeterminate(false);
						bar.setVisible(false);
					});
				}
			}
		}).start();
	}

	public void onListLoadedClasses() {
		try {
			StringBuilder sb = new StringBuilder();
			ClassLoader myCL = Thread.currentThread().getContextClassLoader();
			bar.setVisible(true);
			bar.setIndeterminate(true);
			while (myCL != null) {
				sb.append("ClassLoader: ").append(myCL).append("\n");
				Iterator<?> iter = list(myCL);
				if (iter == null) {
					sb.append("\t(unavailable: JVM internals are not opened; see log for details)\n");
				} else {
					while (iter.hasNext()) {
						sb.append("\t").append(iter.next()).append("\n");
					}
				}
				myCL = myCL.getParent();
			}
			this.getSelectedModel().show("Debug", sb.toString());
		} finally {
			bar.setIndeterminate(false);
			bar.setVisible(false);
		}
	}

	private static Iterator<?> list(ClassLoader CL) {
		try {
			// getDeclaredField hides ClassLoader.classes on Java 9+, use the unfiltered native accessor.
			Method getDeclaredFields0 = Class.class.getDeclaredMethod("getDeclaredFields0", boolean.class);
			getDeclaredFields0.setAccessible(true);
			Field classesField = null;
			for (Field field : (Field[]) getDeclaredFields0.invoke(java.lang.ClassLoader.class, Boolean.FALSE)) {
				if ("classes".equals(field.getName())) {
					classesField = field;
					break;
				}
			}
			if (classesField == null) {
				throw new NoSuchFieldException("classes");
			}
			classesField.setAccessible(true);
			Object classes = classesField.get(CL);
			if (classes instanceof java.util.List<?>) {
				return ((java.util.List<?>) classes).iterator();
			}
			if (classes instanceof Vector<?>) {
				return ((Vector<?>) classes).iterator();
			}
			throw new IllegalStateException("Unexpected classes field type: " + classes);
		} catch (Throwable e) {
			LogUtil.error("Unable to list loaded classes of " + CL
					+ ": JVM internals are not opened; add --add-opens=java.base/java.lang=ALL-UNNAMED to JVM options", null);
			return null;
		}
	}

	private String getLegalStr() {
		StringBuilder sb = new StringBuilder();
		try {
			BufferedReader reader = new BufferedReader(
					new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/distfiles/Procyon.License.txt"))));
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line).append("\n");
			}
			sb.append("\n\n\n\n\n");
			reader = new BufferedReader(
					new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream("/distfiles/RSyntaxTextArea.License.txt"))));
			while ((line = reader.readLine()) != null) {
				sb.append(line).append("\n");
			}
		} catch (IOException e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
		return sb.toString();
	}

	public void onThemesChanged() {
		for (Model jarModel : jarModels.values()) {
			jarModel.changeTheme(luytenPrefs.getThemeXml());
			luytenPrefs.setFont_size(jarModel.getTheme().baseFont.getSize());
//			jarModel.applyStructureFont(null);
		}
	}

	@Deprecated
	public void onCodeFontChanged(Font font) {
		/*
		for (Model jarModel : jarModels.values()) {
			jarModel.applyStructureFont(font);
		}
		 */
	}

	public void onSettingsChanged() {
		LogUtil.action("Settings changed");
		for (Model jarModel : jarModels.values()) {
			jarModel.updateOpenClasses();
		}
	}

	public void onTreeSettingsChanged() {
		LogUtil.action("Tree settings changed");
		for (Model jarModel : jarModels.values()) {
			jarModel.updateTree();
		}
	}

	public void onLanguageChanged() {
		mainMenuBar = new MainMenuBar(this);
		this.setJMenuBar(mainMenuBar);
		defaultModel.refreshI18n();
		for (Model jarModel : jarModels.values()) {
			jarModel.refreshI18n();
		}
		updateWindowTitle(getSelectedModel());
		this.revalidate();
		this.repaint();
	}

	public void onFileDropped(File file) {
		if (file != null) {
			this.loadNewFile(file);
		}
	}

	public void onFileLoadEnded(File file, boolean isSuccess) {
		try {
			updateWindowTitle(file != null && isSuccess ? file.getName() : null);
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	private void updateWindowTitle(Model model) {
		updateWindowTitle(model == null ? null : model.getOpenedFileName());
	}

	private void updateWindowTitle(String jarName) {
		String appTitle = I18n.getString("app.title");
		final String title = jarName == null || jarName.trim().isEmpty()
				? appTitle
				: appTitle + " - " + jarName;
		SwingUtilities.invokeLater(() -> setTitle(title));
	}

	public void onNavigationRequest(String uniqueStr) {
		this.getSelectedModel().navigateTo(uniqueStr);
	}

	public void onTreeNavigationRequest(String uniqueStr) {
		this.getSelectedModel().selectMethodInTree(uniqueStr);
	}

	private void adjustWindowPositionBySavedState() {
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		if (!windowPosition.isSavedWindowPositionValid()) {
			final Dimension center = new Dimension((int) (screenSize.width * 0.75), (int) (screenSize.height * 0.75));
			final int x = (int) (center.width * 0.2);
			final int y = (int) (center.height * 0.2);
			this.setBounds(x, y, center.width, center.height);
		} else if (windowPosition.isFullScreen()) {
			int heightMinusTray = screenSize.height;
			if (screenSize.height > 30) {
				heightMinusTray -= 30;
			}
			this.setBounds(0, 0, screenSize.width, heightMinusTray);
			this.setExtendedState(JFrame.MAXIMIZED_BOTH);

			this.addComponentListener(new ComponentAdapter() {
				@Override
				public void componentResized(ComponentEvent e) {
					if (MainWindow.this.getExtendedState() != JFrame.MAXIMIZED_BOTH) {
						windowPosition.setFullScreen(false);
						if (windowPosition.isSavedWindowPositionValid()) {
							MainWindow.this.setBounds(windowPosition.getWindowX(), windowPosition.getWindowY(),
									windowPosition.getWindowWidth(), windowPosition.getWindowHeight());
						}
						MainWindow.this.removeComponentListener(this);
					}
				}
			});

		} else {
			this.setBounds(windowPosition.getWindowX(), windowPosition.getWindowY(), windowPosition.getWindowWidth(),
					windowPosition.getWindowHeight());
		}
	}

	private void setHideFindBoxOnMainWindowFocus() {
		this.addWindowFocusListener(new WindowAdapter() {
			@Override
			public void windowGainedFocus(WindowEvent e) {
				if (findBox != null && findBox.isVisible()) {
					findBox.setVisible(false);
				}
			}
		});
	}

	private void setShowFindAllBoxOnMainWindowFocus() {
		this.addWindowFocusListener(new WindowAdapter() {
			@Override
			public void windowGainedFocus(WindowEvent e) {
				if (findAllBox != null && findAllBox.isVisible()) {
					findAllBox.setVisible(false);
				}
			}
		});
	}

	private void setQuitOnWindowClosing() {
		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				quit();
			}
		});
	}

	private void quit() {
		try {
			windowPosition.readPositionFromWindow(this);
			configSaver.saveConfig();
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		} finally {
			try {
				this.dispose();
			} finally {
				System.exit(0);
			}
		}
	}

	private void setExitOnEscWhenEnabled(JComponent mainComponent) {
		Action escapeAction = new AbstractAction() {
			private static final long serialVersionUID = -3460391555954575248L;

			@Override
			public void actionPerformed(ActionEvent e) {
				if (luytenPrefs.isExitByEscEnabled()) {
					quit();
				}
			}
		};
		KeyStroke escapeKeyStroke = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0, false);
		mainComponent.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(escapeKeyStroke, "ESCAPE");
		mainComponent.getActionMap().put("ESCAPE", escapeAction);
	}

	public static Charset charsetForName(String encoding) {
		if (encoding == null || encoding.trim().isEmpty()) {
			return StandardCharsets.UTF_8;
		}
		try {
			return Charset.forName(encoding.trim());
		} catch (Exception e) {
			return StandardCharsets.UTF_8;
		}
	}

	public Charset getSelectedEncoding() {
		return charsetForName((String) encodingComboBox.getSelectedItem());
	}

	public void setTextEncoding(String encoding) {
		if (encoding == null || encoding.trim().isEmpty()) {
			return;
		}
		luytenPrefs.setTextEncoding(encoding);
		if (!encoding.equalsIgnoreCase((String) encodingComboBox.getSelectedItem())) {
			encodingComboBox.setSelectedItem(encoding);
		} else {
			Model selectedModel = getSelectedModel();
			if (selectedModel != null) {
				selectedModel.applyEncodingToCurrentTab(charsetForName(encoding));
			}
		}
	}

	public Model getSelectedModel() {
		Model selected = (Model) jarsTabbedPane.getSelectedComponent();
		return selected != null ? selected : defaultModel;
	}

	public JProgressBar getBar() {
		return bar;
	}

	public JLabel getLabel() {
		return label;
	}
}
