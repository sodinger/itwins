/*
 * Modified by Sodinger on 2026-12-03:
 * - Added node kind, static/navigation metadata and a stable key so class nodes can hold field/method children.
 * - Added member visibility so method icons can reflect public/protected/private/package-private scope.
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

public class TreeNodeUserObject {

	public enum NodeKind {
		ROOT,
		PACKAGE,
		CLASS,
		FILE,
		FIELD,
		METHOD,
		PLACEHOLDER
	}

	public enum Visibility {
		PUBLIC,
		PROTECTED,
		PRIVATE,
		PACKAGE_PRIVATE
	}

	private String originalName;
	private String displayName;
	private NodeKind kind = NodeKind.FILE;
	private String navigationLink;
	private boolean staticMember;
	private boolean membersLoaded;
	private Visibility visibility = Visibility.PUBLIC;

	public TreeNodeUserObject(String name) {
		this(name, name, NodeKind.FILE);
	}

	public TreeNodeUserObject(String originalName, String displayName) {
		this(originalName, displayName, NodeKind.FILE);
	}

	public TreeNodeUserObject(String originalName, String displayName, NodeKind kind) {
		this(originalName, displayName, kind, null);
	}

	public TreeNodeUserObject(String originalName, String displayName, NodeKind kind, String navigationLink) {
		this.originalName = originalName;
		this.displayName = displayName;
		this.kind = kind;
		this.navigationLink = navigationLink;
	}

	public String getOriginalName() {
		return originalName;
	}

	public void setOriginalName(String originalName) {
		this.originalName = originalName;
	}

	public String getDisplayName() {
		return displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public NodeKind getKind() {
		return kind;
	}

	public void setKind(NodeKind kind) {
		this.kind = kind;
	}

	public String getNavigationLink() {
		return navigationLink;
	}

	public void setNavigationLink(String navigationLink) {
		this.navigationLink = navigationLink;
	}

	public boolean isStaticMember() {
		return staticMember;
	}

	public void setStaticMember(boolean staticMember) {
		this.staticMember = staticMember;
	}

	public Visibility getVisibility() {
		return visibility;
	}

	public void setVisibility(Visibility visibility) {
		this.visibility = visibility;
	}

	public boolean isMembersLoaded() {
		return membersLoaded;
	}

	public void setMembersLoaded(boolean membersLoaded) {
		this.membersLoaded = membersLoaded;
	}

	public boolean isMemberNode() {
		return kind == NodeKind.FIELD || kind == NodeKind.METHOD;
	}

	public String getKey() {
		if (navigationLink != null && !navigationLink.isEmpty()) {
			return kind + ":" + navigationLink;
		}
		return kind + ":" + originalName;
	}

	@Override
	public String toString() {
		return displayName;
	}
}
