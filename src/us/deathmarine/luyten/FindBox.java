/*
 * Modified by Sodinger on 2026-12-06:
 * - Build the layout on contentPane so the dialog is not blank under FlatLaf.
 * Modified by Sodinger on 2026-12-16:
 * - Rebuild the dialog with BorderLayout/GridLayout and show it only from showFindBox().
 *
 * Modified by Sodinger on 2026-11-26:
 * - Only added the modification/attribution header; no functional change.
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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rtextarea.SearchContext;
import org.fife.ui.rtextarea.SearchEngine;

public class FindBox extends JDialog {
	private static final long serialVersionUID = -4125409760166690462L;

	JCheckBox mcase;
	JCheckBox regex;
	JCheckBox wholew;
	JCheckBox reverse;
	JCheckBox wrap;
    JTextField textField;
	private final MainWindow mainWindow;

	public void showFindBox() {
		if (!isVisible()) {
			setVisible(true);
		}
		toFront();
		SwingUtilities.invokeLater(() -> {
			textField.requestFocusInWindow();
			textField.selectAll();
		});
	}

	public void hideFindBox() {
		this.setVisible(false);
	}

	public FindBox(final MainWindow mainWindow) {
		super(mainWindow, "Find", false);
		this.mainWindow = mainWindow;
		this.setDefaultCloseOperation(HIDE_ON_CLOSE);
		this.setHideOnEscapeButton();

		JLabel label = new JLabel("Find What:");
		textField = new JTextField();

		RSyntaxTextArea pane = mainWindow.getSelectedModel().getCurrentTextArea();
		if (pane != null) {
			textField.setText(pane.getSelectedText());
		}
		mcase = new JCheckBox("Match Case");
		regex = new JCheckBox("Regex");
		wholew = new JCheckBox("Whole Words");
		reverse = new JCheckBox("Search Backwards");
		wrap = new JCheckBox("Wrap");

		JButton findButton = new JButton("Find");
		findButton.addActionListener(new FindButton());
		this.getRootPane().setDefaultButton(findButton);

		KeyStroke funcF3 = KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0, false);
		this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(funcF3, "FindNext");
		this.getRootPane().getActionMap().put("FindNext", new FindExploreAction(true));

		KeyStroke sfuncF3 = KeyStroke.getKeyStroke(KeyEvent.VK_F3, InputEvent.SHIFT_DOWN_MASK, false);
		this.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(sfuncF3, "FindPrevious");
		this.getRootPane().getActionMap().put("FindPrevious", new FindExploreAction(false));

		mcase.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
		regex.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
		wholew.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
		reverse.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
		wrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));

		JPanel optionPanel = new JPanel(new GridLayout(0, 2, 8, 4));
		optionPanel.add(mcase);
		optionPanel.add(regex);
		optionPanel.add(wholew);
		optionPanel.add(reverse);
		optionPanel.add(wrap);

		JPanel inputPanel = new JPanel(new BorderLayout(8, 8));
		inputPanel.add(label, BorderLayout.WEST);
		inputPanel.add(textField, BorderLayout.CENTER);
		inputPanel.add(findButton, BorderLayout.EAST);

		JPanel contentPanel = new JPanel(new BorderLayout(8, 12));
		contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		contentPanel.add(inputPanel, BorderLayout.NORTH);
		contentPanel.add(optionPanel, BorderLayout.CENTER);
		setContentPane(contentPanel);

		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		final Dimension size = new Dimension((int) (screenSize.width * 0.35),
				Math.min((int) (screenSize.height * 0.20), 200));
		this.setSize(size);
		this.setResizable(false);
		this.setLocationRelativeTo(mainWindow);
		this.adjustWindowPositionBySavedState();
		this.setSaveWindowPositionOnClosing();

		this.setName("Find");
		this.setTitle("Find");
	}

	private class FindButton extends AbstractAction {
		private static final long serialVersionUID = 75954129199541874L;

		@Override
		public void actionPerformed(ActionEvent event) {
			if (textField.getText().isEmpty()) {
				return;
			}
			RSyntaxTextArea pane = mainWindow.getSelectedModel().getCurrentTextArea();
			if (pane == null) {
				return;
			}
			SearchContext context = new SearchContext();
			context.setSearchFor(textField.getText());
			context.setMatchCase(mcase.isSelected());
			context.setRegularExpression(regex.isSelected());
			context.setSearchForward(!reverse.isSelected());
			context.setWholeWord(wholew.isSelected());

			if (!SearchEngine.find(pane, context).wasFound()) {
				if (wrap.isSelected()) {
					pane.setSelectionStart(0);
					pane.setSelectionEnd(0);
				} else {
					mainWindow.getLabel().setText("Search Complete");
				}
			}
		}

	}

	private void setHideOnEscapeButton() {
		Action escapeAction = new AbstractAction() {
			private static final long serialVersionUID = 5572504000935312338L;

			@Override
			public void actionPerformed(ActionEvent e) {
				FindBox.this.setVisible(false);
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
				windowPosition.readPositionFromDialog(FindBox.this);
			}
		});
	}

	public void fireExploreAction(boolean direction) {
		new FindExploreAction(direction).actionPerformed(null);
	}

	class FindExploreAction extends AbstractAction {
		/**
		 * 
		 */
		private static final long serialVersionUID = -4391670062679240573L;
		boolean direction;

		public FindExploreAction(boolean forward) {
			direction = forward;
		}

		@Override
		public void actionPerformed(ActionEvent e) {
			if (textField.getText().isEmpty()) {
				return;
			}
			RSyntaxTextArea pane = mainWindow.getSelectedModel().getCurrentTextArea();
			if (pane == null) {
				return;
			}
			SearchContext context = new SearchContext();
			context.setSearchFor(textField.getText());
			context.setMatchCase(mcase.isSelected());
			context.setRegularExpression(regex.isSelected());
			context.setSearchForward(direction);
			context.setWholeWord(wholew.isSelected());

			if (!SearchEngine.find(pane, context).wasFound()) {
				if (wrap.isSelected()) {
					pane.setSelectionStart(0);
					pane.setSelectionEnd(0);
				} else {
					mainWindow.getLabel().setText("Search Complete");
				}
			}

		}

	}
}
