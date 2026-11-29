package actions;

import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import gui.MapIDGUI;

public class OpenButtonAction extends AbstractAction {
	private static final long serialVersionUID = -6602620070956375681L;

	private static final int HEADER_BYTES_TO_READ = 175;
	private static final int NAME_OFFSET = 20;
	private static final int NAME_LENGTH = 16;
	private static final int CLASS_OFFSET = 40;
	private static final int LEVEL_OFFSET = 43;
	private static final int DIFFICULTY_OFFSET = 168;
	private static final int MAP_ID_OFFSET = 171;
	private static final String[] CHARACTER_CLASSES = { "Amazon", "Sorceress", "Necromancer", "Paladin", "Barbarian",
			"Druid", "Assassin", "Warlock" };
	private static final String[] DIFFICULTIES = { "Normal", "Nightmare", "Hell" };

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
				ByteBuffer buf = readHeaderBuffer(chooser.getSelectedFile());
				if (buf.capacity() < MAP_ID_OFFSET + Integer.BYTES) {
					throw new IOException("Save file header is incomplete.");
				}

				String charName = readName(buf);
				int charLvl = Byte.toUnsignedInt(buf.get(LEVEL_OFFSET));
				String charClass = readClass(buf);
				String charDiff = readDifficulty(buf);
				int mapSeed = buf.getInt(MAP_ID_OFFSET);

				this.gui.setCharInfo(String.format("%s - Level %d %s (%s)", charName, charLvl, charClass, charDiff));
				this.gui.setMapID(formatMapID(mapSeed));
				this.gui.setSeed(Integer.toUnsignedString(mapSeed));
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

	private ByteBuffer readHeaderBuffer(File charFile) throws IOException {
		try (RandomAccessFile raf = new RandomAccessFile(charFile, "r")) {
			int length = (int) Math.min(HEADER_BYTES_TO_READ, raf.length());
			byte[] bytes = new byte[length];
			raf.readFully(bytes);

			return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
		}
	}

	private String readName(ByteBuffer buf) {
		byte[] nameBytes = new byte[NAME_LENGTH];
		buf.position(NAME_OFFSET);
		buf.get(nameBytes);

		return new String(nameBytes, StandardCharsets.UTF_8).trim();
	}

	private String readClass(ByteBuffer buf) {
		int classId = Byte.toUnsignedInt(buf.get(CLASS_OFFSET));

		return (classId < CHARACTER_CLASSES.length) ? CHARACTER_CLASSES[classId] : "Undefined";
	}

	private String readDifficulty(ByteBuffer buf) {
		for (int i = 0; i < DIFFICULTIES.length; i++) {
			if (buf.get(DIFFICULTY_OFFSET + i) != 0) {
				return DIFFICULTIES[i];
			}
		}

		return "Undefined";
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
