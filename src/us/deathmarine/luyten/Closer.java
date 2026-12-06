/*
 * Modified by Sodinger on 2026-12-06:
 * - Log silently ignored resource close failures.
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

public final class Closer {
	public static void tryClose(final AutoCloseable c) {
		if (c == null) {
			return;
		}
		try {
			c.close();
		} catch (Throwable ignored) {
			LogUtil.error("Failed to close resource", ignored);
		}
	}

	public static void tryClose(final AutoCloseable... items) {
		if (items == null) {
			return;
		}
		for (AutoCloseable c : items) {
			tryClose(c);
		}
	}
}
