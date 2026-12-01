/*
 * Modified by Sodinger on 2026-11-26:
 * - Added a custom icon for YAML files.
 * - Added a custom icon for Java files.
 * - Added a custom icon for package nodes.
 * - Added a custom icon for file nodes.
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
import java.net.URL;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;

public class CellRenderer extends DefaultTreeCellRenderer {
	private static final long serialVersionUID = -5691181006363313993L;
	Icon pack;
	Icon java_image;
	Icon yml_image;
	Icon file_image;

	public CellRenderer() {
		extracted();
	}

	private void extracted() {
		this.pack = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/package_obj.png"));
		this.java_image = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/icons8-java-16.png"));  // /resources/java.png
		this.yml_image = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/yml.png"));
		this.file_image = new ImageIcon(LuytenTool.INSTANCE.getImage("/resources/icons8-file-16.png"));         // file.png
	}

	@Override
	public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded, boolean leaf,
			int row, boolean hasFocus) {
		super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
		DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
		if (node.getChildCount() > 0) {
			setIcon(this.pack);
		} else if (getFileName(node).endsWith(".class") || getFileName(node).endsWith(".java")) {
			setIcon(this.java_image);
		} else if (getFileName(node).endsWith(".yml") || getFileName(node).endsWith(".yaml")) {
			setIcon(this.yml_image);
		} else {
			setIcon(this.file_image);
		}

		return this;
	}

	public String getFileName(DefaultMutableTreeNode node) {
		return ((TreeNodeUserObject) node.getUserObject()).getOriginalName();
	}

}
