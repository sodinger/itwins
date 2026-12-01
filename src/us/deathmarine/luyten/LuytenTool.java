/*
 * Created by Sodinger on 2026-11-26.
 * - Added a singleton image loader for classpath icon resources.
 * 
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package us.deathmarine.luyten;

import java.awt.*;

public class LuytenTool {
    private LuytenTool() {
    }

    public static LuytenTool INSTANCE = new LuytenTool();

    Image getImage(String path) {
        return Toolkit.getDefaultToolkit().getImage(this.getClass().getResource(path));
    }
}
