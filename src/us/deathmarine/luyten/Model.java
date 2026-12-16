/*
 * Modified by Sodinger on 2026-11-26 / 2026-11-29 / 2026-11-30 / 2026-12-03:
 * - Highlight the active tab with a conspicuous background and foreground color.
 * - Draw rounded corners for every open tab via a custom TabbedPaneUI.
 * - Remove the tab border painting to avoid a dark outline.
 * - Added a custom tab component with JAR/close icons and SCROLL_TAB_LAYOUT.
 * - Assign deterministic pastel background colors to inactive tabs for distinction.
 * - Expand class nodes with lazily loaded field/method members and navigate to their declarations.
 * - Color method icons by public/protected/private/package-private visibility.
 * - Decode text entries with the selected encoding and re-decode the current tab on encoding changes.
 * - Reuse the existing class tab when navigating from tree member nodes instead of opening a duplicate tab.
 * Modified by Sodinger on 2026-12-05:
 * - Added a centered welcome panel directly in the Code area (no tab placeholder) and made closeOpenTab tolerate non-editor tabs.
 * - Applied the Code area font to the Structure tree and kept it in sync on theme/font changes.
 * - Show the welcome panel again when the last Code tab is closed.
 * - Collapse the corresponding Structure tree node when a Code tab is closed.
 * - Removed RoundedTabbedPaneUI so FlatLaf paints Code tabs uniformly.
 * - Replaced the PNG tab close icon with FlatLaf's FlatTabbedPaneCloseIcon.
 * - deprecated structure font same as code font
 * Modified by Sodinger on 2026-12-06:
 * - Use area.structure/area.code i18n keys for Structure/Code area titles.
 * - Added refreshI18n() so area titles follow UI language changes.
 * Modified by Sodinger on 2026-12-07:
 * - Select the declaring method node in the Structure tree when a method name is double-clicked.
 * - Added getOpenedFileName() for safe JAR title updates without changing the status label.
 * Modified by Sodinger on 2026-12-16:
 * - Added a right-click "Locate" menu on Code tabs: expands, selects and scrolls to the corresponding class/file node in the Structure tree.
 * - Extracted findTreeNodePathForOpenFile() shared by tab-close collapse and tab locate, with a root-node fallback for directly opened single files.
 * - Added tab.locate i18n key (Chinese "定位" / English "Locate") in all messages*.properties bundles.
 * - Added "Close Left", "Close Right" and "Close All" items below a separator in the tab context menu.
 * - Added closeTabsToLeft()/closeTabsToRight()/closeAllTabs() helpers, removing tabs right-to-left to keep indexes stable.
 * - Added tab.closeLeft/tab.closeRight/tab.closeAll i18n keys.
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
import java.awt.event.*;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import com.formdev.flatlaf.icons.FlatTabbedPaneCloseIcon;

import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.Theme;
import org.fife.ui.rtextarea.RTextScrollPane;
import com.strobel.assembler.InputTypeLoader;
import com.strobel.assembler.metadata.FieldDefinition;
import com.strobel.assembler.metadata.Flags;
import com.strobel.assembler.metadata.ITypeLoader;
import com.strobel.assembler.metadata.JarTypeLoader;
import com.strobel.assembler.metadata.MetadataSystem;
import com.strobel.assembler.metadata.MethodDefinition;
import com.strobel.assembler.metadata.ParameterDefinition;
import com.strobel.assembler.metadata.TypeDefinition;
import com.strobel.assembler.metadata.TypeReference;
import com.strobel.core.StringUtilities;
import com.strobel.core.VerifyArgument;
import com.strobel.decompiler.DecompilationOptions;
import com.strobel.decompiler.DecompilerSettings;
import com.strobel.decompiler.PlainTextOutput;

/**
 * Jar-level model
 */
public class Model extends JSplitPane {
	private static final long serialVersionUID = 6896857630400910200L;

	private static final long MAX_JAR_FILE_SIZE_BYTES = 10_000_000_000L;
	private static final long MAX_UNPACKED_FILE_SIZE_BYTES = 10_000_000L;
	private static final Color ACTIVE_TAB_FOREGROUND = Color.BLACK;

	private static final LuytenTypeLoader typeLoader = new LuytenTypeLoader();
	public static MetadataSystem metadataSystem = new MetadataSystem(typeLoader);

	private final JTree tree;
	private final JPanel leftTreePanel;
	public JTabbedPane house;
	private final JPanel rightCodePanel;
	private File file;
	private final DecompilerSettings settings;
	private final DecompilationOptions decompilationOptions;
	private Theme theme;
	private final MainWindow mainWindow;
	private final JProgressBar bar;
	private JLabel label;
	private final Set<OpenFile> hmap = new HashSet<>();
	private Set<String> treeExpansionState;
	private boolean open = false;
	private State state;
	private String pendingTreeSelectionLink;
    private final LuytenPreferences luytenPrefs;

	public Model(MainWindow mainWindow) {
		this.mainWindow = mainWindow;
		this.bar = mainWindow.getBar();
		this.setLabel(mainWindow.getLabel());

        ConfigSaver configSaver = ConfigSaver.getLoadedInstance();
		settings = configSaver.getDecompilerSettings();
		luytenPrefs = configSaver.getLuytenPreferences();

		try {
			String themeXml = luytenPrefs.getThemeXml();
			setTheme(Theme.load(getClass().getResourceAsStream(LuytenPreferences.THEME_XML_PATH + themeXml)));
		} catch (Exception e1) {
			try {
				Luyten.showExceptionDialog("Exception!", e1);
				String themeXml = LuytenPreferences.DEFAULT_THEME_XML;
				luytenPrefs.setThemeXml(themeXml);
				setTheme(Theme.load(getClass().getResourceAsStream(LuytenPreferences.THEME_XML_PATH + themeXml)));
			} catch (Exception e2) {
				Luyten.showExceptionDialog("Exception!", e2);
			}
		}

		tree = new JTree();
		tree.setModel(new DefaultTreeModel(null));
		tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
		tree.setCellRenderer(new CellRenderer());
		TreeListener tl = new TreeListener();
		tree.addMouseListener(tl);
		tree.addTreeExpansionListener(new FurtherExpandingTreeExpansionListener());
		tree.addKeyListener(new KeyAdapter() {

			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					openSelectedTreeNode(tree.getSelectionPath());
				}
			}
		});
