/*
 * Modified by Sodinger on 2026-11-26:
 * - Made mainWindow final and simplified loops/string handling.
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

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.dnd.DropTargetListener;
import java.io.BufferedReader;
import java.io.File;
import java.io.Reader;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Drag-Drop (only MainWindow should be called from here)
 */
public class DropListener implements DropTargetListener {
	private final MainWindow mainWindow;

	public DropListener(MainWindow mainWindow) {
		this.mainWindow = mainWindow;
	}

	@SuppressWarnings("unchecked")
	@Override
	public void drop(DropTargetDropEvent event) {
		event.acceptDrop(DnDConstants.ACTION_COPY);
		Transferable transferable = event.getTransferable();
		if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
			DataFlavor[] flavors = transferable.getTransferDataFlavors();
			for (DataFlavor flavor : flavors) {
				try {
					if (flavor.isFlavorJavaFileListType()) {
						List<File> files = (List<File>) transferable.getTransferData(flavor);
						if (files.size() > 1) {
							event.rejectDrop();
							return;
						}
						if (files.size() == 1) {
							mainWindow.onFileDropped(files.get(0));
						}
					}
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}
			event.dropComplete(true);
		} else {
			DataFlavor[] flavors = transferable.getTransferDataFlavors();
			boolean handled = false;
            for (DataFlavor flavor : flavors) {
                if (flavor.isRepresentationClassReader()) {
                    try {
                        Reader reader = flavor.getReaderForText(transferable);
                        BufferedReader br = new BufferedReader(reader);
                        List<File> list = new ArrayList<>();
                        String line = null;
                        while ((line = br.readLine()) != null) {
                            try {
                                if (("" + (char) 0).equals(line)) {
                                    continue;
                                }
                                File file = new File(new URI(line));
                                list.add(file);
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                        }
                        if (list.size() > 1) {
                            event.rejectDrop();
                            return;
                        }
                        if (list.size() == 1) {
                            mainWindow.onFileDropped(list.get(0));
                        }
                        event.getDropTargetContext().dropComplete(true);
                        handled = true;
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    break;
                }
            }
			if (!handled) {
				event.rejectDrop();
			}
		}

	}

	@Override
	public void dragEnter(DropTargetDragEvent arg0) {
	}

	@Override
	public void dragExit(DropTargetEvent arg0) {
	}

	@Override
	public void dragOver(DropTargetDragEvent arg0) {
	}

	@Override
	public void dropActionChanged(DropTargetDragEvent arg0) {
	}
}
