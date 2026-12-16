/*
 * Modified by Sodinger on 2026-12-06:
 * - Build the layout on contentPane so the dialog is not blank under FlatLaf.
 * Modified by Sodinger on 2026-12-16:
 * - Rebuild the dialog with BorderLayout/GridLayout and attach it to the main window.
 *
 * Modified by Sodinger on 2026-11-26:
 * - Made UI fields and constructor parameters final.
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

import com.strobel.assembler.metadata.TypeDefinition;
import com.strobel.assembler.metadata.TypeReference;
import com.strobel.core.StringUtilities;
import com.strobel.decompiler.DecompilationOptions;
import com.strobel.decompiler.DecompilerSettings;
import com.strobel.decompiler.PlainTextOutput;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.util.Collections;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

import javax.swing.*;

/**
 * 
 * this is the Find All Dialog
 * <p>
 * Change with 1.1
 * Adjust the find all box width
 * </p>
 * 
 * @author clevertension
 * @version 1.1
 */
public class FindAllBox extends JDialog {
	private static final long serialVersionUID = -4125409760166690462L;
	private static final int MIN_WIDTH = 640;
	private boolean searching;

	private final JButton findButton;
	private final JTextField textField;
	private final JCheckBox mcase;
	private final JCheckBox regex;
	private final JCheckBox wholew;
	private final JCheckBox classname;
    private final JProgressBar progressBar;
	boolean locked;

	private final JLabel statusLabel = new JLabel("");

	private final DefaultListModel<String> classesList = new DefaultListModel<String>();

	private Thread tmp_thread;

	private final MainWindow mainWindow;

