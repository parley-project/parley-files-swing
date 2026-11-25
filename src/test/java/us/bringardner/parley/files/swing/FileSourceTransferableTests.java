package us.bringardner.parley.files.swing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import us.bringardner.parley.files.FileSource;
import us.bringardner.parley.files.fileproxy.FileProxyFactory;
import us.bringardner.parley.files.memory.MemoryFileSourceFactory;

/**
 * What a copy or a drag carries: a file of another file system is only the FileSource (a list of local files
 * would be a download of it, made on the event thread by the system's clipboard), a local file is also a list of
 * local files, for other programs.
 */
public class FileSourceTransferableTests {

	private static FileSource remoteFile(MemoryFileSourceFactory f, String path) throws Exception {
		FileSource ret = f.createFileSource(path);
		try (OutputStream out = ret.getOutputStream()) {
			out.write(new byte[300_007]);
		}
		return ret;
	}

	@Test
	public void aFileFromAnotherFileSystemIsOnlyAFileSource() throws Exception {
		MemoryFileSourceFactory f = new MemoryFileSourceFactory();
		FileSource source = remoteFile(f, "/export-me.bin");

		FileSourceTransferable t = new FileSourceTransferable(Arrays.asList(source));

		assertTrue(t.isDataFlavorSupported(FileSourceTransferable.fileSourceFlavor));
		assertFalse(t.isDataFlavorSupported(DataFlavor.javaFileListFlavor), "no list of local files: that is a download");
		assertEquals(1, t.getTransferDataFlavors().length);
		assertThrows(UnsupportedFlavorException.class, () -> t.getTransferData(DataFlavor.javaFileListFlavor));
		@SuppressWarnings("unchecked")
		List<FileSource> data = (List<FileSource>) t.getTransferData(FileSourceTransferable.fileSourceFlavor);
		assertEquals(1, data.size());
		assertEquals("export-me.bin", data.get(0).getName());
	}

	@Test
	public void nothingIsCopiedWhenARemoteFileIsPutOnTheClipboardOrDragged() throws Exception {
		MemoryFileSourceFactory f = new MemoryFileSourceFactory();
		FileSource source = remoteFile(f, "/export-me.bin");
		Path tmp = Path.of(System.getProperty("java.io.tmpdir"));
		long before = exports(tmp);

		FileSourceTransferable t = new FileSourceTransferable(Arrays.asList(source));
		// what the system's clipboard and drag code do: every flavor offered is asked for
		for(DataFlavor flavor : t.getTransferDataFlavors()) {
			t.getTransferData(flavor);
		}

		assertEquals(before, exports(tmp), "no fs-export folder was made");
	}

	@Test
	public void aLocalFileIsAlsoAListOfLocalFilesAtItsOwnPath(@TempDir Path dir) throws Exception {
		Path file = Files.write(dir.resolve("here.txt"), new byte[] {1, 2, 3});
		FileSource local = FileProxyFactory.fileProxyFactory.createFileSource(file.toString());

		FileSourceTransferable t = new FileSourceTransferable(Arrays.asList(local));

		assertTrue(t.isDataFlavorSupported(FileSourceTransferable.fileSourceFlavor));
		assertTrue(t.isDataFlavorSupported(DataFlavor.javaFileListFlavor));
		@SuppressWarnings("unchecked")
		List<File> files = (List<File>) t.getTransferData(DataFlavor.javaFileListFlavor);
		assertEquals(1, files.size());
		assertEquals(file.toRealPath().toFile(), files.get(0).getCanonicalFile(), "the file itself, not a copy");
	}

	@Test
	public void aLocalFileTogetherWithARemoteOneIsOnlyFileSources(@TempDir Path dir) throws Exception {
		Path file = Files.write(dir.resolve("here.txt"), new byte[] {1});
		FileSource local = FileProxyFactory.fileProxyFactory.createFileSource(file.toString());
		FileSource remote = remoteFile(new MemoryFileSourceFactory(), "/there.bin");

		FileSourceTransferable t = new FileSourceTransferable(Arrays.asList(local, remote));

		assertFalse(t.isDataFlavorSupported(DataFlavor.javaFileListFlavor));
		assertTrue(t.isDataFlavorSupported(FileSourceTransferable.fileSourceFlavor));
	}

	/** how many fs-export folders the temporary folder holds */
	private static long exports(Path tmp) throws Exception {
		try (var s = Files.list(tmp)) {
			return s.filter(p -> p.getFileName().toString().startsWith("fs-export")).count();
		}
	}
}
