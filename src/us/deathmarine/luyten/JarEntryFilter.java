/*
 * Modified by Sodinger on 2026-11-26:
 * - Simplified blank-string check with trim().isEmpty().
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

import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class JarEntryFilter {

	private JarFile jfile;

	public JarEntryFilter() {
	}

	public JarEntryFilter(JarFile jfile) {
		this.jfile = jfile;
	}

	public List<String> getAllEntriesFromJar() {
		List<String> mass = new ArrayList<>();
		Enumeration<JarEntry> entries = jfile.entries();
		while (entries.hasMoreElements()) {
			JarEntry e = entries.nextElement();
			if (!e.isDirectory()) {
				mass.add(e.getName());
			}
		}
		return mass;
	}

	public List<String> getEntriesWithoutInnerClasses() {
		List<String> mass = new ArrayList<>();
		Enumeration<JarEntry> entries = jfile.entries();
		Set<String> possibleInnerClasses = new HashSet<String>();
		Set<String> baseClasses = new HashSet<String>();

		while (entries.hasMoreElements()) {
			JarEntry e = entries.nextElement();
			if (!e.isDirectory()) {
				String entryName = e.getName();

				if (!entryName.trim().isEmpty()) {
					entryName = entryName.trim();

					if (!entryName.endsWith(FilenameExtension.DOT_CLASS)) {
						mass.add(entryName);

						// com/acme/Model$16.class
					} else if (entryName.matches(".*[^(/|\\\\)]+\\$[^(/|\\\\)]+$")) {
						possibleInnerClasses.add(entryName);

					} else {
						baseClasses.add(entryName);
						mass.add(entryName);
					}
				}
			}
		}

		// keep Badly$Named but not inner classes
		for (String inner : possibleInnerClasses) {

			// com/acme/Connection$Conn$1.class -> com/acme/Connection
			String innerWithoutTail = inner.replaceAll("\\$[^(/|\\\\)]+\\.class$", "");
			if (!baseClasses.contains(innerWithoutTail + FilenameExtension.DOT_CLASS)) {
				mass.add(inner);
			}
		}
		return mass;
	}

	public JarFile getJfile() {
		return jfile;
	}

	public void setJfile(JarFile jfile) {
		this.jfile = jfile;
	}
}
