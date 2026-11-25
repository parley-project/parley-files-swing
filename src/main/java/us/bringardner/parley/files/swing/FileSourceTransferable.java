/**
 * <PRE>
 * 
 * Copyright Tony Bringarder 1998, 2025 <A href="http://bringardner.com/tony">Tony Bringardner</A>
 * 
 *
 *   Licensed under the Apache License, Version 2.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       <A href="http://www.apache.org/licenses/LICENSE-2.0">http://www.apache.org/licenses/LICENSE-2.0</A>
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *  </PRE>
 *   
 *   
 *	@author Tony Bringardner   
 *
 *
 * ~version~V000.01.16-V000.00.01-V000.00.00-
 */
package us.bringardner.parley.files.swing;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import us.bringardner.parley.files.fileproxy.FileProxy;
import us.bringardner.parley.files.FileSource;

/**
 * What a copy or a drag of {@link FileSource}s carries: the files themselves
 * ({@link #fileSourceFlavor}, which is all another window of the viewer needs), and, when every
 * one of them is on this computer, a list of local files ({@link DataFlavor#javaFileListFlavor})
 * that other programs, Finder for one, understand.
 *
 * <p>A file of another file system (SFTP, FTP, ...) is never offered as a list of local files:
 * that would be a copy of the file made on this computer. The system's clipboard and drag
 * code ask for every flavor offered when the clipboard is set, or a drag begins, on the event
 * thread, so the copy would be a download of every selected file before the window could do
 * anything else.
 */
public class FileSourceTransferable implements Transferable {

	public  static final DataFlavor fileSourceFlavor = new DataFlavor(List.class, "A FileSource");

	private static final DataFlavor[] FILE_SOURCE_ONLY = {fileSourceFlavor};
	private static final DataFlavor[] FILE_SOURCE_AND_LOCAL = {fileSourceFlavor, DataFlavor.javaFileListFlavor};

	protected final DataFlavor[] supportedFlavors;

	private List<FileSource> files;

	public FileSourceTransferable(List<FileSource> files) {
		this.files = files;
		this.supportedFlavors = allLocal(files) ? FILE_SOURCE_AND_LOCAL : FILE_SOURCE_ONLY;
	}

	/** @return true if every file is on this computer (so a list of local files is just their paths) */
	private static boolean allLocal(List<FileSource> files) {
		if( files == null || files.isEmpty() ) {
			return false;
		}
		for(FileSource file : files) {
			if( !(file instanceof FileProxy) ) {
				return false;
			}
		}
		return true;
	}

	@Override
	public DataFlavor[] getTransferDataFlavors() {
		return supportedFlavors;
	}

	@Override
	public boolean isDataFlavorSupported(DataFlavor flavor) {
		boolean ret = false;
		for(DataFlavor f : supportedFlavors) {
			if( f.equals(flavor)) {
				ret = true;
				break;
			}
		}
		return ret;
	}

	@Override
	public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException, IOException {
		if (!isDataFlavorSupported(flavor)) {
            throw new UnsupportedFlavorException(flavor);
        }
		
		Object ret = null;
		if (flavor.equals(fileSourceFlavor)) {
			ret = files;
		} else if( flavor.equals(DataFlavor.javaFileListFlavor)) {
			// only offered for local files (see the class comment): their own paths, nothing is copied
			List<File> list = new ArrayList<File>();
			for(FileSource file : files) {
				list.add(new File(file.getCanonicalPath()));
			}
			ret = list;
		} else if (flavor.equals(DataFlavor.stringFlavor)) {
			StringBuilder buf = new StringBuilder();
			for(FileSource f : files) {
				if( buf.length()>0) {
					buf.append("\n");
				}
				buf.append(f.toString());
			}
			ret = buf.toString();

		} 
		
		return ret;
	}

}
