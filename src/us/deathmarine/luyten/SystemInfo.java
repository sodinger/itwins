/*
 * Modified by Sodinger on 2026-11-29:
 * - Changed OS_NAME, OS_NAME_LOWER and IS_MAC visibility to package-private
 *   so LuytenOsx can detect non-macOS platforms.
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

import java.util.Locale;

public class SystemInfo {
    static final String OS_NAME = System.getProperty("os.name");
    static final String OS_NAME_LOWER = OS_NAME.toLowerCase(Locale.US);

    static boolean IS_MAC = OS_NAME_LOWER.startsWith("mac");
}
