/*
 * Modified by Sodinger on 2026-12-03 / 2026-12-04:
 * - Highlight all exact whole-word matches in the current file after double-clicking a word.
 * - Keep raw text bytes so the current tab can be re-decoded when the encoding changes.
 * - Force repaint after re-decoding so the visible tab shows the newly decoded text.
 * - Use FontUtil when setting fonts so primary font stays unchanged while CJK fallback glyphs remain available.
 * - Set raw text content on the EDT to avoid stale rendering.
 * - support more file types (.properties).
 * - recognize file types and set syntax style by file name.
 * Modified by Sodinger on 2026-12-05:
 * - Notify MainWindow when the Code font changes so the Structure tree can follow it.
 * Modified by Sodinger on 2026-12-07:
 * - Double-clicking a navigable method name in decompiled code now jumps to its declaration.
 * - Double-click navigation also selects the declaring method node in the Structure tree.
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
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;
import javax.swing.text.BadLocationException;
import javax.swing.text.Utilities;
import org.fife.ui.rsyntaxtextarea.LinkGenerator;
import org.fife.ui.rsyntaxtextarea.LinkGeneratorResult;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.Theme;
import org.fife.ui.rtextarea.DocumentRange;
import org.fife.ui.rtextarea.FontUtil;
import org.fife.ui.rtextarea.RTextScrollPane;

import com.strobel.assembler.metadata.MetadataSystem;
import com.strobel.assembler.metadata.TypeDefinition;
import com.strobel.decompiler.DecompilationOptions;
import com.strobel.decompiler.DecompilerSettings;
import com.strobel.decompiler.PlainTextOutput;
import com.strobel.decompiler.languages.Languages;

import static us.deathmarine.luyten.FilenameExtension.*;

public class OpenFile implements SyntaxConstants {

	public static final HashSet<String> WELL_KNOWN_TEXT_FILE_EXTENSIONS = new HashSet<>(
			Arrays.asList(".java", ".xml", ".rss", ".project", ".classpath", ".h", ".c", ".cpp", ".yaml", ".yml", ".ini", ".sql", ".js", ".php", ".php5",
					".phtml", ".html", ".htm", ".xhtm", ".xhtml", ".lua", ".bat", ".pl", ".sh", ".css", ".json", ".txt",
					".rb", ".make", ".mak", ".py", ".properties", ".prop"));


	// navigation links
	private TreeMap<Selection, String> selectionToUniqueStrTreeMap = new TreeMap<>();
	private final Map<String, Boolean> isNavigableCache = new ConcurrentHashMap<>();
	private final Map<String, String> readableLinksCache = new ConcurrentHashMap<>();

	private volatile boolean isContentValid = false;
	private volatile boolean isNavigationLinksValid = false;
	private volatile boolean isWaitForLinksCursor = false;
	private volatile Double lastScrollPercent = null;

	private LinkProvider linkProvider;
	private String initialNavigationLink;
	private boolean isFirstTimeRun = true;
	private byte[] rawBytes;
	private Charset rawCharset;

	MainWindow mainWindow;
	RTextScrollPane scrollPane;
	Panel image_pane;
	RSyntaxTextArea textArea;
	String name;
	String path;

    private final LuytenPreferences luytenPrefs;

	// decompiler and type references (not needed for text files)
	private MetadataSystem metadataSystem;
	private DecompilerSettings settings;
	private DecompilationOptions decompilationOptions;
	private TypeDefinition type;

	// 提前定义映射，可以放到静态常量区，只初始化一次
	private static final Map<String, String> SUFFIX_TO_STYLE = new HashMap<>();

	static {
		// key：后缀小写，value：语法样式常量
		SUFFIX_TO_STYLE.put(DOT_CLASS, SYNTAX_STYLE_JAVA);
		SUFFIX_TO_STYLE.put(DOT_JAVA, SYNTAX_STYLE_JAVA);

		SUFFIX_TO_STYLE.put(DOT_XML, SYNTAX_STYLE_XML);
		SUFFIX_TO_STYLE.put(DOT_RSS, SYNTAX_STYLE_XML);
		SUFFIX_TO_STYLE.put(DOT_PROJECT, SYNTAX_STYLE_XML);
		SUFFIX_TO_STYLE.put(DOT_CLASSPATH, SYNTAX_STYLE_XML);

		SUFFIX_TO_STYLE.put(DOT_H, SYNTAX_STYLE_C);
		SUFFIX_TO_STYLE.put(DOT_C, SYNTAX_STYLE_C);
		SUFFIX_TO_STYLE.put(DOT_CPP, SYNTAX_STYLE_CPLUSPLUS);
		SUFFIX_TO_STYLE.put(DOT_SQL, SYNTAX_STYLE_SQL);

		SUFFIX_TO_STYLE.put(DOT_PHP, SYNTAX_STYLE_PHP);
		SUFFIX_TO_STYLE.put(DOT_PHP5, SYNTAX_STYLE_PHP);
		SUFFIX_TO_STYLE.put(DOT_PHTML, SYNTAX_STYLE_PHP);

		SUFFIX_TO_STYLE.put(DOT_HTML, SYNTAX_STYLE_HTML);
		SUFFIX_TO_STYLE.put(DOT_HTM, SYNTAX_STYLE_HTML);
		SUFFIX_TO_STYLE.put(DOT_XHTML, SYNTAX_STYLE_HTML);
		SUFFIX_TO_STYLE.put(DOT_XHTM, SYNTAX_STYLE_HTML);

		SUFFIX_TO_STYLE.put(DOT_JS, SYNTAX_STYLE_JAVASCRIPT);
		SUFFIX_TO_STYLE.put(DOT_JSP, SYNTAX_STYLE_JSP);
		SUFFIX_TO_STYLE.put(DOT_LUA, SYNTAX_STYLE_LUA);
		SUFFIX_TO_STYLE.put(DOT_BAT, SYNTAX_STYLE_WINDOWS_BATCH);
		SUFFIX_TO_STYLE.put(DOT_PL, SYNTAX_STYLE_PERL);
		SUFFIX_TO_STYLE.put(DOT_SH, SYNTAX_STYLE_UNIX_SHELL);
		SUFFIX_TO_STYLE.put(DOT_CSS, SYNTAX_STYLE_CSS);
		SUFFIX_TO_STYLE.put(DOT_JSON, SYNTAX_STYLE_JSON);
		SUFFIX_TO_STYLE.put(DOT_JSON5, SYNTAX_STYLE_JSON);
		SUFFIX_TO_STYLE.put(DOT_INI, SYNTAX_STYLE_INI);
		SUFFIX_TO_STYLE.put(DOT_YAML, SYNTAX_STYLE_YAML);
		SUFFIX_TO_STYLE.put(DOT_YML, SYNTAX_STYLE_YAML);
		SUFFIX_TO_STYLE.put(DOT_RB, SYNTAX_STYLE_RUBY);
		SUFFIX_TO_STYLE.put(DOT_PROPERTIES, SYNTAX_STYLE_PROPERTIES_FILE);
		SUFFIX_TO_STYLE.put(DOT_MAKE, SYNTAX_STYLE_MAKEFILE);
		SUFFIX_TO_STYLE.put(DOT_MAK, SYNTAX_STYLE_MAKEFILE);
		SUFFIX_TO_STYLE.put(DOT_PY, SYNTAX_STYLE_PYTHON);
	}

	public OpenFile(String name, String path, Theme theme, final MainWindow mainWindow) {
		this.name = name;
		this.path = path;
		this.mainWindow = mainWindow;

        ConfigSaver configSaver = ConfigSaver.getLoadedInstance();
		luytenPrefs = configSaver.getLuytenPreferences();
		
		textArea = new RSyntaxTextArea(25, 70);
		textArea.setCaretPosition(0);
		textArea.requestFocusInWindow();
		textArea.setMarkOccurrences(true);
		textArea.setClearWhitespaceLinesEnabled(false);
		textArea.setEditable(false);
		textArea.setAntiAliasingEnabled(true);
		textArea.setCodeFoldingEnabled(true);

		// set style by file name
		setStyleByFileName(name);

		scrollPane = new RTextScrollPane(textArea, true);

		scrollPane.setIconRowHeaderEnabled(true);
		textArea.setText("");

		// Edit RTextArea's PopupMenu
		JPopupMenu pop = this.getJPopupMenu(mainWindow);
		textArea.setPopupMenu(pop);
		
		theme.apply(textArea);

		textArea.setFont(FontUtil.createFont(textArea.getFont().getName(), textArea.getFont().getStyle(),
				luytenPrefs.getFont_size()));
		
		scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
		final JScrollBar verticalScrollbar = scrollPane.getVerticalScrollBar();
		if (verticalScrollbar != null) {
			verticalScrollbar.addAdjustmentListener(new AdjustmentListener() {
				@Override
				public void adjustmentValueChanged(AdjustmentEvent e) {
					String content = textArea.getText();
					if (content == null || content.isEmpty()) {
						return;
					}
					int scrollValue = verticalScrollbar.getValue() - verticalScrollbar.getMinimum();
					int scrollMax = verticalScrollbar.getMaximum() - verticalScrollbar.getMinimum();
					if (scrollMax < 1 || scrollValue < 0 || scrollValue > scrollMax) {
						return;
					}
					lastScrollPercent = (((double) scrollValue) / ((double) scrollMax));
				}
			});
		}

		textArea.setHyperlinksEnabled(true);
		textArea.setLinkScanningMask(Keymap.ctrlDownModifier());

		textArea.setLinkGenerator(new LinkGenerator() {
			@Override
			public LinkGeneratorResult isLinkAtOffset(RSyntaxTextArea textArea, final int offs) {
				final String uniqueStr = getUniqueStrForOffset(offs);
				final Integer selectionFrom = getSelectionFromForOffset(offs);
				if (uniqueStr != null && selectionFrom != null) {
					return new LinkGeneratorResult() {
						@Override
						public HyperlinkEvent execute() {
							if (isNavigationLinksValid) {
								onNavigationClicked(uniqueStr);
							}
							return null;
						}

						@Override
						public int getSourceOffset() {
							if (isNavigationLinksValid) {
								return selectionFrom;
							}
							return offs;
						}
					};
				}
				return null;
			}
		});

		/*
		 * Add Ctrl+Wheel Zoom for Text Size Removes all standard listeners and
		 * writes new listeners for wheelscroll movement.
		 */
		for (MouseWheelListener listeners : scrollPane.getMouseWheelListeners()) {
			scrollPane.removeMouseWheelListener(listeners);
		}
		;
		scrollPane.addMouseWheelListener(new MouseWheelListener() {
			@Override
			public void mouseWheelMoved(MouseWheelEvent e) {
				if (e.getWheelRotation() == 0) {
					// Nothing to do here. This happens when scroll event is delivered from a touchbar
					// or MagicMouse. There's getPreciseWheelRotation, however it looks like there's no
					// trivial and consistent way to use that
					// See https://github.com/JetBrains/intellij-community/blob/21c99af7c78fc82aefc4d05646389f4991b08b38/bin/idea.properties#L133-L156
					return;
				}

				if ((e.getModifiersEx() & Keymap.ctrlDownModifier()) != 0) {
					Font font = textArea.getFont();
					int size = font.getSize();
					if (e.getWheelRotation() > 0) {
						textArea.setFont(FontUtil.createFont(font.getName(), font.getStyle(), --size >= 8 ? --size : 8));
					} else {
						textArea.setFont(FontUtil.createFont(font.getName(), font.getStyle(), ++size));
					}
					luytenPrefs.setFont_size(textArea.getFont().getSize());
//					mainWindow.onCodeFontChanged(textArea.getFont());
					} else {
					if (scrollPane.isWheelScrollingEnabled() && e.getWheelRotation() != 0) {
						JScrollBar toScroll = scrollPane.getVerticalScrollBar();
						int direction = e.getWheelRotation() < 0 ? -1 : 1;
						int orientation = SwingConstants.VERTICAL;
						if (toScroll == null || !toScroll.isVisible()) {
							toScroll = scrollPane.getHorizontalScrollBar();
							if (toScroll == null || !toScroll.isVisible()) {
								return;
							}
							orientation = SwingConstants.HORIZONTAL;
						}
						e.consume();

						if (e.getScrollType() == MouseWheelEvent.WHEEL_UNIT_SCROLL) {
							JViewport vp = scrollPane.getViewport();
							if (vp == null) {
								return;
							}
							Component comp = vp.getView();
							int units = Math.abs(e.getUnitsToScroll());
							boolean limitScroll = Math.abs(e.getWheelRotation()) == 1;
							Object fastWheelScroll = toScroll.getClientProperty("JScrollBar.fastWheelScrolling");
							if (Boolean.TRUE == fastWheelScroll && comp instanceof Scrollable) {
								Scrollable scrollComp = (Scrollable) comp;
								Rectangle viewRect = vp.getViewRect();
								int startingX = viewRect.x;
								boolean leftToRight = comp.getComponentOrientation().isLeftToRight();
								int scrollMin = toScroll.getMinimum();
								int scrollMax = toScroll.getMaximum() - toScroll.getModel().getExtent();

								if (limitScroll) {
									int blockIncr = scrollComp.getScrollableBlockIncrement(viewRect, orientation, direction);
									if (direction < 0) {
										scrollMin = Math.max(scrollMin, toScroll.getValue() - blockIncr);
									} else {
										scrollMax = Math.min(scrollMax, toScroll.getValue() + blockIncr);
									}
								}

								for (int i = 0; i < units; i++) {
									int unitIncr = scrollComp.getScrollableUnitIncrement(viewRect, orientation, direction);
									if (orientation == SwingConstants.VERTICAL) {
										if (direction < 0) {
											viewRect.y -= unitIncr;
											if (viewRect.y <= scrollMin) {
												viewRect.y = scrollMin;
												break;
											}
										} else { // (direction > 0
											viewRect.y += unitIncr;
											if (viewRect.y >= scrollMax) {
												viewRect.y = scrollMax;
												break;
											}
										}
									} else {
										if ((leftToRight && direction < 0) || (!leftToRight && direction > 0)) {
											viewRect.x -= unitIncr;
											if (leftToRight) {
												if (viewRect.x < scrollMin) {
													viewRect.x = scrollMin;
													break;
												}
											}
										} else if ((leftToRight && direction > 0) || (!leftToRight && direction < 0)) {
											viewRect.x += unitIncr;
											if (leftToRight) {
												if (viewRect.x > scrollMax) {
													viewRect.x = scrollMax;
													break;
												}
											}
										} else {
											assert false : "Non-sensical ComponentOrientation / scroll direction";
										}
									}
								}
								if (orientation == SwingConstants.VERTICAL) {
									toScroll.setValue(viewRect.y);
								} else {
									if (leftToRight) {
										toScroll.setValue(viewRect.x);
									} else {
										int newPos = toScroll.getValue() - (viewRect.x - startingX);
										if (newPos < scrollMin) {
											newPos = scrollMin;
										} else if (newPos > scrollMax) {
											newPos = scrollMax;
										}
										toScroll.setValue(newPos);
									}
								}
							} else {
								int delta;
								int limit = -1;

								if (limitScroll) {
									int blockIncrement = toScroll.getBlockIncrement(direction);
									if (direction < 0) {
										limit = toScroll.getValue() - blockIncrement;
									} else {
										limit = toScroll.getValue() + blockIncrement;
									}
								}

								for (int i = 0; i < units; i++) {
									if (direction > 0) {
										delta = toScroll.getUnitIncrement(direction);
									} else {
										delta = -toScroll.getUnitIncrement(direction);
									}
									int oldValue = toScroll.getValue();
									int newValue = oldValue + delta;
									if (delta > 0 && newValue < oldValue) {
										newValue = toScroll.getMaximum();
									} else if (delta < 0 && newValue > oldValue) {
										newValue = toScroll.getMinimum();
									}
									if (oldValue == newValue) {
										break;
									}
									if (limitScroll && i > 0) {
										assert limit != -1;
										if ((direction < 0 && newValue < limit) || (direction > 0 && newValue > limit)) {
											break;
										}
									}
									toScroll.setValue(newValue);
								}

							}
						} else if (e.getScrollType() == MouseWheelEvent.WHEEL_BLOCK_SCROLL) {
							int oldValue = toScroll.getValue();
							int blockIncrement = toScroll.getBlockIncrement(direction);
							int delta = blockIncrement * ((direction > 0) ? +1 : -1);
							int newValue = oldValue + delta;
							if (delta > 0 && newValue < oldValue) {
								newValue = toScroll.getMaximum();
							} else if (delta < 0 && newValue > oldValue) {
								newValue = toScroll.getMinimum();
							}
							toScroll.setValue(newValue);
						}
					}
				}

				e.consume();
			}
		});

		textArea.addMouseMotionListener(new MouseMotionAdapter() {
			private boolean isLinkLabelPrev = false;
			private String prevLinkText = null;

			@Override
			public synchronized void mouseMoved(MouseEvent e) {
				String linkText = null;
				boolean isLinkLabel = false;
				boolean isCtrlDown = (e.getModifiersEx() & Keymap.ctrlDownModifier()) != 0;
				if (isCtrlDown) {
					linkText = createLinkLabel(e);
					isLinkLabel = linkText != null;
				}
				if (isCtrlDown && isWaitForLinksCursor) {
					textArea.setCursor(new Cursor(Cursor.WAIT_CURSOR));
				} else if (textArea.getCursor().getType() == Cursor.WAIT_CURSOR) {
					textArea.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
				}

				JLabel label = OpenFile.this.mainWindow.getLabel();

				if (isLinkLabel && isLinkLabelPrev) {
					if (!linkText.equals(prevLinkText)) {
						setLinkLabel(label, linkText);
					}
				} else if (isLinkLabel && !isLinkLabelPrev) {
					setLinkLabel(label, linkText);

				} else if (!isLinkLabel && isLinkLabelPrev) {
					setLinkLabel(label, null);
				}
				isLinkLabelPrev = isLinkLabel;
				prevLinkText = linkText;
			}

			private void setLinkLabel(JLabel label, String text) {
				String current = label.getText();
				if (text == null && current != null) {
					if (current.startsWith("Navigating:") || current.startsWith("Cannot navigate:")) {
						return;
					}
				}
				label.setText(text != null ? text : "Complete");
			}

			private String createLinkLabel(MouseEvent e) {
				int offs = textArea.viewToModel(e.getPoint());
				if (isNavigationLinksValid) {
					return getLinkDescriptionForOffset(offs);
				}
				return null;
			}
		});

		textArea.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (!SwingUtilities.isLeftMouseButton(e)) {
					return;
				}
				if (e.getClickCount() == 1) {
					textArea.clearMarkAllHighlights();
				} else if (e.getClickCount() == 2) {
					if (!navigateToMethodOnDoubleClick(e)) {
						highlightSelectedWord(e);
					}
				}
			}
		});
	}

	public void setStyleByFileName(String name) {
		if (name == null) {
			textArea.setSyntaxEditingStyle(SYNTAX_STYLE_NONE);
			return;
		}
		String lowerName = name.toLowerCase();
		String style = SYNTAX_STYLE_NONE;

		// 遍历，找到匹配后缀
		for (Map.Entry<String, String> entry : SUFFIX_TO_STYLE.entrySet()) {
			String suffix = entry.getKey();
			if (lowerName.endsWith(suffix)) {
				style = entry.getValue();
				break;
			}
		}
		textArea.setSyntaxEditingStyle(style);
	}

	private boolean navigateToMethodOnDoubleClick(MouseEvent e) {
		if (!isNavigationLinksValid || (e.getModifiersEx() & Keymap.ctrlDownModifier()) != 0) {
			return false;
		}
		int offset = textArea.viewToModel(e.getPoint());
		String uniqueStr = getUniqueStrForOffset(offset);
		if (uniqueStr == null || !uniqueStr.startsWith("method|")) {
			return false;
		}
		highlightSelectedWord(e);
		mainWindow.onTreeNavigationRequest(uniqueStr);
		onNavigationClicked(uniqueStr);
		return true;
	}

	private void highlightSelectedWord(MouseEvent e) {
		String word = textArea.getSelectedText();
		if (word == null || word.isEmpty()) {
			int offset = textArea.viewToModel(e.getPoint());
			try {
				int start = Utilities.getWordStart(textArea, offset);
				int end = Utilities.getWordEnd(textArea, offset);
				word = textArea.getText(start, end - start);
			} catch (BadLocationException ex) {
				return;
			}
		}
		highlightWord(word);
	}

	private void highlightWord(String word) {
		textArea.clearMarkAllHighlights();
		if (word == null || word.isEmpty()) {
			return;
		}

		String content = textArea.getText();
		if (content == null || content.isEmpty()) {
			return;
		}

		List<DocumentRange> ranges = new ArrayList<>();
		int index = 0;
		while ((index = content.indexOf(word, index)) >= 0) {
			int end = index + word.length();
			if (!isWordChar(content, index - 1) && !isWordChar(content, end)) {
				ranges.add(new DocumentRange(index, end));
			}
			index = end;
		}
		if (!ranges.isEmpty()) {
			textArea.markAll(ranges);
		}
	}

	private static boolean isWordChar(String content, int index) {
		if (index < 0 || index >= content.length()) {
			return false;
		}
		char ch = content.charAt(index);
		return Character.isLetterOrDigit(ch) || ch == '_';
	}

	private JPopupMenu getJPopupMenu(MainWindow mainWindow) {
		JPopupMenu pop = textArea.getPopupMenu();
		pop.addSeparator();
		JMenuItem item = new JMenuItem("Font");
		item.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				JFontChooser fontChooser = new JFontChooser();
				fontChooser.setSelectedFont(textArea.getFont());
				fontChooser.setSelectedFontSize(textArea.getFont().getSize());
				int result = fontChooser.showDialog(mainWindow);
				if (result == JFontChooser.OK_OPTION) {
					Font selectedFont = fontChooser.getSelectedFont();
					textArea.setFont(FontUtil.createFont(selectedFont.getName(), selectedFont.getStyle(),
							fontChooser.getSelectedFontSize()));
					luytenPrefs.setFont_size(fontChooser.getSelectedFontSize());
//					mainWindow.onCodeFontChanged(textArea.getFont());
				}
			}
		});
		pop.add(item);
		return pop;
	}

	public void setContent(String content) {
		textArea.clearMarkAllHighlights();
		textArea.setText(content);
	}

	public void setRawContent(byte[] bytes, Charset charset) {
		this.rawBytes = bytes == null ? null : bytes.clone();
		this.rawCharset = charset == null ? StandardCharsets.UTF_8 : charset;
		final String content = this.rawBytes == null ? "" : decodeRawContent(this.rawCharset);
		SwingUtilities.invokeLater(() -> setContent(content));
	}

	public boolean hasRawContent() {
		return rawBytes != null;
	}

	public Charset getRawCharset() {
		return rawCharset;
	}

	public String applyEncoding(Charset charset) {
		if (rawBytes == null) {
			return null;
		}
		rawCharset = charset == null ? StandardCharsets.UTF_8 : charset;
		String content = decodeRawContent(rawCharset);
		setContent(content);
		textArea.revalidate();
		textArea.repaint();
		return content;
	}

	private String decodeRawContent(Charset charset) {
		String content = new String(rawBytes, charset);
		if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
			content = content.substring(1);
		}
		return content;
	}

	public void decompile() {
		this.invalidateContent();
		// synchronized: do not accept changes from menu while running
		synchronized (settings) {
			if (Languages.java().getName().equals(settings.getLanguage().getName())) {
				decompileWithNavigationLinks();
			} else {
				decompileWithoutLinks();
			}
		}
	}

	private void decompileWithoutLinks() {
		this.invalidateContent();
		isNavigationLinksValid = false;
		textArea.setHyperlinksEnabled(false);

		StringWriter stringwriter = new StringWriter();
		PlainTextOutput plainTextOutput = new PlainTextOutput(stringwriter);
		plainTextOutput.setUnicodeOutputEnabled(decompilationOptions.getSettings().isUnicodeOutputEnabled());
		settings.getLanguage().decompileType(type, plainTextOutput, decompilationOptions);
		setContentPreserveLastScrollPosition(stringwriter.toString());
		this.isContentValid = true;
	}

	private void decompileWithNavigationLinks() {
		this.invalidateContent();
		DecompilerLinkProvider newLinkProvider = new DecompilerLinkProvider();
		newLinkProvider.setDecompilerReferences(metadataSystem, settings, decompilationOptions);
		newLinkProvider.setType(type);
		linkProvider = newLinkProvider;

		linkProvider.generateContent();
		setContentPreserveLastScrollPosition(linkProvider.getTextContent());
		this.isContentValid = true;
		enableLinks();
	}

	private void setContentPreserveLastScrollPosition(final String content) {
		final Double scrollPercent = lastScrollPercent;
		if (scrollPercent != null && initialNavigationLink == null) {
			SwingUtilities.invokeLater(new Runnable() {
				@Override
				public void run() {
					textArea.setText(content);
					restoreScrollPosition(scrollPercent);
				}
			});
		} else {
			textArea.setText(content);
		}
	}

	private void restoreScrollPosition(final double position) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				JScrollBar verticalScrollbar = scrollPane.getVerticalScrollBar();
				if (verticalScrollbar == null) {
					return;
				}
				int scrollMax = verticalScrollbar.getMaximum() - verticalScrollbar.getMinimum();
				long newScrollValue = Math.round(position * scrollMax) + verticalScrollbar.getMinimum();
				if (newScrollValue < verticalScrollbar.getMinimum()) {
					newScrollValue = verticalScrollbar.getMinimum();
				}
				if (newScrollValue > verticalScrollbar.getMaximum()) {
					newScrollValue = verticalScrollbar.getMaximum();
				}
				verticalScrollbar.setValue((int) newScrollValue);
			}
		});
	}

	private void enableLinks() {
		if (initialNavigationLink != null) {
			doEnableLinks();
		} else {
			new Thread(new Runnable() {
				@Override
				public void run() {
					try {
						isWaitForLinksCursor = true;
						doEnableLinks();
					} finally {
						isWaitForLinksCursor = false;
						resetCursor();
					}
				}
			}).start();
		}
	}

	private void resetCursor() {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				textArea.setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
			}
		});
	}

	private void doEnableLinks() {
		isNavigationLinksValid = false;
		linkProvider.processLinks();
		buildSelectionToUniqueStrTreeMap();
		clearLinksCache();
		isNavigationLinksValid = true;
		textArea.setHyperlinksEnabled(true);
		warmUpWithFirstLink();
	}

	private void warmUpWithFirstLink() {
		if (!selectionToUniqueStrTreeMap.isEmpty()) {
			Selection selection = selectionToUniqueStrTreeMap.keySet().iterator().next();
			getLinkDescriptionForOffset(selection.from);
		}
	}

	public void clearLinksCache() {
		try {
			isNavigableCache.clear();
			readableLinksCache.clear();
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	private void buildSelectionToUniqueStrTreeMap() {
		TreeMap<Selection, String> treeMap = new TreeMap<>();
		Map<String, Selection> definitionToSelectionMap = linkProvider.getDefinitionToSelectionMap();
		Map<String, Set<Selection>> referenceToSelectionsMap = linkProvider.getReferenceToSelectionsMap();

		for (String key : definitionToSelectionMap.keySet()) {
			Selection selection = definitionToSelectionMap.get(key);
			treeMap.put(selection, key);
		}
		for (String key : referenceToSelectionsMap.keySet()) {
			for (Selection selection : referenceToSelectionsMap.get(key)) {
				treeMap.put(selection, key);
			}
		}
		selectionToUniqueStrTreeMap = treeMap;
	}

	private Selection getSelectionForOffset(int offset) {
		if (isNavigationLinksValid) {
			Selection offsetSelection = new Selection(offset, offset);
			Selection floorSelection = selectionToUniqueStrTreeMap.floorKey(offsetSelection);
			if (floorSelection != null && floorSelection.from <= offset && floorSelection.to > offset) {
				return floorSelection;
			}
		}
		return null;
	}

	private String getUniqueStrForOffset(int offset) {
		Selection selection = getSelectionForOffset(offset);
		if (selection != null) {
			String uniqueStr = selectionToUniqueStrTreeMap.get(selection);
			if (this.isLinkNavigable(uniqueStr) && this.getLinkDescription(uniqueStr) != null) {
				return uniqueStr;
			}
		}
		return null;
	}

	private Integer getSelectionFromForOffset(int offset) {
		Selection selection = getSelectionForOffset(offset);
		if (selection != null) {
			return selection.from;
		}
		return null;
	}

	private String getLinkDescriptionForOffset(int offset) {
		String uniqueStr = getUniqueStrForOffset(offset);
		if (uniqueStr != null) {
            return this.getLinkDescription(uniqueStr);
		}
		return null;
	}

	private boolean isLinkNavigable(String uniqueStr) {
		try {
			Boolean isNavigableCached = isNavigableCache.get(uniqueStr);
			if (isNavigableCached != null) {
				return isNavigableCached;
			}
			boolean isNavigable = linkProvider.isLinkNavigable(uniqueStr);
			isNavigableCache.put(uniqueStr, isNavigable);
			return isNavigable;
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
		return false;
	}

	private String getLinkDescription(String uniqueStr) {
		try {
			String descriptionCached = readableLinksCache.get(uniqueStr);
			if (descriptionCached != null)
				return descriptionCached;

			String description = linkProvider.getLinkDescription(uniqueStr);
			if (description != null && !description.trim().isEmpty()) {
				readableLinksCache.put(uniqueStr, description);
				return description;
			}
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
		return null;
	}

	private void onNavigationClicked(String clickedReferenceUniqueStr) {
		if (isLocallyNavigable(clickedReferenceUniqueStr)) {
			onLocalNavigationRequest(clickedReferenceUniqueStr);
		} else if (linkProvider.isLinkNavigable(clickedReferenceUniqueStr)) {
			onOutboundNavigationRequest(clickedReferenceUniqueStr);
		} else {
			JLabel label = this.mainWindow.getLabel();
			if (label == null) {
				return;
			}
			String[] linkParts = clickedReferenceUniqueStr.split("\\|");
			if (linkParts.length <= 1) {
				label.setText("Cannot navigate: " + clickedReferenceUniqueStr);
				return;
			}
			String destinationTypeStr = linkParts[1];
			label.setText("Cannot navigate: " + destinationTypeStr.replace("/", "."));
		}
	}

	private boolean isLocallyNavigable(String uniqueStr) {
		return linkProvider.getDefinitionToSelectionMap().containsKey(uniqueStr);
	}

	private void onLocalNavigationRequest(String uniqueStr) {
		try {
			Selection selection = linkProvider.getDefinitionToSelectionMap().get(uniqueStr);
			doLocalNavigation(selection);
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	private void doLocalNavigation(Selection selection) {
		try {
			textArea.requestFocusInWindow();
			if (selection != null) {
				textArea.setSelectionStart(selection.from);
				textArea.setSelectionEnd(selection.to);
				scrollToSelection(selection.from);
			} else {
				textArea.setSelectionStart(0);
				textArea.setSelectionEnd(0);
			}
		} catch (Exception e) {
			Luyten.showExceptionDialog("Exception!", e);
		}
	}

	private void scrollToSelection(final int selectionBeginningOffset) {
		SwingUtilities.invokeLater(new Runnable() {
			@Override
			public void run() {
				try {
					int fullHeight = textArea.getBounds().height;
					int viewportHeight = textArea.getVisibleRect().height;
					int viewportLineCount = viewportHeight / textArea.getLineHeight();
					int selectionLineNum = textArea.getLineOfOffset(selectionBeginningOffset);
					int upperMarginToScroll = Math.round(viewportLineCount * 0.29f);
					int upperLineToSet = selectionLineNum - upperMarginToScroll;
					int currentUpperLine = textArea.getVisibleRect().y / textArea.getLineHeight();

					if (selectionLineNum <= currentUpperLine + 2
							|| selectionLineNum >= currentUpperLine + viewportLineCount - 4) {
						Rectangle rectToScroll = new Rectangle();
						rectToScroll.x = 0;
						rectToScroll.width = 1;
						rectToScroll.y = Math.max(upperLineToSet * textArea.getLineHeight(), 0);
						rectToScroll.height = Math.min(viewportHeight, fullHeight - rectToScroll.y);
						textArea.scrollRectToVisible(rectToScroll);
					}
				} catch (Exception e) {
					Luyten.showExceptionDialog("Exception!", e);
				}
			}
		});
	}

	private void onOutboundNavigationRequest(String uniqueStr) {
		mainWindow.onNavigationRequest(uniqueStr);
	}

	public void setDecompilerReferences(MetadataSystem metadataSystem, DecompilerSettings settings,
			DecompilationOptions decompilationOptions) {
		this.metadataSystem = metadataSystem;
		this.settings = settings;
		this.decompilationOptions = decompilationOptions;
	}

	public TypeDefinition getType() {
		return type;
	}

	public void setType(TypeDefinition type) {
		this.type = type;
	}

	public boolean isContentValid() {
		return isContentValid;
	}

	public void invalidateContent() {
		try {
			rawBytes = null;
			rawCharset = null;
			this.setContent("");
		} finally {
			this.isContentValid = false;
			this.isNavigationLinksValid = false;
		}
	}

	public void resetScrollPosition() {
		lastScrollPercent = null;
	}

	public void setInitialNavigationLink(String initialNavigationLink) {
		this.initialNavigationLink = initialNavigationLink;
	}

	public void onAddedToScreen() {
		try {
			if (initialNavigationLink != null) {
				onLocalNavigationRequest(initialNavigationLink);
			} else if (isFirstTimeRun) {
				// warm up scrolling
				isFirstTimeRun = false;
				doLocalNavigation(new Selection(0, 0));
			}
		} finally {
			initialNavigationLink = null;
		}
	}

	/**
	 * sun.swing.CachedPainter holds on OpenFile for a while even after
	 * JTabbedPane.remove(component)
	 */
	public void close() {
		linkProvider = null;
		type = null;
		invalidateContent();
		clearLinksCache();
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((path == null) ? 0 : path.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null) {
			return false;
		}
		if (getClass() != obj.getClass()) {
			return false;
		}
		OpenFile other = (OpenFile) obj;
		if (path == null) {
            return other.path == null;
		} else {
			return path.equals(other.path);
		}
    }

}
