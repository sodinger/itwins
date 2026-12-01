/*
 * Modified by Sodinger on 2026-11-26:
 * - Moved configSaver to a local variable, made parent final, and made FileChooserFileFilter static.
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

import java.awt.Component;
import java.io.File;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

/**
 * FileChoosers for Open and Save
 */
public class FileDialog {
    private final DirPreferences dirPreferences;
    private final Component parent;
	private JFileChooser fcOpen;
	private JFileChooser fcSave;
	private JFileChooser fcSaveAll;

	public FileDialog(Component parent) {
		this.parent = parent;
        ConfigSaver configSaver = ConfigSaver.getLoadedInstance();
        LuytenPreferences luytenPrefs = configSaver.getLuytenPreferences();
        dirPreferences = new DirPreferences(luytenPrefs);

        new Thread() {
			public void run() {
				try {
					initOpenDialog();
					Thread.sleep(500);
					initSaveAllDialog();
					Thread.sleep(500);
					initSaveDialog();
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			};
		}.start();
	}

	public File doOpenDialog() {
		File selectedFile = null;
		initOpenDialog();

        dirPreferences.retrieveOpenDialogDir(fcOpen);
		int returnVal = fcOpen.showOpenDialog(parent);
        dirPreferences.saveOpenDialogDir(fcOpen);

		if (returnVal == JFileChooser.APPROVE_OPTION) {
			selectedFile = fcOpen.getSelectedFile();
		}
		return selectedFile;
	}

	public File doSaveDialog(String recommendedFileName) {
		File selectedFile = null;
		initSaveDialog();

        dirPreferences.retrieveSaveDialogDir(fcSave);
		fcSave.setSelectedFile(new File(recommendedFileName));
		int returnVal = fcSave.showSaveDialog(parent);
        dirPreferences.saveSaveDialogDir(fcSave);

		if (returnVal == JFileChooser.APPROVE_OPTION) {
			selectedFile = fcSave.getSelectedFile();
		}
		return selectedFile;
	}

	public File doSaveAllDialog(String recommendedFileName) {
		File selectedFile = null;
		initSaveAllDialog();

        dirPreferences.retrieveSaveDialogDir(fcSaveAll);
		fcSaveAll.setSelectedFile(new File(recommendedFileName));
		int returnVal = fcSaveAll.showSaveDialog(parent);
        dirPreferences.saveSaveDialogDir(fcSaveAll);

		if (returnVal == JFileChooser.APPROVE_OPTION) {
			selectedFile = fcSaveAll.getSelectedFile();
		}
		return selectedFile;
	}

	public synchronized void initOpenDialog() {
		if (fcOpen == null) {
			fcOpen = createFileChooser("*.jar", "*.zip", "*.class");
            dirPreferences.retrieveOpenDialogDir(fcOpen);
		}
	}

	public synchronized void initSaveDialog() {
		if (fcSave == null) {
			fcSave = createFileChooser("*.txt", "*.java");
            dirPreferences.retrieveSaveDialogDir(fcSave);
		}
	}

	public synchronized void initSaveAllDialog() {
		if (fcSaveAll == null) {
			fcSaveAll = createFileChooser("*.jar", "*.zip");
            dirPreferences.retrieveSaveDialogDir(fcSaveAll);
		}
	}

	private JFileChooser createFileChooser(String... fileFilters) {
		JFileChooser fc = new JFileChooser();
		for (String fileFilter : fileFilters) {
			fc.addChoosableFileFilter(new FileChooserFileFilter(fileFilter));
		}
		fc.setFileSelectionMode(JFileChooser.FILES_ONLY);
		fc.setMultiSelectionEnabled(false);
		return fc;
	}

	public static class FileChooserFileFilter extends FileFilter {
		String objType;

		public FileChooserFileFilter(String string) {
			objType = string;
		}

		@Override
		public boolean accept(File f) {
			if (f.isDirectory()) {
				return true;
			}
			return f.getName().toLowerCase().endsWith(objType.substring(1));
		}

		@Override
		public String getDescription() {
			return objType;
		}
	}

}
