package actions;

import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import core.SaveHeaderReader;
import core.SaveHeaderReader.HeaderInfo;
import gui.MapIDGUI;

public class OpenButtonAction extends AbstractAction {
	private static final long serialVersionUID = -6602620070956375681L;

	private MapIDGUI gui;

	public OpenButtonAction(MapIDGUI gui) {
		putValue(Action.NAME, "Open");
		this.gui = gui;
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		JFileChooser chooser = new JFileChooser();
		FileNameExtensionFilter filter = new FileNameExtensionFilter("Diablo II Save File (*.d2s)", "d2s");
		chooser.setFileFilter(filter);
		chooser.setCurrentDirectory(new File(System.getProperty("user.dir")));
		int returnVal = chooser.showOpenDialog(this.gui.getFrame());

		if (returnVal == JFileChooser.APPROVE_OPTION) {
			try {
				HeaderInfo info = SaveHeaderReader.read(chooser.getSelectedFile());
				this.gui.setCharInfo(String.format("%s - Level %d %s (%s)", info.charName, info.charLevel,
						info.charClass, info.difficulty));
				this.gui.setMapID(formatMapID(info.mapSeed));
				this.gui.setSeed(Integer.toUnsignedString(info.mapSeed));
				this.gui.blankNotes();
				this.gui.enableShareButton();
			} catch (IOException exception) {
				this.gui.setCharInfo("Error when parsing char file!");
				String message = exception.getMessage();
				if (message == null || message.isEmpty()) {
					message = "Could not read character file.";
				}
				JOptionPane.showMessageDialog(this.gui.getFrame(), message, "Parse Error", JOptionPane.ERROR_MESSAGE);
				exception.printStackTrace();
			}
		}
	}

	private String formatMapID(int seed) {
		StringBuilder buffer = new StringBuilder();
		char[] mapSeedHex = String.format("%08x", seed).toCharArray();

		for (int i = 1; i <= mapSeedHex.length; i++) {
			buffer.append(mapSeedHex[i - 1]);
			if ((i % 2) == 0) {
				buffer.append(" ");
			}
		}

		return buffer.toString().toUpperCase();
	}
}
