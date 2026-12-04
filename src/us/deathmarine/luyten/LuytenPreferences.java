/*
 * Modified by Sodinger on 2026-12-04:
 * - Added persisted text encoding preference for UTF-8/GBK switching.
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

/**
 * Do not instantiate this class, get the instance from ConfigSaver. All
 * not-static fields will be saved automatically named by the field's java
 * variable name. (Watch for collisions with existing IDs defined in
 * ConfigSaver.) Only String, boolean and int fields are supported. Write
 * default values into the field declarations.
 */
public class LuytenPreferences {
	public static final String THEME_XML_PATH = "/org/fife/ui/rsyntaxtextarea/themes/";
	public static final String DEFAULT_THEME_XML = "eclipse.xml";

	private String themeXml = DEFAULT_THEME_XML;
	private String fileOpenCurrentDirectory = "";
	private String fileSaveCurrentDirectory = "";
	private String textEncoding = "UTF-8";
	private int font_size = 10;

	private boolean isPackageExplorerStyle = true;
	private boolean isFilterOutInnerClassEntries = true;
	private boolean isSingleClickOpenEnabled = true;
	private boolean isExitByEscEnabled = false;

	public String getThemeXml() {
		return themeXml;
	}

	public void setThemeXml(String themeXml) {
		this.themeXml = themeXml;
	}

	public String getFileOpenCurrentDirectory() {
		return fileOpenCurrentDirectory;
	}

	public void setFileOpenCurrentDirectory(String fileOpenCurrentDirectory) {
		this.fileOpenCurrentDirectory = fileOpenCurrentDirectory;
	}

	public String getFileSaveCurrentDirectory() {
		return fileSaveCurrentDirectory;
	}

	public void setFileSaveCurrentDirectory(String fileSaveCurrentDirectory) {
		this.fileSaveCurrentDirectory = fileSaveCurrentDirectory;
	}

	public boolean isPackageExplorerStyle() {
		return isPackageExplorerStyle;
	}

	public void setPackageExplorerStyle(boolean isPackageExplorerStyle) {
		this.isPackageExplorerStyle = isPackageExplorerStyle;
	}

	public boolean isFilterOutInnerClassEntries() {
		return isFilterOutInnerClassEntries;
	}

	public void setFilterOutInnerClassEntries(boolean isFilterOutInnerClassEntries) {
		this.isFilterOutInnerClassEntries = isFilterOutInnerClassEntries;
	}

	public boolean isSingleClickOpenEnabled() {
		return isSingleClickOpenEnabled;
	}

	public void setSingleClickOpenEnabled(boolean isSingleClickOpenEnabled) {
		this.isSingleClickOpenEnabled = isSingleClickOpenEnabled;
	}

	public boolean isExitByEscEnabled() {
		return isExitByEscEnabled;
	}

	public void setExitByEscEnabled(boolean isExitByEscEnabled) {
		this.isExitByEscEnabled = isExitByEscEnabled;
	}

	public String getTextEncoding() {
		return textEncoding;
	}

	public void setTextEncoding(String textEncoding) {
		this.textEncoding = textEncoding;
	}

	public int getFont_size() {
		return font_size;
	}

	public void setFont_size(int font_size) {
		this.font_size = font_size;
	}
}