//		applyStructureFont(null);
		// 左侧包结构树区域
		leftTreePanel = new JPanel();
		leftTreePanel.setLayout(new BoxLayout(leftTreePanel, BoxLayout.Y_AXIS));
		leftTreePanel.setBorder(BorderFactory.createTitledBorder(I18n.getString("area.structure")));
		leftTreePanel.add(new JScrollPane(tree));

		house = new JTabbedPane();
		house.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
		house.addChangeListener(new TabChangeListener());
		house.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (SwingUtilities.isMiddleMouseButton(e)) {
					closeOpenTab(house.getSelectedIndex());
				}
			}

			@Override
			public void mousePressed(MouseEvent e) {
				if (!SwingUtilities.isRightMouseButton(e)) {
					return;
				}
				final int tabIndex = house.indexAtLocation(e.getX(), e.getY());
				if (tabIndex < 0) {
					return;
				}
				JPopupMenu popup = new JPopupMenu();
				JMenuItem locateItem = new JMenuItem(I18n.getString("tab.locate"));
				locateItem.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent event) {
						locateTabInTree(tabIndex);
					}
				});
				popup.add(locateItem);
				popup.addSeparator();
				JMenuItem closeLeftItem = new JMenuItem(I18n.getString("tab.closeLeft"));
				closeLeftItem.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent event) {
						closeTabsToLeft(tabIndex);
					}
				});
				popup.add(closeLeftItem);
				JMenuItem closeRightItem = new JMenuItem(I18n.getString("tab.closeRight"));
				closeRightItem.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent event) {
						closeTabsToRight(tabIndex);
					}
				});
				popup.add(closeRightItem);
				JMenuItem closeAllItem = new JMenuItem(I18n.getString("tab.closeAll"));
				closeAllItem.addActionListener(new ActionListener() {
					@Override
					public void actionPerformed(ActionEvent event) {
						closeAllTabs();
					}
				});
				popup.add(closeAllItem);
				popup.show(house, e.getX(), e.getY());
			}
		});

		KeyStroke sfuncF4 = KeyStroke.getKeyStroke(KeyEvent.VK_F4, Keymap.ctrlDownModifier(), false);
		mainWindow.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(sfuncF4, "CloseTab");

		mainWindow.getRootPane().getActionMap().put("CloseTab", new AbstractAction() {
			private static final long serialVersionUID = -885398399200419492L;

			@Override
			public void actionPerformed(ActionEvent e) {
				closeOpenTab(house.getSelectedIndex());
			}

		});
		
		// 右侧代码显示区域
		rightCodePanel = new JPanel(new BorderLayout());
		rightCodePanel.setBorder(BorderFactory.createTitledBorder(I18n.getString("area.code")));
