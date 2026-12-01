/*
 * Modified by Sodinger on 2026-11-26:
 * - Added a non-macOS guard that delegates to Luyten.main() to avoid the AppleJavaExtensions Unimplemented exception.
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

import java.io.File;
import java.util.Locale;
import com.apple.eawt.Application;
import com.apple.eawt.ApplicationAdapter;
import com.apple.eawt.ApplicationEvent;

/**
 * An OS X-specific initialization method for dragging/dropping
 */
public class LuytenOsx extends Luyten {
	public static void main(String[] args) {
		if (!SystemInfo.OS_NAME.toLowerCase(Locale.ROOT).contains("mac")) {
			Luyten.main(args);
			return;
		}

		// Add an adapter as the handler to a new instance of the application
		// class
		@SuppressWarnings("deprecation")
		Application app = new Application();
		app.addApplicationListener(new ApplicationAdapter() {
			public void handleOpenFile(ApplicationEvent e) {
				Luyten.addToPendingFiles(new File(e.getFilename()));
				Luyten.processPendingFiles();
			}

			public void handleQuit(ApplicationEvent e) {
				Luyten.quitInstance();
			}
		});

		// Call the superclass's main function
		Luyten.main(args);
	}
}
