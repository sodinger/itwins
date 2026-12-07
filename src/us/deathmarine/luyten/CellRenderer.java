/*
 * Modified by Sodinger on 2026-11-26 / 2026-12-03:
 * - Added a custom icon for YAML files.
 * - Added a custom icon for Java files.
 * - Added a custom icon for package nodes.
 * - Added a custom icon for file nodes.
 * - Added field/method badges for class member nodes.
 * - Colored method badges by public/protected/private/package-private visibility.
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
import java.awt.image.BufferedImage;

import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;

public class CellRenderer extends DefaultTreeCellRenderer {
	private static final long serialVersionUID = -5691181006363313993L;
	private static final Color FIELD_COLOR = new Color(30, 100, 210);
	private static final Color STATIC_COLOR = new Color(190, 40, 40);

	Icon pack;
	Icon java_image;
	Icon yml_image;
	Icon file_image;
	Icon field_icon;
	Icon static_field_icon;
	Icon[] method_icons = new Icon[TreeNodeUserObject.Visibility.values().length];
	Icon[] static_method_icons = new Icon[TreeNodeUserObject.Visibility.values().length];

	public CellRenderer() {
		extracted();
		field_icon = createFieldIcon(false);
		static_field_icon = createFieldIcon(true);
		for (TreeNodeUserObject.Visibility visibility : TreeNodeUserObject.Visibility.values()) {
			Color color = getMethodColor(visibility);
			method_icons[visibility.ordinal()] = createMethodIcon(color, false);
			static_method_icons[visibility.ordinal()] = createMethodIcon(color, true);
		}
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
		TreeNodeUserObject userObject = (TreeNodeUserObject) node.getUserObject();

		switch (userObject.getKind()) {
		case FIELD:
			setIcon(userObject.isStaticMember() ? static_field_icon : field_icon);
			return this;
		case METHOD:
			TreeNodeUserObject.Visibility visibility = userObject.getVisibility();
			int visibilityIndex = visibility == null ? 0 : visibility.ordinal();
			setIcon(userObject.isStaticMember()
					? static_method_icons[visibilityIndex]
					: method_icons[visibilityIndex]);
			return this;
		case PLACEHOLDER:
			setIcon(null);
			return this;
		case CLASS:
			setIcon(java_image);
			return this;
		case ROOT:
		case PACKAGE:
			setIcon(pack);
			return this;
		default:
			break;
		}

		String fileName = getFileName(node);
		if (node.getChildCount() > 0) {
			setIcon(this.pack);
		} else if (FilenameExtension.DOT_CLASS.endsWith(fileName) || FilenameExtension.DOT_JAVA.endsWith(fileName)) {
			setIcon(this.java_image);
		} else if (FilenameExtension.DOT_YML.endsWith(fileName) || FilenameExtension.DOT_YAML.endsWith(fileName)) {
			setIcon(this.yml_image);
		} else {
			setIcon(this.file_image);
		}

		return this;
	}

	public String getFileName(DefaultMutableTreeNode node) {
		return ((TreeNodeUserObject) node.getUserObject()).getOriginalName();
	}

	private static Icon createFieldIcon(boolean isStatic) {
		BufferedImage image = new BufferedImage(isStatic ? 28 : 14, 14, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		drawBadge(g, 1, "F", FIELD_COLOR);
		if (isStatic) {
			drawBadge(g, 15, "S", STATIC_COLOR);
		}
		g.dispose();
		return new ImageIcon(image);
	}

	private static Icon createMethodIcon(Color color, boolean isStatic) {
		BufferedImage image = new BufferedImage(isStatic ? 28 : 14, 14, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(color);
		g.fillOval(1, 2, 11, 11);
		if (isStatic) {
			drawBadge(g, 15, "S", STATIC_COLOR);
		}
		g.dispose();
		return new ImageIcon(image);
	}

	private static Color getMethodColor(TreeNodeUserObject.Visibility visibility) {
		switch (visibility) {
		case PUBLIC:
			return new Color(60, 160, 60);
		case PROTECTED:
			return new Color(230, 160, 30);
		case PRIVATE:
			return new Color(200, 50, 50);
		case PACKAGE_PRIVATE:
		default:
			return new Color(90, 110, 145);
		}
	}

	private static void drawBadge(Graphics2D g, int x, String text, Color color) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(color);
		g.fillRoundRect(x, 1, 12, 12, 3, 3);
		g.setColor(Color.WHITE);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
		FontMetrics fm = g.getFontMetrics();
		g.drawString(text, x + (12 - fm.stringWidth(text)) / 2, 10);
	}
}