//		rightCodePanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createMatteBorder(0, 0, 0, 0, Color.BLACK), "Code"));
		rightCodePanel.add(house, BorderLayout.CENTER);
		
		this.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
		this.setDividerLocation(400 % mainWindow.getWidth()); // 左侧树的宽度
		this.setLeftComponent(leftTreePanel);
		this.setRightComponent(rightCodePanel);

		decompilationOptions = new DecompilationOptions();
		decompilationOptions.setSettings(settings);
		decompilationOptions.setFullDecompilation(true);
	}

	public void showLegal(String legalStr) {
		show(I18n.getString("menu.help.legal"), legalStr);
	}

	public void show(String name, String contents) {
		OpenFile open = new OpenFile(name, "*/" + name, getTheme(), mainWindow);
		open.setContent(contents);
		hmap.add(open);
		addOrSwitchToTab(open);
	}

	public void showWelcome(JComponent welcomePanel) {
		JPanel centered = new JPanel(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.gridy = 0;
		c.anchor = GridBagConstraints.CENTER;
		centered.add(welcomePanel, c);

		rightCodePanel.removeAll();
		rightCodePanel.add(centered, BorderLayout.CENTER);
		rightCodePanel.revalidate();
		rightCodePanel.repaint();
	}

	public void refreshI18n() {
		leftTreePanel.setBorder(BorderFactory.createTitledBorder(I18n.getString("area.structure")));
		rightCodePanel.setBorder(BorderFactory.createTitledBorder(I18n.getString("area.code")));
		leftTreePanel.revalidate();
		leftTreePanel.repaint();
		rightCodePanel.revalidate();
		rightCodePanel.repaint();
	}

	private void addOrSwitchToTab(final OpenFile open) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				try {
					if (rightCodePanel.getComponentCount() == 0 || rightCodePanel.getComponent(0) != house) {
						rightCodePanel.removeAll();
						rightCodePanel.add(house, BorderLayout.CENTER);
						rightCodePanel.revalidate();
						rightCodePanel.repaint();
					}
					final String title = open.name;
					RTextScrollPane rTextScrollPane = open.scrollPane;
					int index = house.indexOfTab(title);
					if (index > -1 && house.getTabComponentAt(index) != open.scrollPane) {
						index = -1;
						for (int i = 0; i < house.getTabCount(); i++) {
							if (house.getComponentAt(i) == open.scrollPane) {
								index = i;
								break;
							}
						}
					}
					if (index < 0) {
						house.addTab(title, rTextScrollPane);
						index = house.indexOfComponent(rTextScrollPane);
						house.setSelectedIndex(index);
						Tab ct = new Tab(title, new Callable<Void>() {
							@Override
							public Void call() throws Exception {
								int index = house.indexOfTab(title);
								closeOpenTab(index);
								return null;
							}
						});
						house.setTabComponentAt(index, ct);
					} else {
						house.setSelectedIndex(index);
					}
					updateTabSelectionColors();
					open.onAddedToScreen();
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}
		});
	}

	private void showWelcomeIfNoTabs() {
		if (house.getTabCount() == 0) {
			showWelcome(MainMenuBar.createAboutItwinsPane());
		}
	}

	public void closeOpenTab(int index) {
		Component component = house.getComponentAt(index);
		if (!(component instanceof RTextScrollPane)) {
			if (index >= 0 && index < house.getTabCount()) {
				house.remove(index);
			}
			showWelcomeIfNoTabs();
			return;
		}
		RTextScrollPane co = (RTextScrollPane) component;
		RSyntaxTextArea pane = (RSyntaxTextArea) co.getViewport().getView();
		OpenFile open = null;
		for (OpenFile file : hmap) {
			if (pane.equals(file.textArea)) {
				open = file;
			}
		}
		if (open != null) {
			hmap.remove(open);
		}
		house.remove(co);
		if (open != null) {
			collapseTreeNodeForOpenFile(open);
			open.close();
		}
		showWelcomeIfNoTabs();
	}

	private void closeTabsToLeft(int tabIndex) {
		if (tabIndex < 0 || tabIndex >= house.getTabCount()) {
			return;
		}
		for (int i = tabIndex - 1; i >= 0; i--) {
			closeOpenTab(i);
		}
	}

	private void closeTabsToRight(int tabIndex) {
		if (tabIndex < 0 || tabIndex >= house.getTabCount()) {
			return;
		}
		for (int i = house.getTabCount() - 1; i > tabIndex; i--) {
			closeOpenTab(i);
		}
	}

	private void closeAllTabs() {
		for (int i = house.getTabCount() - 1; i >= 0; i--) {
			closeOpenTab(i);
		}
	}

	private void locateTabInTree(int tabIndex) {
		if (tabIndex < 0 || tabIndex >= house.getTabCount()) {
			return;
		}
		Component component = house.getComponentAt(tabIndex);
		if (!(component instanceof RTextScrollPane)) {
			return;
		}
		Component view = ((RTextScrollPane) component).getViewport().getView();
		if (!(view instanceof RSyntaxTextArea)) {
			return;
		}
		OpenFile target = null;
		for (OpenFile open : hmap) {
			if (view.equals(open.textArea)) {
				target = open;
				break;
			}
		}
		TreePath nodePath = findTreeNodePathForOpenFile(target);
		if (nodePath == null && target != null && file != null
				&& file.getPath().replace('\\', '/').equals(target.path)) {
			DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
			if (root != null) {
				nodePath = new TreePath(root.getPath());
			}
		}
		if (nodePath == null) {
			return;
		}
		house.setSelectedIndex(tabIndex);
		expandTreePath(nodePath);
		tree.setSelectionPath(nodePath);
		tree.scrollPathToVisible(nodePath);
		tree.requestFocusInWindow();
	}

	private void collapseTreeNodeForOpenFile(OpenFile open) {
		TreePath nodePath = findTreeNodePathForOpenFile(open);
		if (nodePath != null) {
			tree.collapsePath(nodePath);
		}
	}

	private TreePath findTreeNodePathForOpenFile(OpenFile open) {
		if (open == null || tree == null || tree.getModel().getRoot() == null) {
			return null;
		}
		String path = open.path;
		if (path == null || path.isEmpty()) {
			return null;
		}
		DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
		Enumeration<TreeNode> nodes = root.depthFirstEnumeration();
		while (nodes.hasMoreElements()) {
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) nodes.nextElement();
			TreeNodeUserObject userObject = getUserObject(node);
			if (userObject == null
					|| (userObject.getKind() != TreeNodeUserObject.NodeKind.CLASS
							&& userObject.getKind() != TreeNodeUserObject.NodeKind.FILE)) {
				continue;
			}
			StringBuilder nodePath = new StringBuilder();
			Object[] pathComponents = node.getPath();
			for (int i = 1; i < pathComponents.length; i++) {
				TreeNodeUserObject part = getUserObject((DefaultMutableTreeNode) pathComponents[i]);
				if (part == null) {
					continue;
				}
				if (nodePath.length() > 0) {
					nodePath.append("/");
				}
				nodePath.append(part.getOriginalName());
			}
			String fullPath = nodePath.toString();
			if (path.equals(fullPath)
					|| path.equals(StringUtilities.removeRight(fullPath, FilenameExtension.DOT_CLASS))
					|| path.equals(StringUtilities.removeRight(fullPath, FilenameExtension.DOT_JAVA))) {
				return new TreePath(node.getPath());
			}
		}
		return null;
	}

	private String getName(String path) {
		if (path == null) {
			return "";
		}
		int i = path.lastIndexOf("/");
		if (i == -1) {
			i = path.lastIndexOf("\\");
		}
		if (i != -1) {
			return path.substring(i + 1);
		}
		return path;
	}

	private class TreeListener extends MouseAdapter {
		@Override
		public void mousePressed(MouseEvent event) {
			boolean isClickCountMatches = (event.getClickCount() == 1 && luytenPrefs.isSingleClickOpenEnabled())
					|| (event.getClickCount() == 2 && !luytenPrefs.isSingleClickOpenEnabled());
			if (!isClickCountMatches) {
				return;
			}
			if (!SwingUtilities.isLeftMouseButton(event)) {
				return;
			}
			final TreePath trp = tree.getPathForLocation(event.getX(), event.getY());
			if (trp == null) {
				return;
			}
			openSelectedTreeNode(trp);
		}
	}

	private class FurtherExpandingTreeExpansionListener implements TreeExpansionListener {
		@Override
		public void treeExpanded(final TreeExpansionEvent event) {
			final TreePath treePath = event.getPath();

			final Object expandedTreePathObject = treePath.getLastPathComponent();
			if (!(expandedTreePathObject instanceof DefaultMutableTreeNode)) {
				return;
			}

			final DefaultMutableTreeNode expandedTreeNode = (DefaultMutableTreeNode) expandedTreePathObject;
			TreeNodeUserObject userObject = getUserObject(expandedTreeNode);
			if (userObject == null) {
				return;
			}
			if (userObject.getKind() == TreeNodeUserObject.NodeKind.CLASS) {
				ensureClassMembersLoaded(expandedTreeNode);
				return;
			}

			if (expandedTreeNode.getChildCount() == 1) {
				final TreeNode descendantTreeNode = expandedTreeNode.getChildAt(0);

				if (descendantTreeNode.isLeaf()) {
					return;
				}

				final TreePath nextTreePath = treePath.pathByAddingChild(descendantTreeNode);
				tree.expandPath(nextTreePath);
			}
		}

		@Override
		public void treeCollapsed(final TreeExpansionEvent event) {

		}
	}

	public void openEntryByTreePath(TreePath trp) {
		if (trp == null) {
			return;
		}
		TreeNodeUserObject lastUserObject = getUserObject((DefaultMutableTreeNode) trp.getLastPathComponent());
		if (lastUserObject != null
				&& (lastUserObject.isMemberNode()
						|| lastUserObject.getKind() == TreeNodeUserObject.NodeKind.PLACEHOLDER)) {
			return;
		}

		String name = "";
		StringBuilder path = new StringBuilder();
		try {
			bar.setVisible(true);
			if (trp.getPathCount() > 1) {
				for (int i = 1; i < trp.getPathCount(); i++) {
					DefaultMutableTreeNode node = (DefaultMutableTreeNode) trp.getPathComponent(i);
					TreeNodeUserObject userObject = (TreeNodeUserObject) node.getUserObject();
					if (i == trp.getPathCount() - 1) {
						name = userObject.getOriginalName();
					} else {
						path.append(userObject.getOriginalName()).append("/");
					}
				}
				path.append(name);

				if (file.getName().endsWith(FilenameExtension.DOT_JAR) || file.getName().endsWith(FilenameExtension.DOT_ZIP)) {
					if (state == null) {
						JarFile jfile = new JarFile(file);
						ITypeLoader jarLoader = new JarTypeLoader(jfile);

						typeLoader.getTypeLoaders().add(jarLoader);
						state = new State(file.getCanonicalPath(), file, jfile, jarLoader);
					}

					JarEntry entry = state.jarFile.getJarEntry(path.toString());
					if (entry == null) {
						throw new FileEntryNotFoundException();
					}
					if (entry.getSize() > MAX_UNPACKED_FILE_SIZE_BYTES) {
						throw new TooLargeFileException(entry.getSize());
					}
					String entryName = entry.getName();
					if (entryName.endsWith(FilenameExtension.DOT_CLASS)) {
						getLabel().setText("Extracting: " + name);
						String internalName = StringUtilities.removeRight(entryName, FilenameExtension.DOT_CLASS);
						TypeReference type = metadataSystem.lookupType(internalName);
						extractClassToTextPane(type, name, path.toString(), null);
					} else {
						getLabel().setText("Opening: " + name);
						try (InputStream in = state.jarFile.getInputStream(entry);) {
							extractSimpleFileEntryToTextPane(in, name, path.toString());
						}
					}
				}
			} else {
				name = file.getName();
				path = new StringBuilder(file.getPath().replaceAll("\\\\", "/"));
				if (file.length() > MAX_UNPACKED_FILE_SIZE_BYTES) {
					throw new TooLargeFileException(file.length());
				}
				if (name.endsWith(FilenameExtension.DOT_CLASS)) {
					getLabel().setText("Extracting: " + name);
					TypeReference type = metadataSystem.lookupType(path.toString());
					extractClassToTextPane(type, name, path.toString(), null);
				} else {
					getLabel().setText("Opening: " + name);
					try (InputStream in = Files.newInputStream(file.toPath());) {
						extractSimpleFileEntryToTextPane(in, name, path.toString());
					}
				}
			}

			getLabel().setText("Complete");
		} catch (FileEntryNotFoundException e) {
			getLabel().setText("File not found: " + name);
		} catch (FileIsBinaryException e) {
			getLabel().setText("Binary resource: " + name);
		} catch (TooLargeFileException e) {
			getLabel().setText("File is too large: " + name + " - size: " + e.getReadableFileSize());
		} catch (Exception e) {
			getLabel().setText("Cannot open: " + name);
			Luyten.showExceptionDialog("Unable to open file!", e);
		} finally {
			bar.setVisible(false);
		}
	}

	void extractClassToTextPane(TypeReference type, String tabTitle, String path, String navigationLink)
			throws Exception {
		if (tabTitle == null || tabTitle.trim().isEmpty() || path == null) {
			throw new FileEntryNotFoundException();
		}
		OpenFile sameTitledOpen = null;
		for (OpenFile nextOpen : hmap) {
			if (tabTitle.equals(nextOpen.name) && isSameType(type, nextOpen.getType())) {
				sameTitledOpen = nextOpen;
				break;
			}
		}
		if (sameTitledOpen != null && sameTitledOpen.isContentValid()) {
			sameTitledOpen.setInitialNavigationLink(navigationLink);
			addOrSwitchToTab(sameTitledOpen);
			return;
		}

		// resolve TypeDefinition
		TypeDefinition resolvedType = null;
		if (type == null || ((resolvedType = type.resolve()) == null)) {
			throw new Exception("Unable to resolve type.");
		}

		// open tab, store type information, start decompilation
		if (sameTitledOpen != null) {
			sameTitledOpen.path = path;
			sameTitledOpen.invalidateContent();
			sameTitledOpen.setDecompilerReferences(metadataSystem, settings, decompilationOptions);
			sameTitledOpen.setType(resolvedType);
			sameTitledOpen.setInitialNavigationLink(navigationLink);
			sameTitledOpen.resetScrollPosition();
			sameTitledOpen.decompile();
			addOrSwitchToTab(sameTitledOpen);
		} else {
			OpenFile open = new OpenFile(tabTitle, path, getTheme(), mainWindow);
			open.setDecompilerReferences(metadataSystem, settings, decompilationOptions);
			open.setType(resolvedType);
			open.setInitialNavigationLink(navigationLink);
			open.decompile();
			hmap.add(open);
			addOrSwitchToTab(open);
		}
	}

	private static boolean isSameType(TypeReference first, TypeReference second) {
		if (first == second) {
			return true;
		}
		if (first == null || second == null) {
			return false;
		}
		String firstName = first.getFullName();
		return firstName != null && firstName.equals(second.getFullName());
	}

	public void extractSimpleFileEntryToTextPane(InputStream inputStream, String tabTitle, String path)
			throws Exception {
		if (inputStream == null || tabTitle == null || tabTitle.trim().isEmpty() || path == null) {
			throw new FileEntryNotFoundException();
		}
		OpenFile sameTitledOpen = null;
		for (OpenFile nextOpen : hmap) {
			if (tabTitle.equals(nextOpen.name) && path.equals(nextOpen.path)) {
				sameTitledOpen = nextOpen;
				break;
			}
		}
		if (sameTitledOpen != null) {
			addOrSwitchToTab(sameTitledOpen);
			return;
		}

		// build tab content
		ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
		byte[] chunk = new byte[8192];
		int read;
		while ((read = inputStream.read(chunk)) != -1) {
			byteBuffer.write(chunk, 0, read);
		}
		byte[] rawBytes = byteBuffer.toByteArray();

		long nonprintableCharactersCount = 0;
		for (byte nextByte : rawBytes) {
			if (nextByte <= 0) {
				nonprintableCharactersCount++;
			}
		}

		// guess binary or text
		String extension = "." + tabTitle.replaceAll("^[^.]*$", "").replaceAll("[^.]*\\.", "");
		boolean isTextFile = (OpenFile.WELL_KNOWN_TEXT_FILE_EXTENSIONS.contains(extension)
				|| nonprintableCharactersCount < rawBytes.length / 5);
		if (!isTextFile) {
			throw new FileIsBinaryException();
		}

		// open tab
        OpenFile open = new OpenFile(tabTitle, path, getTheme(), mainWindow);
        open.setDecompilerReferences(metadataSystem, settings, decompilationOptions);
        open.setRawContent(rawBytes, MainWindow.charsetForName(luytenPrefs.getTextEncoding()));
        hmap.add(open);
        addOrSwitchToTab(open);
    }

	private class TabChangeListener implements ChangeListener {
		@Override
		public void stateChanged(ChangeEvent e) {
			updateTabSelectionColors();
			int selectedIndex = house.getSelectedIndex();
			if (selectedIndex < 0) {
				return;
			}
			for (OpenFile open : hmap) {
				if (house.indexOfTab(open.name) == selectedIndex) {

					if (open.getType() != null && !open.isContentValid()) {
						updateOpenClass(open);
						break;
					}

				}
			}
		}
	}

	private void updateTabSelectionColors() {
		int selectedIndex = house.getSelectedIndex();
		for (int i = 0; i < house.getTabCount(); i++) {
			Component tabComponent = house.getTabComponentAt(i);
			if (tabComponent instanceof Tab) {
				((Tab) tabComponent).setActive(i == selectedIndex);
			}
		}
	}

	public void updateOpenClasses() {
		// invalidate all open classes (update will hapen at tab change)
		for (OpenFile open : hmap) {
			if (open.getType() != null) {
				open.invalidateContent();
			}
		}
		// update the current open tab - if it is a class
		for (OpenFile open : hmap) {
			if (open.getType() != null && isTabInForeground(open)) {
				updateOpenClass(open);
				break;
			}
		}
	}

	private void updateOpenClass(final OpenFile open) {
		if (open.getType() == null) {
			return;
		}
		new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					bar.setVisible(true);
					getLabel().setText("Extracting: " + open.name);
					open.invalidateContent();
					open.decompile();
					getLabel().setText("Complete");
				} catch (Exception e) {
					getLabel().setText("Error, cannot update: " + open.name);
				} finally {
					bar.setVisible(false);
				}
			}
		}).start();
	}

	private boolean isTabInForeground(OpenFile open) {
		String title = open.name;
		int selectedIndex = house.getSelectedIndex();
		return (selectedIndex >= 0 && selectedIndex == house.indexOfTab(title));
	}

	static final class State implements AutoCloseable {
		private final String key;
		private final File file;
		final JarFile jarFile;
		final ITypeLoader typeLoader;

		private State(String key, File file, JarFile jarFile, ITypeLoader typeLoader) {
			this.key = VerifyArgument.notNull(key, "key");
			this.file = VerifyArgument.notNull(file, "file");
			this.jarFile = jarFile;
			this.typeLoader = typeLoader;
		}

		@Override
		public void close() {
			if (typeLoader != null) {
				Model.typeLoader.getTypeLoaders().remove(typeLoader);
			}
			Closer.tryClose(jarFile);
		}

		public File getFile() {
			return file;
		}

		public String getKey() {
			return key;
		}
	}

	static class Tab extends JPanel {
		private final JLabel tabTitle;
		private final JLabel closeButton = new JLabel(new FlatTabbedPaneCloseIcon());

		public Tab(String title, final Callable<Void> onCloseTabAction) {
			super(new GridBagLayout());
			this.setOpaque(false);
			this.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
			this.tabTitle = new JLabel(title);
			this.tabTitle.setIcon(new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/icons8-jar-16.png")));
			this.createTab();
			setActive(true);

			closeButton.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					try {
						if (onCloseTabAction != null) {
							onCloseTabAction.call();
						}
					} catch (Exception ex) {
						Luyten.showExceptionDialog("Exception!", ex);
					}
				}
			});
		}

		/**
		 * 设置tab激活颜色
		 * @param active
		 */
		void setActive(boolean active) {
			Color foreground = active
					? ACTIVE_TAB_FOREGROUND
					: UIManager.getColor("TabbedPane.foreground");
			setForeground(foreground != null ? foreground : Color.DARK_GRAY);
			tabTitle.setForeground(getForeground());
			closeButton.setForeground(getForeground());
			repaint();
		}

		public void createTab() {
			GridBagConstraints gbc = new GridBagConstraints();
			gbc.gridx = 0;
			gbc.gridy = 0;
			gbc.weightx = 1;
			this.add(tabTitle, gbc);
			gbc.gridx++;
			gbc.insets = new Insets(0, 5, 0, 0);
			gbc.anchor = GridBagConstraints.EAST;
			this.add(closeButton, gbc);
		}
	}

	private class CloseTab extends MouseAdapter {
		String title;

		public CloseTab(String title) {
			this.title = title;
		}

		@Override
		public void mouseClicked(MouseEvent e) {
			int index = house.indexOfTab(title);
			closeOpenTab(index);
		}
	}

	public DefaultMutableTreeNode loadNodesByNames(DefaultMutableTreeNode node, List<String> originalNames) {
		List<TreeNodeUserObject> args = new ArrayList<>();
		for (String originalName : originalNames) {
			args.add(createEntryUserObject(originalName));
		}
		return loadNodesByUserObj(node, args);
	}

	public DefaultMutableTreeNode loadNodesByUserObj(DefaultMutableTreeNode node, List<TreeNodeUserObject> args) {
		if (!args.isEmpty()) {
			TreeNodeUserObject name = args.remove(0);
			DefaultMutableTreeNode nod = getChild(node, name);
			if (nod == null) {
				nod = new DefaultMutableTreeNode(name);
				addClassPlaceholder(nod);
			}
			node.add(loadNodesByUserObj(nod, args));
		}
		return node;
	}

	public DefaultMutableTreeNode getChild(DefaultMutableTreeNode node, TreeNodeUserObject name) {
		Enumeration<TreeNode> entry = node.children();
		while (entry.hasMoreElements()) {
			DefaultMutableTreeNode nods = (DefaultMutableTreeNode) entry.nextElement();
			TreeNodeUserObject childUserObject = getUserObject(nods);
			if (childUserObject != null && childUserObject.getKey().equals(name.getKey())) {
				return nods;
			}
		}
		return null;
	}

	private static TreeNodeUserObject getUserObject(DefaultMutableTreeNode node) {
		if (node == null) {
			return null;
		}
		Object userObject = node.getUserObject();
		return userObject instanceof TreeNodeUserObject ? (TreeNodeUserObject) userObject : null;
	}

	private static TreeNodeUserObject createEntryUserObject(String entry) {
		TreeNodeUserObject userObject = new TreeNodeUserObject(entry);
		if (entry.toLowerCase(Locale.ROOT).endsWith(FilenameExtension.DOT_CLASS)) {
			userObject.setKind(TreeNodeUserObject.NodeKind.CLASS);
		}
		return userObject;
	}

	private static void addClassPlaceholder(DefaultMutableTreeNode node) {
		TreeNodeUserObject userObject = getUserObject(node);
		if (userObject != null && userObject.getKind() == TreeNodeUserObject.NodeKind.CLASS
				&& !userObject.isMembersLoaded() && node.getChildCount() == 0) {
			node.add(new DefaultMutableTreeNode(
					new TreeNodeUserObject("Loading...", "Loading...", TreeNodeUserObject.NodeKind.PLACEHOLDER)));
		}
	}

	private void openSelectedTreeNode(TreePath trp) {
		if (trp == null) {
			return;
		}
		Object lastPathComponent = trp.getLastPathComponent();
		if (!(lastPathComponent instanceof DefaultMutableTreeNode)) {
			return;
		}
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) lastPathComponent;
		TreeNodeUserObject userObject = getUserObject(node);
		if (userObject == null) {
			return;
		}

		if (userObject.isMemberNode()) {
			if (userObject.getNavigationLink() != null) {
				navigateTo(userObject.getNavigationLink());
			}
			return;
		}
		if (userObject.getKind() == TreeNodeUserObject.NodeKind.PLACEHOLDER) {
			return;
		}
		if (userObject.getKind() == TreeNodeUserObject.NodeKind.CLASS
				|| userObject.getKind() == TreeNodeUserObject.NodeKind.FILE
				|| node.isLeaf()) {
			new Thread() {
				public void run() {
					openEntryByTreePath(trp);
				}
			}.start();
		}
	}

	private void ensureClassMembersLoaded(final DefaultMutableTreeNode classNode) {
		TreeNodeUserObject userObject = getUserObject(classNode);
		if (userObject == null || userObject.getKind() != TreeNodeUserObject.NodeKind.CLASS
				|| userObject.isMembersLoaded()) {
			return;
		}
		userObject.setMembersLoaded(true);

		final String internalName = getInternalNameForClassNode(classNode);
		new Thread(new Runnable() {
			@Override
			public void run() {
				final List<TreeNodeUserObject> members = loadClassMembers(internalName);
				SwingUtilities.invokeLater(new Runnable() {
					@Override
					public void run() {
						classNode.removeAllChildren();
						for (TreeNodeUserObject member : members) {
							classNode.add(new DefaultMutableTreeNode(member));
						}
						DefaultTreeModel model = (DefaultTreeModel) tree.getModel();
						model.reload(classNode);
						if (pendingTreeSelectionLink != null) {
							String pendingLink = pendingTreeSelectionLink;
							pendingTreeSelectionLink = null;
							selectMethodInTreeOnEdt(pendingLink);
						}
					}
				});
			}
		}).start();
	}

	private String getInternalNameForClassNode(DefaultMutableTreeNode classNode) {
		TreePath path = new TreePath(classNode.getPath());
		if (path.getPathCount() == 1) {
			return file == null ? null : file.getPath().replace('\\', '/');
		}

		StringBuilder internalName = new StringBuilder();
		for (int i = 1; i < path.getPathCount(); i++) {
			TreeNodeUserObject userObject = getUserObject((DefaultMutableTreeNode) path.getPathComponent(i));
			if (userObject == null) {
				continue;
			}
			String part = userObject.getOriginalName();
			if (i == path.getPathCount() - 1 && (part.endsWith(FilenameExtension.DOT_CLASS) || part.endsWith(FilenameExtension.DOT_JAVA))) {
				part = part.substring(0, part.lastIndexOf('.'));
			}
			if (!part.isEmpty()) {
				internalName.append(part).append('/');
			}
		}
		return StringUtilities.removeRight(internalName.toString(), "/");
	}

	public void selectMethodInTree(final String uniqueStr) {
		if (uniqueStr == null || !uniqueStr.startsWith("method|")) {
			return;
		}
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				selectMethodInTreeOnEdt(uniqueStr);
			}
		});
	}

	private void selectMethodInTreeOnEdt(String uniqueStr) {
		DefaultMutableTreeNode classNode = findClassNodeForMethodLink(uniqueStr);
		if (classNode == null) {
			return;
		}
		TreePath memberPath = findMethodNodePath(classNode, uniqueStr);
		if (memberPath != null) {
			expandTreePath(memberPath);
			tree.setSelectionPath(memberPath);
			tree.scrollPathToVisible(memberPath);
			return;
		}
		TreeNodeUserObject classObject = getUserObject(classNode);
		if (classObject != null && !classObject.isMembersLoaded()) {
			pendingTreeSelectionLink = uniqueStr;
			expandTreePath(new TreePath(classNode.getPath()));
			ensureClassMembersLoaded(classNode);
		}
	}

	private DefaultMutableTreeNode findClassNodeForMethodLink(String uniqueStr) {
		String[] linkParts = uniqueStr.split("\\|", -1);
		if (linkParts.length < 4) {
			return null;
		}
		String internalName = linkParts[2].replace('.', '/');
		String outerName = linkParts[1];
		DefaultMutableTreeNode root = (DefaultMutableTreeNode) tree.getModel().getRoot();
		if (root == null) {
			return null;
		}
		Enumeration<TreeNode> nodes = root.depthFirstEnumeration();
		DefaultMutableTreeNode fallback = null;
		while (nodes.hasMoreElements()) {
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) nodes.nextElement();
			TreeNodeUserObject userObject = getUserObject(node);
			if (userObject == null || userObject.getKind() != TreeNodeUserObject.NodeKind.CLASS) {
				continue;
			}
			String nodeInternalName = getInternalNameForClassNode(node);
			if (internalName.equals(nodeInternalName)) {
				return node;
			}
			if (fallback == null && outerName.equals(nodeInternalName)) {
				fallback = node;
			}
		}
		return fallback;
	}

	private TreePath findMethodNodePath(DefaultMutableTreeNode classNode, String uniqueStr) {
		Enumeration<TreeNode> nodes = classNode.depthFirstEnumeration();
		while (nodes.hasMoreElements()) {
			DefaultMutableTreeNode node = (DefaultMutableTreeNode) nodes.nextElement();
			TreeNodeUserObject userObject = getUserObject(node);
			if (userObject != null && userObject.getKind() == TreeNodeUserObject.NodeKind.METHOD
					&& uniqueStr.equals(userObject.getNavigationLink())) {
				return new TreePath(node.getPath());
			}
		}
		return null;
	}

	private void expandTreePath(TreePath path) {
		if (path == null) {
			return;
		}
		Object[] nodes = path.getPath();
		for (int i = 0; i < nodes.length; i++) {
			Object[] prefixNodes = new Object[i + 1];
			System.arraycopy(nodes, 0, prefixNodes, 0, i + 1);
			tree.expandPath(new TreePath(prefixNodes));
		}
	}

	private List<TreeNodeUserObject> loadClassMembers(String internalName) {
		List<TreeNodeUserObject> members = new ArrayList<>();
		if (internalName == null || internalName.isEmpty()) {
			return members;
		}
		try {
			TypeReference type = metadataSystem.lookupType(internalName);
			if (type == null) {
				return members;
			}
			TypeDefinition typeDef = type.resolve();
			if (typeDef == null) {
				return members;
			}
			String pathAndTypeStr = DecompilerLinkProvider.getPathAndTypeStr(typeDef, metadataSystem);
			if (pathAndTypeStr == null) {
				return members;
			}
			boolean showSynthetic = settings.getShowSyntheticMembers();

			for (FieldDefinition field : typeDef.getDeclaredFields()) {
				if (field.isSynthetic() && !showSynthetic || field.getName() == null) {
					continue;
				}
				String link = "field|" + pathAndTypeStr + "|" + field.getName();
				String display = field.getName() + " : " + safeTypeDescription(field.getFieldType());
				TreeNodeUserObject member = new TreeNodeUserObject(field.getName(), display,
						TreeNodeUserObject.NodeKind.FIELD, link);
				member.setStaticMember(field.isStatic());
				members.add(member);
			}

			for (MethodDefinition method : typeDef.getDeclaredMethods()) {
				if (method.isSynthetic() && !showSynthetic || method.getName() == null) {
					continue;
				}
				String signature = method.getErasedSignature();
				String link = "method|" + pathAndTypeStr + "|" + method.getName() + "|" + signature;
				String display = method.getName() + "(" + formatParameters(method) + ") : "
						+ safeTypeDescription(method.getReturnType());
				TreeNodeUserObject member = new TreeNodeUserObject(method.getName() + "()" + signature, display,
						TreeNodeUserObject.NodeKind.METHOD, link);
				member.setStaticMember(method.isStatic());
				member.setVisibility(getVisibility(method.getModifiers()));
				members.add(member);
			}
		} catch (Exception e) {
			getLabel().setText("Cannot load members: " + internalName);
		}
		return members;
	}

	private static String formatParameters(MethodDefinition method) {
		List<ParameterDefinition> parameters = method.getParameters();
		StringBuilder sb = new StringBuilder();
		if (parameters != null) {
			for (int i = 0; i < parameters.size(); i++) {
				if (i > 0) {
					sb.append(", ");
				}
				String parameterType = safeTypeDescription(parameters.get(i).getParameterType());
				boolean isLastVarArg = method.isVarArgs() && i == parameters.size() - 1;
				if (isLastVarArg && parameterType.endsWith("[]")) {
					parameterType = parameterType.substring(0, parameterType.length() - 2);
				}
				sb.append(parameterType);
				if (isLastVarArg) {
					sb.append("...");
				}
			}
		}
		return sb.toString();
	}

	private static TreeNodeUserObject.Visibility getVisibility(int modifiers) {
		if ((modifiers & Flags.PUBLIC) != 0) {
			return TreeNodeUserObject.Visibility.PUBLIC;
		}
		if ((modifiers & Flags.PROTECTED) != 0) {
			return TreeNodeUserObject.Visibility.PROTECTED;
		}
		if ((modifiers & Flags.PRIVATE) != 0) {
			return TreeNodeUserObject.Visibility.PRIVATE;
		}
		return TreeNodeUserObject.Visibility.PACKAGE_PRIVATE;
	}

	private static String safeTypeDescription(TypeReference type) {
		return type == null ? "" : type.getSimpleDescription();
	}

	public void loadFile(File file) {
		if (open) {
			closeFile();
		}
		this.file = file;

		RecentFiles.add(file.getAbsolutePath());
		mainWindow.mainMenuBar.updateRecentFiles();
		loadTree();
	}

	public void updateTree() {
		TreeUtil treeUtil = new TreeUtil(tree);
		treeExpansionState = treeUtil.getExpansionState();
		loadTree();
	}

	public void loadTree() {
		new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					if (file == null) {
						return;
					}
					tree.setModel(new DefaultTreeModel(null));

					if (file.length() > MAX_JAR_FILE_SIZE_BYTES) {
						throw new TooLargeFileException(file.length());
					}
					if (file.getName().endsWith(FilenameExtension.DOT_ZIP) || file.getName().endsWith(FilenameExtension.DOT_JAR)) {
						JarFile jfile;
						jfile = new JarFile(file);
						getLabel().setText("Loading: " + jfile.getName());
						bar.setVisible(true);

						if (state == null) {
							ITypeLoader jarLoader = new JarTypeLoader(jfile);
							typeLoader.getTypeLoaders().add(jarLoader);
							state = new State(file.getCanonicalPath(), file, jfile, jarLoader);
						}

						JarEntryFilter jarEntryFilter = new JarEntryFilter(jfile);
						List<String> mass = null;
						if (luytenPrefs.isFilterOutInnerClassEntries()) {
							mass = jarEntryFilter.getEntriesWithoutInnerClasses();
						} else {
							mass = jarEntryFilter.getAllEntriesFromJar();
						}
						buildTreeFromMass(mass);

						open = true;
						getLabel().setText("Complete");
					} else {
						TreeNodeUserObject topNodeUserObject = createEntryUserObject(getName(file.getName()));
						final DefaultMutableTreeNode top = new DefaultMutableTreeNode(topNodeUserObject);
						addClassPlaceholder(top);
						tree.setModel(new DefaultTreeModel(top));
						settings.setTypeLoader(new InputTypeLoader());
						open = true;
						getLabel().setText("Complete");

						// open it automatically
						new Thread() {
							public void run() {
								TreePath trp = new TreePath(top.getPath());
								openEntryByTreePath(trp);
							};
						}.start();
					}

					if (treeExpansionState != null) {
						try {
							TreeUtil treeUtil = new TreeUtil(tree);
							treeUtil.restoreExpanstionState(treeExpansionState);
						} catch (Exception e) {
							Luyten.showExceptionDialog("Exception!", e);
						}
					}
				} catch (TooLargeFileException e) {
					getLabel().setText("File is too large: " + file.getName() + " - size: " + e.getReadableFileSize());
					closeFile();
				} catch (Exception e1) {
					Luyten.showExceptionDialog("Cannot open " + file.getName() + "!", e1);
					getLabel().setText("Cannot open: " + file.getName());
					closeFile();
				} finally {
					mainWindow.onFileLoadEnded(file, open);
					bar.setVisible(false);
				}
			}

		}).start();
	}

	private void buildTreeFromMass(List<String> mass) {
		if (luytenPrefs.isPackageExplorerStyle()) {
			buildFlatTreeFromMass(mass);
		} else {
			buildDirectoryTreeFromMass(mass);
		}
	}

	private void buildDirectoryTreeFromMass(List<String> mass) {
		TreeNodeUserObject topNodeUserObject = new TreeNodeUserObject(getName(file.getName()),
				getName(file.getName()), TreeNodeUserObject.NodeKind.ROOT);
		DefaultMutableTreeNode top = new DefaultMutableTreeNode(topNodeUserObject);
		List<String> sort = new ArrayList<>();
		Collections.sort(mass, String.CASE_INSENSITIVE_ORDER);
		for (String m : mass) {
			if (m.contains("META-INF") && !sort.contains(m)) {
				sort.add(m);
			}
		}
		Set<String> set = new HashSet<>();
		for (String m : mass) {
			if (m.contains("/")) {
				set.add(m.substring(0, m.lastIndexOf("/") + 1));
			}
		}
		List<String> packs = Arrays.asList(set.toArray(new String[] {}));
		Collections.sort(packs, String.CASE_INSENSITIVE_ORDER);
		Collections.sort(packs, new Comparator<String>() {
			public int compare(String o1, String o2) {
				return o2.split("/").length - o1.split("/").length;
			}
		});
		for (String pack : packs) {
			for (String m : mass) {
				if (!m.contains("META-INF") && m.contains(pack) && !m.replace(pack, "").contains("/")) {
					sort.add(m);
				}
			}
		}
		for (String m : mass) {
			if (!m.contains("META-INF") && !m.contains("/") && !sort.contains(m)) {
				sort.add(m);
			}
		}
		for (String pack : sort) {
			LinkedList<String> list = new LinkedList<String>(Arrays.asList(pack.split("/")));
			loadNodesByNames(top, list);
		}
		tree.setModel(new DefaultTreeModel(top));
	}

	private void buildFlatTreeFromMass(List<String> mass) {
		TreeNodeUserObject topNodeUserObject = new TreeNodeUserObject(getName(file.getName()),
				getName(file.getName()), TreeNodeUserObject.NodeKind.ROOT);
		DefaultMutableTreeNode top = new DefaultMutableTreeNode(topNodeUserObject);

		TreeMap<String, TreeSet<String>> packages = new TreeMap<>();
		HashSet<String> classContainingPackageRoots = new HashSet<>();

		Comparator<String> sortByFileExtensionsComparator = new Comparator<String>() {
			// (assertion: mass does not contain null elements)
			@Override
			public int compare(String o1, String o2) {
				int comp = o1.replaceAll("[^.]*\\.", "").compareTo(o2.replaceAll("[^.]*\\.", ""));
				if (comp != 0) {
					return comp;
				}
				return o1.compareTo(o2);
			}
		};

		for (String entry : mass) {
			String packagePath = "";
			String packageRoot = "";
			if (entry.contains("/")) {
				packagePath = entry.replaceAll("/[^/]*$", "");
				packageRoot = entry.replaceAll("/.*$", "");
			}
			String packageEntry = entry.replace(packagePath + "/", "");
			if (!packages.containsKey(packagePath)) {
				packages.put(packagePath, new TreeSet<String>(sortByFileExtensionsComparator));
			}
			packages.get(packagePath).add(packageEntry);
			if (!entry.startsWith("META-INF") && !packageRoot.trim().isEmpty()
					&& entry.matches(".*\\.(class|java|prop|properties)$")) {
				classContainingPackageRoots.add(packageRoot);
			}
		}

		// META-INF comes first -> not flat
		for (String packagePath : packages.keySet()) {
			if (packagePath.startsWith("META-INF")) {
				List<String> packagePathElements = Arrays.asList(packagePath.split("/"));
				for (String entry : packages.get(packagePath)) {
					ArrayList<String> list = new ArrayList<>(packagePathElements);
					list.add(entry);
					loadNodesByNames(top, list);
				}
			}
		}

		// real packages: path starts with a classContainingPackageRoot -> flat
		for (String packagePath : packages.keySet()) {
			String packageRoot = packagePath.replaceAll("/.*$", "");
			if (classContainingPackageRoots.contains(packageRoot)) {
				for (String entry : packages.get(packagePath)) {
					ArrayList<TreeNodeUserObject> list = new ArrayList<>();
					list.add(new TreeNodeUserObject(packagePath, packagePath.replace("/", "."),
							TreeNodeUserObject.NodeKind.PACKAGE));
					list.add(createEntryUserObject(entry));
					loadNodesByUserObj(top, list);
				}
			}
		}

		// the rest, not real packages but directories -> not flat
		for (String packagePath : packages.keySet()) {
			String packageRoot = packagePath.replaceAll("/.*$", "");
			if (!classContainingPackageRoots.contains(packageRoot) && !packagePath.startsWith("META-INF")
					&& !packagePath.isEmpty()) {
				List<String> packagePathElements = Arrays.asList(packagePath.split("/"));
				for (String entry : packages.get(packagePath)) {
					ArrayList<String> list = new ArrayList<>(packagePathElements);
					list.add(entry);
					loadNodesByNames(top, list);
				}
			}
		}

		// the default package -> not flat
		String packagePath = "";
		if (packages.containsKey(packagePath)) {
			for (String entry : packages.get(packagePath)) {
				ArrayList<String> list = new ArrayList<>();
				list.add(entry);
				loadNodesByNames(top, list);
			}
		}
		tree.setModel(new DefaultTreeModel(top));
	}

	public void closeFile() {
		for (OpenFile co : hmap) {
			int pos = house.indexOfTab(co.name);
			if (pos >= 0) {
				house.remove(pos);
			}
			co.close();
		}
		showWelcomeIfNoTabs();

		final State oldState = state;
		Model.this.state = null;
		if (oldState != null) {
			Closer.tryClose(oldState);
		}

		hmap.clear();
		tree.setModel(new DefaultTreeModel(null));
		metadataSystem = new MetadataSystem(typeLoader);
		file = null;
		treeExpansionState = null;
		open = false;
		mainWindow.onFileLoadEnded(file, open);
	}

	public void changeTheme(String xml) {
		InputStream in = getClass().getResourceAsStream(LuytenPreferences.THEME_XML_PATH + xml);
		try {
			if (in != null) {
				setTheme(Theme.load(in));
				for (OpenFile f : hmap) {
					getTheme().apply(f.textArea);
				}
//				applyStructureFont(null);
			}
		} catch (Exception e1) {
			Luyten.showExceptionDialog("Exception!", e1);
		}
	}

	public File getOpenedFile() {
		File openedFile = null;
		if (file != null && open) {
			openedFile = file;
		}
		if (openedFile == null) {
			getLabel().setText("No open file");
		}
		return openedFile;
	}

	public String getOpenedFileName() {
		return file != null && open ? file.getName() : null;
	}

	public String getCurrentTabTitle() {
		String tabTitle = null;
		try {
			int pos = house.getSelectedIndex();
			if (pos >= 0) {
				tabTitle = house.getTitleAt(pos);
			}
		} catch (Exception e1) {
			Luyten.showExceptionDialog("Exception!", e1);
		}
		if (tabTitle == null) {
			getLabel().setText("No open tab");
		}
		return tabTitle;
	}

	public RSyntaxTextArea getCurrentTextArea() {
		RSyntaxTextArea currentTextArea = null;
		try {
			int pos = house.getSelectedIndex();
			if (pos >= 0) {
				RTextScrollPane co = (RTextScrollPane) house.getComponentAt(pos);
				currentTextArea = (RSyntaxTextArea) co.getViewport().getView();
			}
		} catch (Exception e1) {
			Luyten.showExceptionDialog("Exception!", e1);
		}
		if (currentTextArea == null) {
			getLabel().setText("No open tab");
		}
		return currentTextArea;
	}

	public void applyEncodingToCurrentTab(Charset charset) {
		Charset encoding = charset == null ? MainWindow.charsetForName(null) : charset;
		int pos = house.getSelectedIndex();
		if (pos < 0) {
			return;
		}
		try {
			RTextScrollPane co = (RTextScrollPane) house.getComponentAt(pos);
			RSyntaxTextArea pane = (RSyntaxTextArea) co.getViewport().getView();
			for (OpenFile open : hmap) {
				if (open.textArea == pane) {
					if (open.hasRawContent()) {
						String decoded = open.applyEncoding(encoding);
						if (decoded != null) {
							pane.setText(decoded);
							pane.revalidate();
							pane.repaint();
						}
						getLabel().setText("Encoding: " + encoding.name());
					} else {
						getLabel().setText("Encoding: " + encoding.name() + " (decompiled tab)");
					}
					return;
				}
			}
		} catch (Exception e) {
			Luyten.showExceptionDialog("Unable to change encoding!", e);
		}
	}

	public void startWarmUpThread() {
		new Thread() {
			public void run() {
				try {
					Thread.sleep(500);
					String internalName = FindBox.class.getName();
					TypeReference type = metadataSystem.lookupType(internalName);
					TypeDefinition resolvedType = null;
					if ((type == null) || ((resolvedType = type.resolve()) == null)) {
						return;
					}
					StringWriter stringwriter = new StringWriter();
					PlainTextOutput plainTextOutput = new PlainTextOutput(stringwriter);
					plainTextOutput
							.setUnicodeOutputEnabled(decompilationOptions.getSettings().isUnicodeOutputEnabled());
					settings.getLanguage().decompileType(resolvedType, plainTextOutput, decompilationOptions);
					String decompiledSource = stringwriter.toString();
					OpenFile open = new OpenFile(internalName, "*/" + internalName, getTheme(), mainWindow);
					open.setContent(decompiledSource);
					JTabbedPane pane = new JTabbedPane();
					pane.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
					pane.addTab("title", open.scrollPane);
					pane.setSelectedIndex(pane.indexOfTab("title"));
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}
		}.start();
	}

	public void navigateTo(final String uniqueStr) {
		new Thread(new Runnable() {
			@Override
			public void run() {
				if (uniqueStr == null)
					return;
				String[] linkParts = uniqueStr.split("\\|");
				if (linkParts.length <= 1)
					return;
				String destinationTypeStr = linkParts[1];
				try {
					bar.setVisible(true);
					getLabel().setText("Navigating: " + destinationTypeStr.replaceAll("/", "."));

					TypeReference type = metadataSystem.lookupType(destinationTypeStr);
					if (type == null)
						throw new RuntimeException("Cannot lookup type: " + destinationTypeStr);
					TypeDefinition typeDef = type.resolve();
					if (typeDef == null)
						throw new RuntimeException("Cannot resolve type: " + destinationTypeStr);

					String tabTitle = typeDef.getName() + FilenameExtension.DOT_CLASS;
					extractClassToTextPane(typeDef, tabTitle, destinationTypeStr, uniqueStr);

					getLabel().setText("Complete");
				} catch (Exception e) {
					getLabel().setText("Cannot navigate: " + destinationTypeStr.replace("/", "."));
					Luyten.showExceptionDialog("Cannot Navigate!", e);
				} finally {
					bar.setVisible(false);
				}
			}
		}).start();
	}

	public JLabel getLabel() {
		return label;
	}

	public void setLabel(JLabel label) {
		this.label = label;
	}

	public State getState() {
		return state;
	}

	/**
	 * set structure font  same to code font
	 * @deprecated
	 * @param codeFont font
	 */
	@Deprecated
    public void applyStructureFont(Font codeFont) {
		/*
		if (tree == null) {
			return;
		}
		Font font = codeFont;
		if (font == null) {
			Font baseFont = theme != null && theme.baseFont != null
					? theme.baseFont
					: new RSyntaxTextArea().getFont();
			font = FontUtil.createFont(baseFont.getName(), baseFont.getStyle(), luytenPrefs.getFont_size());
		}
		tree.setFont(font);
		TreeCellRenderer renderer = tree.getCellRenderer();
		if (renderer instanceof JComponent) {
			((JComponent) renderer).setFont(font);
		}
		*/
	}

	public Theme getTheme() {
		return theme;
	}

	public void setTheme(Theme theme) {
		this.theme = theme;
	}

}