	public FindAllBox(final MainWindow mainWindow) {
		super(mainWindow, "Find All", false);
		this.setDefaultCloseOperation(HIDE_ON_CLOSE);
		this.setHideOnEscapeButton();

		progressBar = new JProgressBar(0, 100);
		this.mainWindow = mainWindow;

		JLabel label = new JLabel("Find What:");
		textField = new JTextField();
		findButton = new JButton("Find");
		findButton.addActionListener(new FindButton());

		mcase = new JCheckBox("Match Case");
		regex = new JCheckBox("Regex");
		wholew = new JCheckBox("Whole Words");
		classname = new JCheckBox("Classnames");

		this.getRootPane().setDefaultButton(findButton);

        JList<String> list = new JList<>(classesList);
		list.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
		list.setLayoutOrientation(JList.VERTICAL_WRAP);
		list.setVisibleRowCount(-1);
		list.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent evt) {
				@SuppressWarnings("unchecked")
				JList<String> list = (JList<String>) evt.getSource();
				if (evt.getClickCount() == 2) {
					int index = list.locationToIndex(evt.getPoint());
					String entryName = (String) list.getModel().getElementAt(index);
					String[] array = entryName.split("/");
					if (entryName.toLowerCase().endsWith(FilenameExtension.DOT_CLASS)) {
						String internalName = StringUtilities.removeRight(entryName, FilenameExtension.DOT_CLASS);
						TypeReference type = Model.metadataSystem.lookupType(internalName);
						try {
							mainWindow.getSelectedModel().extractClassToTextPane(type, array[array.length - 1], entryName,
									null);
						} catch (Exception e) {
							Luyten.showExceptionDialog("Exception!", e);
						}

					} else {
						try {
							JarFile jfile = new JarFile(mainWindow.getSelectedModel().getOpenedFile());
							mainWindow.getSelectedModel().extractSimpleFileEntryToTextPane(
									jfile.getInputStream(jfile.getEntry(entryName)), array[array.length - 1],
									entryName);
							jfile.close();
						} catch (IOException e) {
							e.printStackTrace();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}

				}
			}
		});
		list.setLayoutOrientation(JList.VERTICAL);
		JScrollPane listScroller = new JScrollPane(list, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
				JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);

		JPanel optionPanel = new JPanel(new GridLayout(0, 4, 8, 4));
		optionPanel.add(mcase);
		optionPanel.add(wholew);
		optionPanel.add(regex);
		optionPanel.add(classname);

		JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
		inputPanel.add(label, BorderLayout.WEST);
		inputPanel.add(textField, BorderLayout.CENTER);
		inputPanel.add(findButton, BorderLayout.EAST);

		JPanel topPanel = new JPanel(new BorderLayout(0, 8));
		topPanel.add(inputPanel, BorderLayout.NORTH);
		topPanel.add(optionPanel, BorderLayout.CENTER);

		JPanel bottomPanel = new JPanel(new BorderLayout(0, 4));
		bottomPanel.add(statusLabel, BorderLayout.NORTH);
		bottomPanel.add(progressBar, BorderLayout.SOUTH);

		JPanel contentPanel = new JPanel(new BorderLayout(8, 8));
		contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		contentPanel.add(topPanel, BorderLayout.NORTH);
		contentPanel.add(listScroller, BorderLayout.CENTER);
		contentPanel.add(bottomPanel, BorderLayout.SOUTH);
		setContentPane(contentPanel);

		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		int width = (int) (screenSize.width * 0.35);
		if (width < MIN_WIDTH) {
			width = MIN_WIDTH;
		}
		final Dimension size = new Dimension(width, 500);
		this.setSize(size);
		this.setResizable(false);
		this.setLocationRelativeTo(mainWindow);
		this.adjustWindowPositionBySavedState();
		this.setSaveWindowPositionOnClosing();

		this.setName("Find All");
		this.setTitle("Find All");
	}

	private class FindButton extends AbstractAction {
		private static final long serialVersionUID = 75954129199541874L;

		@Override
		public void actionPerformed(ActionEvent event) {
			tmp_thread = new Thread() {
				public void run() {
					if (findButton.getText().equals("Stop")) {
						if (tmp_thread != null)     {
							tmp_thread.interrupt();
							}
						setStatus("Stopped.");
						findButton.setText("Find");
						locked = false;
					} else {
						findButton.setText("Stop");
						classesList.clear();
						ConfigSaver configSaver = ConfigSaver.getLoadedInstance();
						DecompilerSettings settings = configSaver.getDecompilerSettings();
						File inFile = mainWindow.getSelectedModel().getOpenedFile();
						boolean filter = ConfigSaver.getLoadedInstance().getLuytenPreferences()
								.isFilterOutInnerClassEntries();
						try {
							JarFile jfile = new JarFile(inFile);
							Enumeration<JarEntry> entLength = jfile.entries();
							initProgressBar(Collections.list(entLength).size());
							Enumeration<JarEntry> ent = jfile.entries();
							while (ent.hasMoreElements() && findButton.getText().equals("Stop")) {
								JarEntry entry = ent.nextElement();
								String name = entry.getName();
								setStatus(name);
								if (filter && name.contains("$"))
									continue;
								if(locked || classname.isSelected()){
									locked = true;
									if(search(entry.getName()))
										addClassName(entry.getName());
								}else{
									if (entry.getName().endsWith(FilenameExtension.DOT_CLASS)) {
										synchronized (settings) {
											String internalName = StringUtilities.removeRight(entry.getName(), FilenameExtension.DOT_CLASS);
											TypeReference type = Model.metadataSystem.lookupType(internalName);
											TypeDefinition resolvedType = null;
											if (type == null || ((resolvedType = type.resolve()) == null)) {
												throw new Exception("Unable to resolve type.");
											}
											StringWriter stringwriter = new StringWriter();
											DecompilationOptions decompilationOptions;
											decompilationOptions = new DecompilationOptions();
											decompilationOptions.setSettings(settings);
											decompilationOptions.setFullDecompilation(true);
											PlainTextOutput plainTextOutput = new PlainTextOutput(stringwriter);
											plainTextOutput.setUnicodeOutputEnabled(
													decompilationOptions.getSettings().isUnicodeOutputEnabled());
											settings.getLanguage().decompileType(resolvedType, plainTextOutput,
													decompilationOptions);
											if (search(stringwriter.toString()))
												addClassName(entry.getName());
										}
									} else {

										StringBuilder sb = new StringBuilder();
										long nonprintableCharactersCount = 0;
										try (InputStreamReader inputStreamReader = new InputStreamReader(
												jfile.getInputStream(entry));
												BufferedReader reader = new BufferedReader(inputStreamReader);) {
											String line;
											while ((line = reader.readLine()) != null) {
												sb.append(line).append("\n");

												for (byte nextByte : line.getBytes()) {
													if (nextByte <= 0) {
														nonprintableCharactersCount++;
													}
												}

											}
										}
										if (nonprintableCharactersCount < 5 && search(sb.toString()))
											addClassName(entry.getName());
									}
								}
							}
							setSearching(false);
							if (findButton.getText().equals("Stop")) {
								setStatus("Done.");
								findButton.setText("Find");
								locked = false;
							}
							jfile.close();
							locked = false;
						} catch (Exception e) {
							Luyten.showExceptionDialog("Exception!", e);
						}

					}
				}
			};
			tmp_thread.start();

		}

	}

	private boolean search(String bulk) {
		String a = textField.getText();
		String b = bulk;
		if (regex.isSelected())
			return Pattern.matches(a, b);
		if (wholew.isSelected())
			a = " " + a + " ";
		if (!mcase.isSelected()) {
			a = a.toLowerCase();
			b = b.toLowerCase();
		}
        return b.contains(a);
    }

	private void setHideOnEscapeButton() {
		Action escapeAction = new AbstractAction() {
			private static final long serialVersionUID = 6846566740472934801L;

			@Override
			public void actionPerformed(ActionEvent e) {
				FindAllBox.this.setVisible(false);
			}
		};

		KeyStroke escapeKeyStroke = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0, false);
		this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(escapeKeyStroke, "ESCAPE");
		this.getRootPane().getActionMap().put("ESCAPE", escapeAction);
	}

	private void adjustWindowPositionBySavedState() {
		WindowPosition windowPosition = ConfigSaver.getLoadedInstance().getFindWindowPosition();

		if (windowPosition.isSavedWindowPositionValid()) {
			this.setLocation(windowPosition.getWindowX(), windowPosition.getWindowY());
		}
	}

	private void setSaveWindowPositionOnClosing() {
		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowDeactivated(WindowEvent e) {
				WindowPosition windowPosition = ConfigSaver.getLoadedInstance().getFindWindowPosition();
				windowPosition.readPositionFromDialog(FindAllBox.this);
			}
		});
	}

	public void showFindBox() {
		if (!isVisible()) {
			setVisible(true);
		}
		toFront();
		SwingUtilities.invokeLater(() -> textField.requestFocusInWindow());
	}

	public void hideFindBox() {
		this.setVisible(false);
	}

	public void setStatus(String text) {
		if (text.length() > 50) {
			this.statusLabel.setText("Searching in file: ..." + text.substring(text.length() - 50));
		} else {
			this.statusLabel.setText("Searching in file: " + text);
		}

		progressBar.setValue(progressBar.getValue() + 1);
	}

	public void addClassName(String className) {
		this.classesList.addElement(className);
	}

	public void initProgressBar(Integer length) {
		progressBar.setMaximum(length);
		progressBar.setValue(0);
		progressBar.setStringPainted(true);
	}

	public boolean isSearching() {
		return searching;
	}

	public void setSearching(boolean searching) {
		this.searching = searching;
	}
}
