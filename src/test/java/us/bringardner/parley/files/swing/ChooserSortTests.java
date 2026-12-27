package us.bringardner.parley.files.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseEvent;
import java.io.OutputStream;

import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import us.bringardner.parley.files.FileSource;
import us.bringardner.parley.files.memory.MemoryFileSourceFactory;

/** After a column is sorted, the file chooser still means the row that was clicked. */
public class ChooserSortTests {

	private static JTable table(Container c) {
		for (Component x : c.getComponents()) {
			if( x instanceof JTable ) {
				return (JTable) x;
			}
			if( x instanceof Container ) {
				JTable ret = table((Container) x);
				if( ret != null ) {
					return ret;
				}
			}
		}
		return null;
	}

	/** A folder holding a.txt, b.txt and c.txt, shown in a chooser sorted by name Z to A. */
	private static FileSourceChooserDialog sortedChooser(MemoryFileSourceFactory f) throws Exception {
		FileSource dir = f.createFileSource("/sorted");
		assertTrue(dir.isDirectory() || dir.mkdirs());
		for (String name : new String[] {"a.txt", "b.txt", "c.txt"}) {
			try (OutputStream out = dir.getChild(name).getOutputStream()) {
				out.write(name.getBytes());
			}
		}
		FileSourceChooserDialog d = new FileSourceChooserDialog();
		d.setMultiSelectionEnabled(true);
		d.setCurrentDirectory(dir);
		JTable t = table(d.getContentPane());
		t.getRowSorter().toggleSortOrder(1);
		t.getRowSorter().toggleSortOrder(1);
		return d;
	}

	@Test
	void theSelectedFileIsTheRowSelected() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
		MemoryFileSourceFactory f = new MemoryFileSourceFactory();
		SwingUtilities.invokeAndWait(() -> {
			try {
				FileSourceChooserDialog d = sortedChooser(f);
				try {
					JTable t = table(d.getContentPane());
					t.setRowSelectionInterval(0, 0);
					assertEquals("c.txt", d.getSelectedFile().getName());
					FileSource[] all = d.getSelectedFiles();
					assertEquals(1, all.length);
					assertEquals("c.txt", all[0].getName());
				} finally {
					d.dispose();
				}
			} catch (Exception e) {
				throw new AssertionError(e);
			}
		});
	}

	@Test
	void aDoubleClickOpensTheRowClicked() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
		MemoryFileSourceFactory f = new MemoryFileSourceFactory();
		SwingUtilities.invokeAndWait(() -> {
			try {
				FileSourceChooserDialog d = sortedChooser(f);
				try {
					JTable t = table(d.getContentPane());
					t.setRowSelectionInterval(0, 0);
					String[] opened = new String[1];
					d.addActionListner(e -> opened[0] = d.getSelectedFile().getName());
					t.setSize(600, 200);
					t.dispatchEvent(new MouseEvent(t, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0,
							30, t.getRowHeight() / 2, 2, false, MouseEvent.BUTTON1));
					assertEquals("c.txt", opened[0]);
				} finally {
					d.dispose();
				}
			} catch (Exception e) {
				throw new AssertionError(e);
			}
		});
	}

	@Test
	void selectingAFileByNameSelectsItsRow() throws Exception {
		Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");
		MemoryFileSourceFactory f = new MemoryFileSourceFactory();
		FileSourceChooserDialog[] d = new FileSourceChooserDialog[1];
		SwingUtilities.invokeAndWait(() -> {
			try {
				d[0] = sortedChooser(f);
				d[0].setSelectedFiles(new FileSource[] {
						f.createFileSource("/sorted/a.txt"), f.createFileSource("/sorted/b.txt")});
			} catch (Exception e) {
				throw new AssertionError(e);
			}
		});
		try {
			// the selection is made a little later, on another thread
			String[] names = new String[1];
			for (int i = 0; i < 100 && !"b.txt,a.txt".equals(names[0]); i++) {
				Thread.sleep(20);
				SwingUtilities.invokeAndWait(() -> {
					StringBuilder buf = new StringBuilder();
					for (FileSource file : d[0].getSelectedFiles()) {
						buf.append(buf.length() == 0 ? "" : ",").append(file.getName());
					}
					names[0] = buf.toString();
				});
			}
			assertEquals("b.txt,a.txt", names[0]);
		} finally {
			SwingUtilities.invokeAndWait(d[0]::dispose);
		}
	}
}
